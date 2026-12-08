package Eojinn.FC1878.rating;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import Eojinn.FC1878.player.PlayerRole;
import Eojinn.FC1878.rating.RatingDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 팬 평점: 끝난 경기에 선수 점수(1~10) · MOM · 경기 재미도(1~5).
 * 무료 데이터에는 출전 명단이 없어서, 두 팀 선수단 전체에서 골라 매김.
 */
@Service
@RequiredArgsConstructor
public class RatingService {

    /** 경기 날부터 며칠 동안 평점을 받을지 */
    public static final int OPEN_DAYS = 14;

    private final MatchRatingRepository ratingRepository;
    private final FixtureRepository fixtureRepository;
    private final PlayerRepository playerRepository;
    private final MemberService memberService;

    /** 경기 팬 평점 모아 보기: 재미도 평균, MOM 득표, 팀별 선수 평균, 내 평점, 평점 마감 여부 */
    @Transactional(readOnly = true)
    public RatingsResponse get(Long fixtureId, Long memberIdOrNull) {
        Fixture f = fixture(fixtureId);
        String closed = closedReason(f);
        LocalDate closesOn = f.getKickoffAt().toLocalDate().plusDays(OPEN_DAYS);

        // 선수 한글 이름은 지금 player 테이블에서
        List<Object[]> avgRows = ratingRepository.playerAverages(fixtureId);
        List<Object[]> momRows = ratingRepository.momVotes(fixtureId);
        Set<Long> ids = new HashSet<>();
        avgRows.forEach(r -> { if (r[0] != null) ids.add((Long) r[0]); });
        momRows.forEach(r -> { if (r[0] != null) ids.add((Long) r[0]); });
        Map<Long, Player> players = playerRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        Function<Object, String> korean = id -> id == null || !players.containsKey(id) ? null : players.get(id).getKoreanName();

        List<PlayerAverage> home = new ArrayList<>();
        List<PlayerAverage> away = new ArrayList<>();
        for (Object[] r : avgRows) {
            PlayerAverage pa = new PlayerAverage((Long) r[0], (String) r[1], korean.apply(r[0]), (String) r[2],
                    Math.round(((Number) r[4]).doubleValue() * 10) / 10.0, ((Number) r[5]).longValue());
            (r[3] == Side.HOME ? home : away).add(pa);
        }
        Comparator<PlayerAverage> order = Comparator.comparingDouble(PlayerAverage::average).reversed()
                .thenComparing(Comparator.comparingLong(PlayerAverage::count).reversed())
                .thenComparing(PlayerAverage::name);
        home.sort(order);
        away.sort(order);

        long momTotal = momRows.stream().mapToLong(r -> ((Number) r[3]).longValue()).sum();
        List<MomVote> mom = momRows.stream().limit(5).map(r -> {
            long votes = ((Number) r[3]).longValue();
            return new MomVote((Long) r[0], (String) r[1], korean.apply(r[0]), r[2] == null ? null : r[2].toString(),
                    votes, momTotal == 0 ? 0 : (int) Math.round(votes * 100.0 / momTotal));
        }).toList();

        Object[] fun = ratingRepository.funSummary(fixtureId).stream().findFirst().orElse(new Object[]{null, 0L});
        Double funAvg = fun[0] == null ? null : Math.round(((Number) fun[0]).doubleValue() * 10) / 10.0;
        long funCount = fun[1] == null ? 0 : ((Number) fun[1]).longValue();

        Mine mine = null;
        if (memberIdOrNull != null) {
            mine = ratingRepository.findByMemberIdAndFixtureId(memberIdOrNull, fixtureId).map(m -> new Mine(m.getFun(),
                    m.getMomPlayer() == null ? null : m.getMomPlayer().getId(),
                    m.getRatings().stream().filter(pr -> pr.getPlayer() != null)
                            .map(pr -> new PlayerScore(pr.getPlayer().getId(), pr.getScore())).toList())).orElse(null);
        }
        boolean showSquad = memberIdOrNull != null && closed == null;
        return new RatingsResponse(fixtureId, closed == null, closed, closesOn,
                ratingRepository.countByFixtureId(fixtureId), funAvg, funCount, mom, home, away, mine,
                showSquad ? squad(f.getHomeTeam().getId()) : List.of(),
                showSquad ? squad(f.getAwayTeam().getId()) : List.of());
    }

    /** 내 평점 저장 (다시 보내면 통째로 바뀜). 아무것도 안 매기면 내 평점 삭제 */
    @Transactional
    public RatingsResponse save(Long memberId, Long fixtureId, RatingRequest req) {
        Fixture f = fixture(fixtureId);
        String closed = closedReason(f);
        if (closed != null) throw new BusinessException(ErrorCode.RATING_CLOSED, closed);

        List<PlayerScore> scores = req.ratings() == null ? List.of() : req.ratings();
        Set<Long> wanted = new HashSet<>();
        scores.forEach(s -> wanted.add(s.playerId()));
        if (wanted.size() != scores.size()) throw new BusinessException(ErrorCode.INVALID_INPUT);
        if (req.momPlayerId() != null) wanted.add(req.momPlayerId());

        // 두 팀 선수만 받기 (지금 소속 기준)
        Long homeId = f.getHomeTeam().getId();
        Long awayId = f.getAwayTeam().getId();
        Map<Long, Player> players = playerRepository.findAllById(wanted).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        Function<Long, Side> sideOf = id -> {
            Player p = players.get(id);
            Long teamId = p == null || p.getTeam() == null ? null : p.getTeam().getId();
            if (Objects.equals(teamId, homeId)) return Side.HOME;
            if (Objects.equals(teamId, awayId)) return Side.AWAY;
            throw new BusinessException(ErrorCode.RATING_PLAYER_NOT_IN_MATCH);
        };

        Optional<MatchRating> existing = ratingRepository.findByMemberIdAndFixtureId(memberId, fixtureId);
        if (req.fun() == null && req.momPlayerId() == null && scores.isEmpty()) {
            existing.ifPresent(ratingRepository::delete);
            ratingRepository.flush();
            return get(fixtureId, memberId);
        }

        MatchRating mine = existing.orElseGet(() -> MatchRating.of(memberService.getMember(memberId), f));
        mine.changeFun(req.fun());
        mine.changeMom(req.momPlayerId() == null ? null : players.get(req.momPlayerId()),
                req.momPlayerId() == null ? null : sideOf.apply(req.momPlayerId()));
        mine.replaceRatings(scores.stream()
                .map(s -> PlayerRating.of(f, players.get(s.playerId()), sideOf.apply(s.playerId()), s.score()))
                .toList());
        ratingRepository.saveAndFlush(mine);
        return get(fixtureId, memberId);
    }

    /** 경기 찾기 (없으면 오류) */
    private Fixture fixture(Long id) {
        return fixtureRepository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
    }

    /** 평점을 못 매기면 그 이유, 매길 수 있으면 null */
    private String closedReason(Fixture f) {
        if (f.getStatus() != FixtureStatus.FINISHED) return "경기가 끝나면 평점을 매길 수 있어요.";
        LocalDate last = f.getKickoffAt().toLocalDate().plusDays(OPEN_DAYS);
        if (TimeUtil.nowKst().toLocalDate().isAfter(last)) return "평점은 경기 후 " + OPEN_DAYS + "일까지 매길 수 있어요.";
        return null;
    }

    /** 평점을 매길 선수단 (포지션 → 이름 순) */
    private List<SquadPlayer> squad(Long teamId) {
        return playerRepository.findByTeamId(teamId).stream()
                .sorted(Comparator.comparingInt((Player p) -> PlayerRole.order(p.getRole() == null ? "MF" : p.getRole()))
                        .thenComparing(Player::getName, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(p -> new SquadPlayer(p.getId(), p.getName(), p.getKoreanName(), p.getRole(), p.getPosition()))
                .toList();
    }
}
