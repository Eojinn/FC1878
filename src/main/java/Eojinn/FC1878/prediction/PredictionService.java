package Eojinn.FC1878.prediction;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.dto.FootballDtos.FixtureResponse;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.prediction.PredictionDtos.*;
import Eojinn.FC1878.ranking.RankingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * 승부예측
 * - 승무패 적중: win-point (기본 10P)
 * - 정확한 스코어까지 적중: + exact-bonus (기본 20P)
 * - 소수 의견 적중: 참여자 upset-min-total 명 이상, 내 선택 비율이 upset-percent% 미만이면 + upset-bonus (기본 5P)
 * - 연속 적중 보너스: 3연속 +5P, 5연속 +10P, 10연속부터 5연속마다 +30P
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final FixtureRepository fixtureRepository;
    private final MemberService memberService;
    private final RankingService rankingService;

    @Value("${app.prediction.win-point:10}")
    private int winPoint;

    @Value("${app.prediction.exact-bonus:20}")
    private int exactBonus;

    @Value("${app.prediction.upset-bonus:5}")
    private int upsetBonus;

    @Value("${app.prediction.upset-percent:25}")
    private int upsetPercent;

    @Value("${app.prediction.upset-min-total:5}")
    private int upsetMinTotal;

    /** 포인트 규칙 (적중 포인트, 스코어 적중 보너스, 이변 보너스 기준) - 화면 안내용 */
    public PointRules rules() {
        return new PointRules(winPoint, exactBonus, upsetBonus, upsetPercent, upsetMinTotal);
    }

    /** 연속 적중 보너스 */
    static int streakBonus(int streak) {
        if (streak == 3) return 5;
        if (streak == 5) return 10;
        if (streak >= 10 && streak % 5 == 0) return 30;
        return 0;
    }

    /** 예측 등록/변경 (킥오프 전까지 변경 가능). 스코어를 같이 보내면 스코어 예측도 저장 */
    @Transactional
    public PredictionStatsResponse predict(Long memberId, Long fixtureId, PredictRequest req) {
        Fixture fixture = fixtureRepository.findById(fixtureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
        if (!fixture.isPredictable(TimeUtil.nowKst())) throw new BusinessException(ErrorCode.PREDICTION_CLOSED);

        Integer hs = req.homeScore();
        Integer as = req.awayScore();
        if ((hs == null) != (as == null)) throw new BusinessException(ErrorCode.INVALID_INPUT);
        if (hs != null && Pick.resultOf(hs, as) != req.pick()) throw new BusinessException(ErrorCode.SCORE_PICK_MISMATCH);

        predictionRepository.findByMemberIdAndFixtureId(memberId, fixtureId)
                .ifPresentOrElse(p -> p.change(req.pick(), hs, as), () -> {
                    Member member = memberService.getMember(memberId);
                    predictionRepository.save(Prediction.of(member, fixture, req.pick(), hs, as));
                });
        predictionRepository.flush();
        return stats(fixtureId, memberId);
    }

    /** 경기 예측 통계 (홈 / 무 / 원정 비율)와, 로그인했으면 내 예측 */
    @Transactional(readOnly = true)
    public PredictionStatsResponse stats(Long fixtureId, Long memberIdOrNull) {
        Map<Pick, Long> counts = counts(fixtureId);
        long home = counts.getOrDefault(Pick.HOME, 0L);
        long draw = counts.getOrDefault(Pick.DRAW, 0L);
        long away = counts.getOrDefault(Pick.AWAY, 0L);
        long total = home + draw + away;

        int homePct = percent(home, total);
        int drawPct = percent(draw, total);
        int awayPct = total == 0 ? 0 : 100 - homePct - drawPct; // 합계 100% 보정

        Prediction mine = memberIdOrNull == null ? null
                : predictionRepository.findByMemberIdAndFixtureId(memberIdOrNull, fixtureId).orElse(null);
        if (mine == null) {
            return new PredictionStatsResponse(fixtureId, total, homePct, drawPct, awayPct,
                    null, null, null, null, null, false, false, 0, rules());
        }
        return new PredictionStatsResponse(fixtureId, total, homePct, drawPct, awayPct,
                mine.getPick(), mine.getHomeScorePick(), mine.getAwayScorePick(), mine.getResult(),
                mine.getResult() == PredictionResult.PENDING ? null : mine.getEarnedPoint(),
                mine.isExactHit(), mine.isUpsetHit(), mine.getStreakBonus(), rules());
    }

    /** 경기 종료 시 호출: 적중자에게 포인트(보너스 포함) 지급 + 연속 적중 + 랭킹 반영 */
    @Transactional
    public void settle(Long fixtureId) {
        Fixture fixture = fixtureRepository.findById(fixtureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
        if (fixture.isSettled() || fixture.getStatus() != FixtureStatus.FINISHED
                || fixture.getHomeScore() == null || fixture.getAwayScore() == null) {
            return;
        }
        // 승부예측은 정규시간(+연장) 스코어 기준. 승부차기는 무승부로 처리
        int hs = fixture.getHomeScore();
        int as = fixture.getAwayScore();
        Pick actual = Pick.resultOf(hs, as);

        Map<Pick, Long> counts = counts(fixtureId);
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        boolean upset = total >= upsetMinTotal && counts.getOrDefault(actual, 0L) * 100 < total * upsetPercent;

        LocalDateTime now = TimeUtil.nowKst();
        int winners = 0;
        for (Prediction p : predictionRepository.findByFixtureIdAndResult(fixtureId, PredictionResult.PENDING)) {
            Member m = p.getMember();
            if (!p.settle(actual, hs, as, now)) {
                m.recordMiss();
                continue;
            }
            int sb = streakBonus(m.recordHit());
            int earned = winPoint + (p.isExactHit() ? exactBonus : 0) + (upset ? upsetBonus : 0) + sb;
            p.reward(earned, upset, sb);
            m.addPoint(earned);
            rankingService.addScore(m.getId(), earned);
            winners++;
        }
        fixture.markSettled();
        log.info("fixture {} settled: result={} {}:{}, winners={}, upset={}", fixtureId, actual, hs, as, winners, upset);
    }

    /** 내 예측 기록. filter: all · pending · win · lose */
    @Transactional(readOnly = true)
    public MyPredictionsResponse mine(Long memberId, String filter, int page, int size) {
        PredictionResult result = switch (filter == null ? "all" : filter.toLowerCase()) {
            case "pending" -> PredictionResult.PENDING;
            case "win" -> PredictionResult.WIN;
            case "lose" -> PredictionResult.LOSE;
            default -> null;
        };
        Page<Prediction> rows = predictionRepository.findMine(memberId, result,
                PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 50))));
        var items = rows.getContent().stream().map(p -> new MyPredictionItem(p.getId(), FixtureResponse.from(p.getFixture()),
                p.getPick(), p.getHomeScorePick(), p.getAwayScorePick(), p.getResult(), p.getEarnedPoint(),
                p.isExactHit(), p.isUpsetHit(), p.getStreakBonus())).toList();
        return new MyPredictionsResponse(summary(memberId), items, rows.getNumber(), rows.hasNext(), rules());
    }

    /** 내 예측 통계 요약 (대기 · 적중 · 실패 수, 얻은 포인트, 스코어 적중 · 이변 적중 수) */
    private MySummary summary(Long memberId) {
        long pending = 0, wins = 0, losses = 0, earned = 0, exact = 0, upset = 0;
        for (Object[] r : predictionRepository.summarize(memberId)) {
            PredictionResult res = (PredictionResult) r[0];
            long n = ((Number) r[1]).longValue();
            earned += ((Number) r[2]).longValue();
            exact += r[3] == null ? 0 : ((Number) r[3]).longValue();
            upset += r[4] == null ? 0 : ((Number) r[4]).longValue();
            switch (res) {
                case PENDING -> pending = n;
                case WIN -> wins = n;
                case LOSE -> losses = n;
            }
        }
        long settled = wins + losses;
        int hitRate = settled == 0 ? 0 : (int) Math.round(wins * 100.0 / settled);
        Member m = memberService.getMember(memberId);
        return new MySummary(pending + settled, pending, wins, losses, hitRate, exact, upset, earned,
                m.getCurrentStreak(), m.getBestStreak());
    }

    /** 선택별 예측 수를 Map 으로 */
    private Map<Pick, Long> counts(Long fixtureId) {
        Map<Pick, Long> counts = new EnumMap<>(Pick.class);
        for (Object[] row : predictionRepository.countByPick(fixtureId)) {
            counts.put((Pick) row[0], (Long) row[1]);
        }
        return counts;
    }

    /** 비율(%)을 반올림한 정수로 (전체가 0 이면 0) */
    private int percent(long part, long total) {
        return total == 0 ? 0 : (int) Math.round(part * 100.0 / total);
    }
}
