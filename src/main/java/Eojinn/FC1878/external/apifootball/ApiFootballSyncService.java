package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.apifootball.ApiFootballClient.PageResult;
import Eojinn.FC1878.external.apifootball.ApiFootballClient.SquadResult;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.PlayerEntry;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.SquadEntry;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.SquadPlayer;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.Statistics;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.football.repository.TeamRepository;
import Eojinn.FC1878.football.service.FootballQueryService;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerDetailStat;
import Eojinn.FC1878.player.PlayerDetailStat.DetailTotals;
import Eojinn.FC1878.player.PlayerDetailStatRepository;
import Eojinn.FC1878.player.PlayerPhotoSyncService;
import Eojinn.FC1878.player.PlayerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 선수 세부 기록 동기화 (API-Football, 무료 플랜 하루 100회).
 * 서버 시작 15분 뒤부터 20분마다: 하루 한도가 남아 있으면 리그를 하나 골라, 팀 목록(1회) → 팀마다 선수 기록(팀당 보통 2페이지,
 * 1페이지 = 20명)을 몇 번씩 받아 저장. 무료 플랜은 page 를 3까지만 받아서 리그 전체 대신 팀별로 받음.
 * 리그 하나(프리미어리그 20팀 ≈ 41회)를 다 받으면 refresh-hours 뒤에 다시 받음. 설정 순서가 앞인 리그부터.
 * 플랜 제한 같은 오류가 나면 그 리그는 하루 쉬고, 화면에 안내가 나오도록 오류를 기억해 둠.
 *
 * 스쿼드 · 등번호: 모든 리그를 한 번씩 다 받은 뒤부터는, 하루마다 다시 받는 세부 기록보다 먼저 팀별 지금 선수단(GET /players/squads,
 * 팀당 1회)을 받아 사이트 선수의 등번호를 채움. 팀은 세부 기록의 팀 로고 주소에서 꺼낸 API-Football 팀 ID (대표팀 대회는 뺌),
 * 한 팀을 받으면 30일 뒤에 다시
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnExpression("!'${apifootball.key:}'.isBlank() and ${apifootball.enabled:true}")
public class ApiFootballSyncService {

    private final ApiFootballClient client;
    private final ApiFootballProperties props;
    private final ApiFootballBudget budget;
    private final ApiFootballSyncRepository syncRepository;
    private final FootballApiProperties footballProps;
    private final FootballQueryService queryService;
    private final LeagueRepository leagueRepository;
    private final StandingRepository standingRepository;
    private final PlayerRepository playerRepository;
    private final PlayerDetailStatRepository statRepository;
    private final ApiFootballSquadRepository squadRepository;
    private final TeamRepository teamRepository;
    private final TransactionTemplate tx;

    /** 스쿼드(등번호)를 받지 않는 대표팀 대회 (football-data.org 대회 ID: 월드컵 · 유로) — 대회마다 번호가 달라서 */
    static final Set<Integer> NATIONAL_COMPETITIONS = Set.of(2000, 2018);
    /** 한 팀 스쿼드를 받은 뒤 다시 받기까지 */
    static final int SQUAD_REFRESH_DAYS = 30;

    /** 이번 실행에서 받을 스쿼드 팀 ID 차례 (실행마다 새로 만듦) */
    private Deque<Integer> squadQueue;
    /** 이번 실행 동안 쓰는 "API-Football 선수 ID → 사이트 선수 ID" (세부 기록에서 이미 이어진 것) */
    private Map<Integer, Long> apiPlayerIndex;

    /** 이번 실행 동안 쓰는 리그별 "이름 → 사이트 선수" 목록 (실행마다 새로 만듦) */
    private final Map<Long, Map<String, List<Player>>> nameIndex = new HashMap<>();
    /** 리그에서 못 찾았을 때 쓰는 전체 선수 "이름 → 사이트 선수" 목록 (그사이 다른 리그로 옮긴 선수용, 실행마다 한 번만 만듦) */
    private Map<String, List<Player>> allIndex;

    /** 주기적으로 실행: 한도 안에서 페이지 몇 장 받기 */
    @Scheduled(initialDelayString = "${apifootball.initial-delay-ms:900000}", fixedDelayString = "${apifootball.sync-ms:1200000}")
    public void run() {
        nameIndex.clear();
        allIndex = null;
        squadQueue = null;
        apiPlayerIndex = null;
        squadMatched = 0;
        // 세부 기록을 모든 리그 한 번씩 다 받았으면 스쿼드(등번호)를 하루마다 다시 받는 세부 기록보다 먼저
        boolean squadsFirst = firstPassDone();
        int requests = 0, saved = 0, squads = 0;
        while (requests < props.pagesPerRun() && budget.available()) {
            Integer squadTeam = squadsFirst ? pickSquad() : null;
            Target target = squadTeam == null ? pickTarget() : null;
            if (squadTeam == null && target == null) break;
            Outcome outcome;
            try {
                outcome = squadTeam != null ? fetchSquad(squadTeam) : fetchPage(target);
            } catch (Exception e) {
                log.error("API-Football 저장 실패 {}", squadTeam != null ? "squad team=" + squadTeam : "league=" + target.league().getId(), e);
                break;
            }
            // 인터넷이 안 되면 다른 대회도 똑같이 실패하니 이번 실행은 여기서 멈추고 다음 차례(20분 뒤)에 같은 자리부터
            if (outcome == Outcome.UNREACHABLE) {
                log.warn("API-Football 연결 실패 — 이번 실행은 멈추고 다음 차례에 이어 받아요 ({})",
                        squadTeam != null ? "스쿼드 team=" + squadTeam : "league=" + target.league().getName());
                break;
            }
            requests++;
            if (squadTeam != null) squads++;
            if (outcome == Outcome.OK) saved++;
        }
        if (requests > 0) {
            log.info("API-Football: 요청 {}회 중 {}회 성공, 오류 {}회 (스쿼드 {}팀 · 등번호 {}명, 오늘 {}회 사용)",
                    requests, saved, requests - saved, squads, squadMatched, budget.usedToday());
        }
    }

    /** 이번 실행에서 등번호를 넣은 수 (로그용) */
    private int squadMatched;

    /**
     * 설정한 리그를 모두 한 번씩 끝까지 받았는지 (하루 안에 API-Football 오류가 난 리그는 기다리지 않음).
     * 이때부터 스쿼드를 먼저 받음
     */
    boolean firstPassDone() {
        LocalDateTime now = LocalDateTime.now();
        for (Integer extId : props.leagues().keySet()) {
            League league = leagueRepository.findByExternalId(extId).orElse(null);
            if (league == null) continue;
            int current = queryService.defaultSeason(league.getId(), footballProps.season());
            int season = props.seasonFor(extId, current);
            ApiFootballSync s = syncRepository.findByLeagueIdAndSeason(league.getId(), season).orElse(null);
            if (s == null) return false;
            if (s.getCompletedAt() == null && !skipForError(s, now)) return false;
        }
        return true;
    }

    /** 요청 1회의 결과: 성공 · API-Football 이 보낸 오류 · 요청이 닿지 않음(연결 실패) */
    enum Outcome { OK, ERROR, UNREACHABLE }

    /**
     * 최근 하루 안에 API-Football 이 보낸 오류(플랜 제한 · 키 오류 등)가 난 리그는 건너뜀.
     * 연결 실패는 우리 쪽 인터넷 문제라 건너뛰지 않음 (예전에 연결 실패가 오류로 남은 줄도 바로 다시 받음)
     */
    static boolean skipForError(ApiFootballSync sync, LocalDateTime now) {
        return sync.getLastError() != null && !ApiFootballClient.UNREACHABLE.equals(sync.getLastError())
                && sync.getUpdatedAt() != null && sync.getUpdatedAt().isAfter(now.minusHours(24));
    }

    /** 받을 리그 · 시즌 (sync: 진행 상황 줄, currentSeason: 순위표의 이번 시즌 — 사이트 선수 찾기용) */
    record Target(League league, int apiLeagueId, int season, int currentSeason, ApiFootballSync sync) {
    }

    /**
     * 다음에 받을 리그 고르기: ① 이어 받는 중인 리그 → ② 한 번도 다 못 받은 리그 → ③ 다 받은 지 refresh-hours 가 지난 리그 중 가장 오래된 것.
     * 최근 하루 안에 오류가 난 리그는 건너뜀. 없으면 null
     */
    Target pickTarget() {
        LocalDateTime now = LocalDateTime.now();
        Target fresh = null, stale = null;
        for (Map.Entry<Integer, Integer> e : props.leagues().entrySet()) {
            League league = leagueRepository.findByExternalId(e.getKey()).orElse(null);
            if (league == null) continue; // 경기 동기화가 아직 리그를 안 만들었으면 다음에
            // 무료 플랜은 지난 시즌만 열려 있어서 설정한 시즌(apifootball.season · season-overrides)을 씀
            int current = queryService.defaultSeason(league.getId(), footballProps.season());
            int season = props.seasonFor(e.getKey(), current);
            ApiFootballSync sync = syncRepository.findByLeagueIdAndSeason(league.getId(), season)
                    .orElseGet(() -> ApiFootballSync.start(league, season));
            if (skipForError(sync, now)) continue;
            Target t = new Target(league, e.getValue(), season, current, sync);
            if (sync.inProgress()) return t;
            if (sync.getCompletedAt() == null) {
                if (fresh == null) fresh = t;
            } else if (sync.getCompletedAt().isBefore(now.minusHours(props.refreshHours()))
                    && (stale == null || sync.getCompletedAt().isBefore(stale.sync().getCompletedAt()))) {
                stale = t;
            }
        }
        return fresh != null ? fresh : stale;
    }

    /**
     * 요청 1회: 팀 목록이 아직 없으면 리그 · 시즌 팀 목록을, 있으면 지금 팀의 선수 기록 한 페이지를 받아 저장하고 진행 상황 기록.
     * (무료 플랜은 page 3까지만이라 리그 전체 대신 팀별로 받음)
     *
     * 연결 실패(요청이 닿지 않음)는 한도에서 빼지 않고 진행 상황도 그대로 둠.
     */
    private Outcome fetchPage(Target t) {
        if (!t.sync().inProgress()) return fetchTeams(t);
        Integer team = t.sync().currentTeam();
        int page = t.sync().getNextPage();
        PageResult res = client.players(team, t.season(), page);
        if (res.unreachable()) return Outcome.UNREACHABLE;
        budget.spent(res.remainingToday());
        LocalDateTime now = LocalDateTime.now();
        tx.executeWithoutResult(s -> {
            ApiFootballSync sync = reload(t.sync());
            if (res.error() != null || res.body() == null) {
                log.warn("API-Football 오류 league={} season={} team={} page={}: {}", t.league().getName(), t.season(), team, page, res.error());
                sync.failed(res.error());
            } else {
                List<PlayerEntry> entries = res.body().response() == null ? List.of() : res.body().response();
                for (PlayerEntry entry : entries) save(t, entry);
                Integer total = res.body().paging() == null ? null : res.body().paging().total();
                sync.pageDone(page, total, props.maxPages(), now);
            }
            syncRepository.save(sync);
        });
        return res.error() == null && res.body() != null ? Outcome.OK : Outcome.ERROR;
    }

    /** 리그 · 시즌 팀 목록 받기 (요청 1회) */
    private Outcome fetchTeams(Target t) {
        ApiFootballClient.TeamsResult res = client.teams(t.apiLeagueId(), t.season());
        if (res.unreachable()) return Outcome.UNREACHABLE;
        budget.spent(res.remainingToday());
        LocalDateTime now = LocalDateTime.now();
        tx.executeWithoutResult(s -> {
            ApiFootballSync sync = reload(t.sync());
            if (res.error() != null) {
                log.warn("API-Football 팀 목록 오류 league={} season={}: {}", t.league().getName(), t.season(), res.error());
                sync.failed(res.error());
            } else {
                log.info("API-Football {} {} 시즌 팀 {}개 — 팀별로 선수 기록을 받아요", t.league().getName(), t.season(), res.teamIds().size());
                sync.teamsLoaded(res.teamIds(), now);
            }
            syncRepository.save(sync);
        });
        return res.error() == null ? Outcome.OK : Outcome.ERROR;
    }

    /** 진행 상황 줄을 이 트랜잭션에서 다시 읽기 (처음 받는 리그면 새 줄 그대로) */
    private ApiFootballSync reload(ApiFootballSync sync) {
        return sync.getId() == null ? sync : syncRepository.findById(sync.getId()).orElse(sync);
    }

    /** 선수 한 명 저장 (이 리그에서 뛴 기록이 없으면 건너뜀) */
    private void save(Target t, PlayerEntry entry) {
        if (entry.player() == null || entry.player().id() == null) return;
        DetailTotals totals = aggregate(entry, t.apiLeagueId());
        if (totals == null) return;
        // 사이트 선수단은 이번 시즌 것만 있어서, 지난 시즌 기록이어도 이번 시즌 순위표 팀에서 찾음
        Player matched = match(t.league().getId(), t.currentSeason(), entry);
        PlayerDetailStat stat = statRepository
                .findByLeagueIdAndSeasonAndApiPlayerId(t.league().getId(), t.season(), entry.player().id())
                .orElseGet(() -> PlayerDetailStat.create(t.league(), t.season(), entry.player().id()));
        stat.update(totals, matched);
        statRepository.save(stat);
    }

    /**
     * 선수 기록 중 이 리그 것만 더해서 한 줄로. 출전이 없으면 null.
     * 같은 리그 안에서 이적하면 팀이 여러 줄이라 숫자는 더하고, 팀은 마지막(가장 최근) 줄, 평점은 출전 경기 수로 가중 평균
     */
    static DetailTotals aggregate(PlayerEntry entry, int apiLeagueId) {
        List<Statistics> rows = entry.statistics() == null ? List.of() : entry.statistics().stream()
                .filter(st -> st.league() == null || st.league().id() == null || st.league().id() == apiLeagueId)
                .filter(st -> st.games() != null && st.games().appearances() != null && st.games().appearances() > 0)
                .toList();
        if (rows.isEmpty()) return null;
        Statistics last = rows.get(rows.size() - 1);
        String position = rows.stream().map(st -> st.games().position()).filter(Objects::nonNull).findFirst().orElse(null);
        double ratingSum = 0;
        int ratingApps = 0;
        for (Statistics st : rows) {
            Double r = parseRating(st.games().rating());
            if (r != null) {
                ratingSum += r * st.games().appearances();
                ratingApps += st.games().appearances();
            }
        }
        Double rating = ratingApps == 0 ? null : Math.round(ratingSum / ratingApps * 100) / 100.0;
        var p = entry.player();
        // 보여 줄 이름: API 이름("Vinícius Júnior")을 쓰되, "H. Son" 처럼 줄인 이름이면 "첫 이름 + 성"("Heung-Min Son")
        String name = p.name();
        if ((name == null || name.contains(".")) && p.firstname() != null && p.lastname() != null) {
            name = p.firstname().trim().split("\\s+")[0] + " " + p.lastname();
        }
        return new DetailTotals(
                shortName(name, p.name()), p.nationality(), p.photo(), position,
                last.team() == null ? null : last.team().name(), last.team() == null ? null : last.team().logo(),
                sum(rows, st -> st.games().appearances()), sum(rows, st -> st.games().lineups()), sum(rows, st -> st.games().minutes()),
                rating,
                sum(rows, st -> st.shots() == null ? null : st.shots().total()),
                sum(rows, st -> st.shots() == null ? null : st.shots().on()),
                sum(rows, st -> st.goals() == null ? null : st.goals().total()),
                sum(rows, st -> st.goals() == null ? null : st.goals().assists()),
                sum(rows, st -> st.passes() == null ? null : st.passes().key()),
                sum(rows, st -> st.passes() == null ? null : st.passes().total()),
                sum(rows, st -> st.tackles() == null ? null : st.tackles().total()),
                sum(rows, st -> st.tackles() == null ? null : st.tackles().blocks()),
                sum(rows, st -> st.tackles() == null ? null : st.tackles().interceptions()),
                sum(rows, st -> st.duels() == null ? null : st.duels().total()),
                sum(rows, st -> st.duels() == null ? null : st.duels().won()),
                sum(rows, st -> st.dribbles() == null ? null : st.dribbles().attempts()),
                sum(rows, st -> st.dribbles() == null ? null : st.dribbles().success()),
                sum(rows, st -> st.fouls() == null ? null : st.fouls().drawn()),
                sum(rows, st -> st.fouls() == null ? null : st.fouls().committed()),
                sum(rows, st -> st.cards() == null ? null : st.cards().yellow()),
                sum(rows, st -> st.cards() == null ? null : add(st.cards().red(), st.cards().yellowred())),
                sum(rows, st -> st.goals() == null ? null : st.goals().saves()),
                sum(rows, st -> st.goals() == null ? null : st.goals().conceded()),
                sum(rows, st -> st.penalty() == null ? null : st.penalty().saved()));
    }

    /** 저장할 이름: "이름 + 성" (없거나 100자를 넘으면 API 의 짧은 이름, 그것도 길면 100자까지) */
    static String shortName(String full, String fallback) {
        if (full != null && !full.isBlank() && full.length() <= 100) return full;
        String s = fallback != null && !fallback.isBlank() ? fallback : full != null && !full.isBlank() ? full : "?";
        return s.length() <= 100 ? s : s.substring(0, 100);
    }

    /** 줄마다 값을 더함 (모두 null 이면 null) */
    private static Integer sum(List<Statistics> rows, Function<Statistics, Integer> f) {
        Integer total = null;
        for (Statistics st : rows) total = add(total, f.apply(st));
        return total;
    }

    private static Integer add(Integer a, Integer b) {
        if (a == null) return b;
        if (b == null) return a;
        return a + b;
    }

    /** "7.233333" → 7.233333 (없거나 이상하면 null) */
    static Double parseRating(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            double v = Double.parseDouble(s.trim());
            return v > 0 && v <= 10 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------- 스쿼드 · 등번호 (GET /players/squads) ----------

    /** 다음에 받을 스쿼드 팀 ID (없으면 null). 이번 실행 첫 호출 때 받을 차례를 한 번 만듦 */
    private Integer pickSquad() {
        if (squadQueue == null) squadQueue = new ArrayDeque<>(dueSquads(LocalDateTime.now()));
        return squadQueue.poll();
    }

    /**
     * 받을 차례인 팀: 세부 기록 팀 로고에서 꺼낸 팀 ID 중 아직 안 받았거나 30일이 지난 팀 (안 받은 팀 → 오래된 팀 순).
     * 하루 안에 플랜 제한 오류(plan: …)가 났으면 스쿼드는 모두 하루 쉼 (팀마다 같은 오류로 한도를 다 쓰지 않게)
     */
    private List<Integer> dueSquads(LocalDateTime now) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (String logo : statRepository.teamLogos(NATIONAL_COMPETITIONS)) {
            Integer id = teamIdFromLogo(logo);
            if (id != null) ids.add(id);
        }
        if (ids.isEmpty()) return List.of();
        Map<Integer, ApiFootballSquad> rows = squadRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(ApiFootballSquad::getApiTeamId, x -> x));
        if (rows.values().stream().anyMatch(r -> planBlocked(r, now))) return List.of();
        return ids.stream()
                .filter(id -> squadDue(rows.get(id), now))
                .sorted(Comparator.comparing((Integer id) -> rows.get(id) == null ? null : rows.get(id).getSyncedAt(),
                        Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder())))
                .toList();
    }

    /** 팀 로고 주소에서 API-Football 팀 ID ("https://media.api-sports.io/football/teams/33.png" → 33) */
    static Integer teamIdFromLogo(String url) {
        if (url == null) return null;
        Matcher m = TEAM_LOGO.matcher(url);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    private static final Pattern TEAM_LOGO = Pattern.compile("api-sports\\.io/football/teams/(\\d+)\\.");

    /** 받을 차례인지: 안 받았거나 30일 지남, 단 하루 안에 오류가 났으면 쉼 */
    static boolean squadDue(ApiFootballSquad s, LocalDateTime now) {
        if (s == null) return true;
        if (s.getLastError() != null && s.getUpdatedAt() != null && s.getUpdatedAt().isAfter(now.minusHours(24))) return false;
        return s.getSyncedAt() == null || s.getSyncedAt().isBefore(now.minusDays(SQUAD_REFRESH_DAYS));
    }

    /** 하루 안에 플랜 제한 오류가 난 줄인지 (무료 플랜에서 스쿼드가 막히면 전체를 쉬려고) */
    static boolean planBlocked(ApiFootballSquad s, LocalDateTime now) {
        return s.getLastError() != null && s.getLastError().startsWith("plan")
                && s.getUpdatedAt() != null && s.getUpdatedAt().isAfter(now.minusHours(24));
    }

    /** 스쿼드 한 팀 받기 (요청 1회) → 사이트 선수와 맞춰 등번호 넣기 */
    private Outcome fetchSquad(int apiTeamId) {
        SquadResult res = client.squad(apiTeamId);
        if (res.unreachable()) return Outcome.UNREACHABLE;
        budget.spent(res.remainingToday());
        LocalDateTime now = LocalDateTime.now();
        if (apiPlayerIndex == null) {
            apiPlayerIndex = new HashMap<>();
            tx.executeWithoutResult(s -> statRepository.findMatched()
                    .forEach(st -> apiPlayerIndex.putIfAbsent(st.getApiPlayerId(), st.getPlayer().getId())));
        }
        tx.executeWithoutResult(s -> {
            ApiFootballSquad row = squadRepository.findById(apiTeamId).orElseGet(() -> ApiFootballSquad.of(apiTeamId));
            if (res.error() != null) {
                log.warn("API-Football 스쿼드 오류 team={}: {}", apiTeamId, res.error());
                row.failed(res.error());
            } else {
                SquadEntry entry = res.entry();
                List<SquadPlayer> players = entry == null || entry.players() == null ? List.of() : entry.players();
                int matched = applySquad(entry, players, now.toLocalDate());
                squadMatched += matched;
                row.done(entry == null || entry.team() == null ? null : entry.team().name(), players.size(), matched, now);
            }
            squadRepository.save(row);
        });
        return res.error() == null ? Outcome.OK : Outcome.ERROR;
    }

    /**
     * 스쿼드 선수를 사이트 팀 선수단과 맞춰 등번호 넣기. 사이트 팀은 ① 세부 기록으로 이미 이어진 선수들이 가장 많이 속한 팀,
     * 없으면 ② 팀 이름이 같은 팀(하나일 때만). @return 등번호를 넣은 수
     */
    private int applySquad(SquadEntry entry, List<SquadPlayer> players, LocalDate today) {
        if (players.isEmpty()) return 0;
        List<Long> known = players.stream().map(sp -> sp.id() == null ? null : apiPlayerIndex.get(sp.id()))
                .filter(Objects::nonNull).toList();
        Long teamId = majorityTeam(playerRepository.findAllById(known));
        if (teamId == null && entry != null && entry.team() != null) teamId = teamByName(entry.team().name());
        if (teamId == null) return 0;
        List<Player> squad = playerRepository.findByTeamId(teamId);
        int n = 0;
        for (SquadPlayer sp : players) {
            Player p = matchSquadPlayer(sp, apiPlayerIndex, squad, today);
            if (p != null && p.markApiShirtNumber(sp.number())) n++;
        }
        return n;
    }

    /** 선수들이 가장 많이 속한 사이트 팀 ID (없으면 null) */
    static Long majorityTeam(List<Player> players) {
        return players.stream().filter(p -> p.getTeam() != null)
                .collect(Collectors.groupingBy(p -> p.getTeam().getId(), Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    /** API-Football 팀 이름과 같은 사이트 팀 (하나로 정해질 때만, 대표팀 제외) */
    private Long teamByName(String apiTeamName) {
        String key = PlayerPhotoSyncService.teamKey(apiTeamName);
        if (key.isEmpty()) return null;
        List<Team> hits = teamRepository.findAll().stream()
                .filter(t -> PlayerPhotoSyncService.sameTeam(key, List.of(PlayerPhotoSyncService.teamKey(t.getName()))))
                .toList();
        return hits.size() == 1 ? hits.get(0).getId() : null;
    }

    /**
     * 스쿼드 선수 → 사이트 선수 (이 팀 선수단 안에서만, 하나로 정해질 때만).
     * ① 세부 기록으로 이어진 API 선수 ID ② 이름("M. Salah" 처럼 줄인 이름은 머리글자 + 성) + 나이(±1, 둘 다 있을 때)
     */
    static Player matchSquadPlayer(SquadPlayer sp, Map<Integer, Long> apiToPlayer, List<Player> squad, LocalDate today) {
        Long known = sp.id() == null ? null : apiToPlayer.get(sp.id());
        if (known != null) {
            for (Player p : squad) if (known.equals(p.getId())) return p;
        }
        List<Player> hits = squad.stream()
                .filter(p -> squadNameMatches(sp.name(), p.getName()) && ageMatches(p.getDateOfBirth(), sp.age(), today))
                .toList();
        return hits.size() == 1 ? hits.get(0) : null;
    }

    /**
     * 스쿼드 이름과 사이트 이름이 같은 사람인지 (악센트 · 대소문자 · 순서 무시).
     * "M. Salah" 처럼 줄인 이름: 성 낱말이 모두 있고, 머리글자로 시작하는 다른 낱말이 있어야 함.
     * 줄이지 않은 이름: 열쇠가 같거나, 두 낱말 이상이 모두 사이트 이름에 들어 있음 ("Alisson Becker" ⊂ "Alisson Ramsés Becker")
     */
    static boolean squadNameMatches(String apiName, String siteName) {
        List<String> api = words(apiName), site = words(siteName);
        if (api.isEmpty() || site.isEmpty()) return false;
        if (apiName.contains(".")) {
            List<String> initials = api.stream().filter(w -> w.length() == 1).toList();
            List<String> surname = api.stream().filter(w -> w.length() > 1).toList();
            if (surname.isEmpty() || !site.containsAll(surname)) return false;
            List<String> rest = new ArrayList<>(site);
            rest.removeAll(surname);
            return initials.stream().allMatch(i -> rest.stream().anyMatch(w -> w.startsWith(i)));
        }
        if (Objects.equals(key(apiName), key(siteName))) return true;
        return api.size() >= 2 && site.containsAll(api);
    }

    /** 나이가 맞는지 (생년월일이나 나이를 모르면 통과, 받은 날과 생일 차이로 ±1까지) */
    static boolean ageMatches(LocalDate dob, Integer age, LocalDate today) {
        if (dob == null || age == null) return true;
        return Math.abs(Period.between(dob, today).getYears() - age) <= 1;
    }

    /** 이름 → 비교용 낱말 (악센트 · 기호 제거, 소문자) */
    static List<String> words(String name) {
        if (name == null) return List.of();
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        return s.isEmpty() ? List.of() : List.of(s.split(" "));
    }

    // ---------- 사이트 선수와 이름 맞추기 ----------

    /**
     * API 선수를 사이트 선수와 이름으로 맞춤 (하나로 딱 정해질 때만): 먼저 이 리그 이번 시즌 순위표 팀의 선수단에서,
     * 없으면 사이트 전체 선수에서 (지난 시즌 기록이라 그사이 다른 리그로 옮긴 선수도 선수 정보 화면으로 이어지게)
     */
    private Player match(Long leagueId, Integer season, PlayerEntry entry) {
        Player hit = matchIn(nameIndex.computeIfAbsent(leagueId, id -> buildIndex(id, season)), entry);
        if (hit != null) return hit;
        if (allIndex == null) allIndex = index(playerRepository.findAll());
        return matchIn(allIndex, entry);
    }

    /** 이름 열쇠로 찾아 하나로 정해지면 그 선수, 없거나 여럿이면 null */
    private static Player matchIn(Map<String, List<Player>> index, PlayerEntry entry) {
        Set<Long> found = new LinkedHashSet<>();
        Player hit = null;
        for (String k : nameKeys(entry.player().firstname(), entry.player().lastname(), entry.player().name())) {
            for (Player p : index.getOrDefault(k, List.of())) {
                if (found.add(p.getId())) hit = p;
            }
        }
        return found.size() == 1 ? hit : null;
    }

    /** 리그 순위표 팀들의 선수단으로 "이름 열쇠 → 선수" 목록 만들기 */
    private Map<String, List<Player>> buildIndex(Long leagueId, Integer season) {
        return index(standingRepository.findTable(leagueId, season).stream()
                .map(s -> s.getTeam().getId()).distinct()
                .flatMap(teamId -> playerRepository.findByTeamId(teamId).stream())
                .toList());
    }

    /** 선수 목록 → "이름 열쇠 → 선수" */
    static Map<String, List<Player>> index(List<Player> players) {
        Map<String, List<Player>> index = new HashMap<>();
        for (Player p : players) {
            String k = key(p.getName());
            if (k != null) index.computeIfAbsent(k, x -> new ArrayList<>()).add(p);
        }
        return index;
    }

    /**
     * API 이름으로 맞춰 볼 열쇠들: "이름 + 성" 전체, "첫 이름 + 성" (예: Lionel Andrés + Messi → lionel messi).
     * 열쇠는 악센트 · 대소문자 · 하이픈을 없애고 낱말을 정렬한 것이라 "Son Heung-min" 과 "Heung-Min Son" 이 같음
     */
    static List<String> nameKeys(String firstname, String lastname, String name) {
        List<String> keys = new ArrayList<>();
        if (firstname != null && lastname != null) {
            keys.add(key(firstname + " " + lastname));
            String first = firstname.trim().split("\\s+")[0];
            keys.add(key(first + " " + lastname));
        }
        if (name != null && !name.contains(".")) keys.add(key(name)); // "H. Son" 처럼 줄인 이름은 빼기
        return keys.stream().filter(Objects::nonNull).distinct().toList();
    }

    /** 이름 → 비교용 열쇠 (악센트 · 기호 제거, 소문자, 낱말 정렬). 낱말이 없으면 null */
    static String key(String name) {
        if (name == null) return null;
        String s = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        if (s.isEmpty()) return null;
        String[] parts = s.split(" ");
        Arrays.sort(parts);
        return String.join(" ", parts);
    }
}
