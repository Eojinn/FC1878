package Eojinn.FC1878.football.h2h;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.FootballDataClient;
import Eojinn.FC1878.external.FootballDataDtos.Goals;
import Eojinn.FC1878.external.FootballDataDtos.Match;
import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 경기 상세의 "상대 전적": football-data.org /matches/{id}/head2head 로 두 팀의 지난 맞대결을 가져옴.
 * 분당 10회 제한이 있어서 경기마다 12시간(실패는 10분) 동안 서버 메모리에 저장해 두고 씀.
 * 승·무·패와 골은 이번 경기의 홈 팀 / 원정 팀 기준으로 다시 셈 (지난 경기에서 홈·원정이 바뀌었어도).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HeadToHeadService {

    private static final int LIMIT = 10;
    private static final Duration TTL = Duration.ofHours(12);
    private static final Duration FAIL_TTL = Duration.ofMinutes(10);

    private final FixtureRepository fixtureRepository;
    private final FootballDataClient client;
    private final FootballApiProperties props;
    private final Map<Long, Entry> cache = new ConcurrentHashMap<>();

    /** 경기 상세의 상대 전적: football-data.org 에서 받아 잠시 캐시. 키가 없거나 요청 한도를 넘으면 "볼 수 없음" 응답 */
    public H2HResponse get(Long fixtureId) {
        Fixture f = fixtureRepository.findDetail(fixtureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
        if (props.key() == null || props.key().isBlank()) {
            return H2HResponse.unavailable("football-data.org 토큰이 있어야 상대 전적을 볼 수 있어요.");
        }
        Entry hit = cache.get(fixtureId);
        if (hit != null && hit.expiresAt().isAfter(Instant.now())) return hit.value();

        H2HResponse value;
        try {
            value = build(f, client.headToHead(f.getExternalId(), LIMIT));
        } catch (FootballDataClient.ApiStatusException e) {
            value = H2HResponse.unavailable(switch (e.status()) {
                case 403 -> "지금 쓰는 football-data.org 플랜에서는 이 경기의 상대 전적을 받을 수 없어요.";
                case 404 -> "football-data.org 에서 이 경기를 찾지 못했어요.";
                case 429 -> "요청이 많아 잠시 뒤에 다시 시도해 주세요.";
                default -> "상대 전적을 불러오지 못했어요.";
            });
        } catch (RuntimeException e) {
            log.warn("상대 전적 조회 실패 fixture={}: {}", fixtureId, e.toString());
            value = H2HResponse.unavailable("상대 전적을 불러오지 못했어요.");
        }
        cache.put(fixtureId, new Entry(value, Instant.now().plus(value.available() ? TTL : FAIL_TTL)));
        return value;
    }

    /** 받은 지난 경기들로 승 · 무 · 패와 득점 합계를 이번 경기의 홈 / 원정 팀 기준으로 계산 */
    private H2HResponse build(Fixture f, List<Match> matches) {
        int homeExt = f.getHomeTeam().getExternalId();
        int awayExt = f.getAwayTeam().getExternalId();
        int homeWins = 0, draws = 0, awayWins = 0, homeGoals = 0, awayGoals = 0;
        List<H2HMatch> list = new ArrayList<>();

        for (Match m : matches) {
            if (m.id() != null && m.id().equals(f.getExternalId())) continue;            // 이번 경기는 빼기
            if (!"FINISHED".equals(m.status()) && !"AWARDED".equals(m.status())) continue;
            if (m.homeTeam() == null || m.awayTeam() == null || m.homeTeam().id() == null) continue;
            Goals g = m.score() == null ? null : m.score().fullTime();
            if (g == null || g.home() == null || g.away() == null) continue;

            boolean sameSide = m.homeTeam().id() == homeExt;                             // 지난 경기 홈 = 이번 경기 홈?
            if (!sameSide && m.homeTeam().id() != awayExt) continue;
            int forHome = sameSide ? g.home() : g.away();                                 // 이번 경기 홈 팀이 넣은 골
            int forAway = sameSide ? g.away() : g.home();
            homeGoals += forHome;
            awayGoals += forAway;

            String winner = m.score().winner();                                           // 승부차기 반영
            String result;
            if ("DRAW".equals(winner) || (winner == null && forHome == forAway)) {
                result = "D";
                draws++;
            } else {
                boolean homeTeamWon = winner != null
                        ? ("HOME_TEAM".equals(winner) == sameSide)
                        : forHome > forAway;
                result = homeTeamWon ? "H" : "A";
                if (homeTeamWon) homeWins++; else awayWins++;
            }
            LocalDateTime when = m.utcDate() == null ? null : m.utcDate().atZoneSameInstant(TimeUtil.KST).toLocalDateTime();
            list.add(new H2HMatch(when, competitionName(m.competition()),
                    m.homeTeam().displayName(), m.awayTeam().displayName(), g.home(), g.away(),
                    m.score().penalties() == null ? null : m.score().penalties().home(),
                    m.score().penalties() == null ? null : m.score().penalties().away(), result));
        }
        list.sort(Comparator.comparing(H2HMatch::date, Comparator.nullsLast(Comparator.reverseOrder())));
        return new H2HResponse(true, null, list.size(), homeWins, draws, awayWins, homeGoals, awayGoals, list);
    }

    /** 캐시 한 칸 (응답, 만료 시각) */
    private record Entry(H2HResponse value, Instant expiresAt) {
    }

    /**
     * 상대 전적 (이번 경기의 홈 팀 = home, 원정 팀 = away 기준)
     *
     * @param available 받아왔으면 true, 아니면 message 에 이유
     */
    public record H2HResponse(boolean available, String message, int played, int homeWins, int draws, int awayWins,
                              int homeGoals, int awayGoals, List<H2HMatch> matches) {
        /** 상대 전적을 보여 줄 수 없을 때의 응답 (이유 메시지만) */
        static H2HResponse unavailable(String message) {
            return new H2HResponse(false, message, 0, 0, 0, 0, 0, 0, List.of());
        }
    }

    /** 대회 이름: 아는 대회는 한글(예: UEFA Champions League → 챔피언스리그), 모르면 받은 이름 그대로 */
    static String competitionName(Eojinn.FC1878.external.FootballDataDtos.Competition c) {
        if (c == null) return null;
        String ko = Eojinn.FC1878.external.FootballSyncService.koreanLeagueName(c.code());
        return ko != null ? ko : c.name();
    }

    /**
     * 지난 맞대결 한 경기 (그 경기의 실제 홈·원정 그대로)
     *
     * @param result H: 이번 경기 홈 팀 승, A: 이번 경기 원정 팀 승, D: 무승부
     */
    public record H2HMatch(LocalDateTime date, String competition, String homeName, String awayName,
                           int homeScore, int awayScore, Integer homePenalty, Integer awayPenalty, String result) {
    }
}
