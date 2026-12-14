package Eojinn.FC1878.football.lineups;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.FootballDataClient;
import Eojinn.FC1878.external.FootballDataDtos.LineupTeam;
import Eojinn.FC1878.external.FootballDataDtos.MatchDetail;
import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 경기 상세의 "라인업": football-data.org /matches/{id} 의 선발 · 교체 명단과 포메이션.
 *
 * 라인업은 football-data.org Deep Data 플랜(유료)부터 받을 수 있어서, 설정 football.api.lineups 가 false(기본)면
 * 외부 요청 없이 "준비 중" 응답만 보냄. 유료 플랜으로 바꾼 뒤 true 로 켜면 바로 동작.
 * 분당 요청 제한 때문에 경기마다 잠시 서버 메모리에 저장해 둠 (끝난 경기는 오래, 진행 중 · 예정 경기는 짧게).
 */
@Slf4j
@Service
public class MatchLineupService {

    /** 끝난 경기 라인업은 바뀌지 않으므로 길게 */
    static final Duration FINISHED_TTL = Duration.ofDays(7);
    /** 진행 중 (교체 반영) */
    static final Duration LIVE_TTL = Duration.ofMinutes(5);
    /** 경기 전 (보통 킥오프 1시간 전에 발표) · 아직 라인업이 비어 있을 때 */
    static final Duration PENDING_TTL = Duration.ofMinutes(15);
    /** 요청 실패 */
    static final Duration FAIL_TTL = Duration.ofMinutes(10);
    /** 이 개수가 넘으면 만료된 캐시 정리 */
    static final int MAX_CACHE = 500;

    private final FixtureRepository fixtureRepository;
    private final PlayerRepository playerRepository;
    private final FootballDataClient client;
    private final FootballApiProperties props;
    private final boolean enabled;
    private final Map<Long, Entry> cache = new ConcurrentHashMap<>();

    public MatchLineupService(FixtureRepository fixtureRepository, PlayerRepository playerRepository,
                              FootballDataClient client, FootballApiProperties props,
                              @Value("${football.api.lineups:false}") boolean enabled) {
        this.fixtureRepository = fixtureRepository;
        this.playerRepository = playerRepository;
        this.client = client;
        this.props = props;
        this.enabled = enabled;
    }

    /** 경기 라인업 (꺼져 있으면 "준비 중", 받을 수 없으면 이유 메시지) */
    public LineupsResponse get(Long fixtureId) {
        Fixture f = fixtureRepository.findDetail(fixtureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
        if (!enabled) return LineupsResponse.comingSoon();
        if (props.key() == null || props.key().isBlank()) {
            return LineupsResponse.unavailable("football-data.org 토큰이 있어야 라인업을 볼 수 있어요.");
        }
        Entry hit = cache.get(fixtureId);
        if (hit != null && hit.expiresAt().isAfter(Instant.now())) return hit.value();

        LineupsResponse value;
        Duration ttl;
        try {
            value = build(client.matchDetail(f.getExternalId()));
            ttl = !value.available() ? PENDING_TTL
                    : f.getStatus() == FixtureStatus.FINISHED ? FINISHED_TTL
                    : f.getStatus() == FixtureStatus.LIVE ? LIVE_TTL : PENDING_TTL;
        } catch (FootballDataClient.ApiStatusException e) {
            value = LineupsResponse.unavailable(switch (e.status()) {
                case 403 -> "지금 쓰는 football-data.org 플랜에서는 라인업을 받을 수 없어요.";
                case 404 -> "football-data.org 에서 이 경기를 찾지 못했어요.";
                case 429 -> "요청이 많아 잠시 뒤에 다시 시도해 주세요.";
                default -> "라인업을 불러오지 못했어요.";
            });
            ttl = FAIL_TTL;
        } catch (RuntimeException e) {
            log.warn("라인업 조회 실패 fixture={}: {}", fixtureId, e.toString());
            value = LineupsResponse.unavailable("라인업을 불러오지 못했어요.");
            ttl = FAIL_TTL;
        }
        // 오래 켜 둔 서버에서 캐시가 계속 쌓이지 않게: 많아지면 만료된 것부터 정리
        if (cache.size() >= MAX_CACHE) cache.values().removeIf(e -> e.expiresAt().isBefore(Instant.now()));
        cache.put(fixtureId, new Entry(value, Instant.now().plus(ttl)));
        return value;
    }

    /** 받은 경기 상세 → 화면용 라인업. 우리 DB 에 있는 선수는 선수 페이지 id 와 한글 이름을 붙임 */
    LineupsResponse build(MatchDetail m) {
        if (m == null || !hasLineup(m.homeTeam()) || !hasLineup(m.awayTeam())) {
            return LineupsResponse.unavailable("아직 라인업이 발표되지 않았어요. 보통 킥오프 1시간 전쯤 나와요.");
        }
        Set<Integer> ids = Stream.of(m.homeTeam(), m.awayTeam())
                .flatMap(t -> Stream.concat(t.lineup().stream(), t.bench() == null ? Stream.empty() : t.bench().stream()))
                .map(p -> p.id()).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Integer, Player> players = ids.isEmpty() ? Map.of()
                : playerRepository.findByExternalIdIn(ids).stream()
                .collect(Collectors.toMap(Player::getExternalId, Function.identity(), (a, b) -> a));
        return new LineupsResponse(true, false, null, team(m.homeTeam(), players), team(m.awayTeam(), players));
    }

    private static boolean hasLineup(LineupTeam t) {
        return t != null && t.lineup() != null && !t.lineup().isEmpty();
    }

    private static TeamLineup team(LineupTeam t, Map<Integer, Player> players) {
        Function<Eojinn.FC1878.external.FootballDataDtos.LineupPlayer, LineupPlayer> map = p -> {
            Player local = p.id() == null ? null : players.get(p.id());
            String name = local != null && local.getKoreanName() != null && !local.getKoreanName().isBlank()
                    ? local.getKoreanName() : p.name();
            return new LineupPlayer(local == null ? null : local.getId(), name, p.position(), p.shirtNumber(), lineOf(p.position()));
        };
        return new TeamLineup(t.formation(), t.coach() == null ? null : t.coach().name(),
                t.lineup().stream().map(map).toList(),
                t.bench() == null ? List.of() : t.bench().stream().map(map).toList());
    }

    /** 세부 포지션 → 줄 (GK 골키퍼, DF 수비, MF 미드필더, FW 공격). 모르면 null */
    static String lineOf(String position) {
        if (position == null) return null;
        String p = position.toLowerCase(Locale.ROOT);
        if (p.contains("keeper")) return "GK";
        if (p.contains("back") || p.contains("defen")) return "DF";
        if (p.contains("midfield")) return "MF";
        if (p.contains("forward") || p.contains("winger") || p.contains("offen") || p.contains("striker") || p.contains("attack")) return "FW";
        return null;
    }

    /** 캐시 한 칸 (응답, 만료 시각) */
    private record Entry(LineupsResponse value, Instant expiresAt) {
    }

    /**
     * 경기 라인업
     *
     * @param available 라인업을 받았으면 true
     * @param preparing 기능이 꺼져 있어 "준비 중" 이면 true
     * @param message   available 이 false 일 때 이유
     */
    public record LineupsResponse(boolean available, boolean preparing, String message, TeamLineup home, TeamLineup away) {
        /** 기능이 꺼져 있을 때 ("준비 중") */
        static LineupsResponse comingSoon() {
            return new LineupsResponse(false, true, "라인업은 준비 중이에요.", null, null);
        }

        /** 라인업을 받을 수 없을 때 (이유 메시지만) */
        static LineupsResponse unavailable(String message) {
            return new LineupsResponse(false, false, message, null, null);
        }
    }

    /** 한 팀 라인업: 포메이션(예: "4-2-3-1"), 감독 이름, 선발, 교체 명단 */
    public record TeamLineup(String formation, String coach, List<LineupPlayer> starters, List<LineupPlayer> bench) {
    }

    /**
     * 라인업의 선수 한 명
     *
     * @param playerId 우리 DB 의 선수 id (선수 페이지 링크용, 없으면 null)
     * @param line     GK · DF · MF · FW (세부 포지션으로 추정, 모르면 null)
     */
    public record LineupPlayer(Long playerId, String name, String position, Integer shirtNumber, String line) {
    }
}
