package Eojinn.FC1878.football.service;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.dto.FootballDtos.*;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 리그 · 경기 · 팀 · 순위 조회 (읽기 전용) */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FootballQueryService {

    private final LeagueRepository leagueRepository;
    private final FixtureRepository fixtureRepository;
    private final StandingRepository standingRepository;
    private final Eojinn.FC1878.football.repository.TeamRepository teamRepository;

    /** 화면에 보여 줄 리그 순서 (football-data.org 대회 id): 5대 리그 → 챔스 → 그 밖의 리그 → 국가대표 대회 */
    private static final List<Integer> LEAGUE_ORDER = List.of(
            2021, 2014, 2019, 2002, 2015, 2001, // 프리미어리그, 라리가, 세리에A, 분데스리가, 리그1, 챔피언스리그
            2016, 2003, 2017, 2013,             // 챔피언십, 에레디비시, 프리메이라리가, 브라질 세리에A
            2000, 2018);                        // 월드컵, 유로

    /** 리그 목록 (정해 둔 순서, 모르는 리그는 맨 뒤) */
    public List<LeagueResponse> leagues() {
        return leagueRepository.findAll().stream()
                .sorted(java.util.Comparator.comparingInt(l -> {
                    int i = LEAGUE_ORDER.indexOf(l.getExternalId());
                    return i < 0 ? Integer.MAX_VALUE : i;
                }))
                .map(LeagueResponse::from).toList();
    }

    /** 특정 날짜(KST)의 경기를 리그별로 묶어서 반환 */
    public List<LeagueFixturesResponse> fixturesByDate(LocalDate date, Long leagueId, Long teamId) {
        List<Fixture> fixtures = fixtureRepository.search(
                date.atStartOfDay(), date.plusDays(1).atStartOfDay(), leagueId, teamId);

        Map<Long, LeagueFixturesResponse> grouped = new LinkedHashMap<>();
        for (Fixture f : fixtures) {
            grouped.computeIfAbsent(f.getLeague().getId(),
                            k -> new LeagueFixturesResponse(LeagueResponse.from(f.getLeague()), new java.util.ArrayList<>()))
                    .fixtures().add(FixtureResponse.from(f));
        }
        return List.copyOf(grouped.values());
    }

    /** 메인 "오늘의 승부예측" 카드: 가장 가까운 예정 경기 */
    public java.util.Optional<FixtureResponse> featured() {
        return fixtureRepository.findUpcoming(Eojinn.FC1878.football.domain.FixtureStatus.SCHEDULED,
                        Eojinn.FC1878.global.common.TimeUtil.nowKst(),
                        org.springframework.data.domain.PageRequest.of(0, 1))
                .stream().findFirst().map(FixtureResponse::from);
    }

    /** 팀 목록 (이름순) */
    public List<TeamResponse> teams() {
        return teamRepository.findAll().stream().map(TeamResponse::from)
                .sorted(java.util.Comparator.comparing(TeamResponse::name)).toList();
    }

    /** 한 번에 찾을 수 있는 이름 수 (너무 긴 요청 막기) */
    private static final int MAX_LOGO_NAMES = 200;

    /**
     * 영문 팀 이름으로 엠블럼 찾기 (역대 우승 화면용: 지난 시즌 우승 팀은 경기 데이터에 id 가 없어서 이름으로 찾음).
     * 이름 비교는 TeamKoreanNames.key 기준이라 "Real Madrid CF" · "Real Madrid" 처럼 FC · 악센트 차이는 무시.
     * DB 에 없는 팀(예전 우승 팀 등)은 결과에서 빠짐
     *
     * @return 요청한 이름 → 엠블럼 주소 (찾은 것만)
     */
    public Map<String, String> logosByName(List<String> names) {
        Map<String, String> byKey = new java.util.HashMap<>();
        for (var t : teamRepository.findAll()) {
            if (t.getLogoUrl() != null && !t.getLogoUrl().isBlank()) byKey.putIfAbsent(TeamKoreanNames.key(t.getName()), t.getLogoUrl());
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (String name : names.stream().limit(MAX_LOGO_NAMES).toList()) {
            String logo = byKey.get(TeamKoreanNames.key(name));
            if (logo != null) out.put(name, logo);
        }
        return out;
    }

    /** 경기 하나 (없으면 오류) */
    public FixtureResponse fixture(Long id) {
        return fixtureRepository.findDetail(id).map(FixtureResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
    }

    /**
     * 순위표 기본 시즌: 그 리그 순위표가 있는 가장 최근 시즌, 없으면 설정값.
     * 대회마다 시즌이 달라서 (브라질은 1~12월, 유로는 4년마다) 리그별로 정함
     */
    public Integer defaultSeason(Long leagueId, Integer fallback) {
        Integer latest = standingRepository.findLatestSeason(leagueId);
        return latest != null ? latest : fallback;
    }

    /** 리그 순위표 (리그가 없으면 오류) */
    public List<StandingResponse> standings(Long leagueId, Integer season) {
        if (!leagueRepository.existsById(leagueId)) throw new BusinessException(ErrorCode.LEAGUE_NOT_FOUND);
        return standingRepository.findTable(leagueId, season).stream().map(StandingResponse::from).toList();
    }

    /** 끝난 경기는 이 시간 안에 끝난 것만 "순위표에 아직 안 들어갔을 수 있는 경기"로 봄 */
    static final java.time.Duration FINISHED_WINDOW = java.time.Duration.ofHours(12);

    /** 실시간 순위표: 저장된 순위표 + 진행 중 경기 + 끝났지만 순위표에 아직 안 들어간 경기 */
    public LiveTableResponse liveTable(Long leagueId, Integer season) {
        if (!leagueRepository.existsById(leagueId)) throw new BusinessException(ErrorCode.LEAGUE_NOT_FOUND);
        List<Eojinn.FC1878.football.domain.Standing> table = standingRepository.findTable(leagueId, season);
        Map<Long, java.time.LocalDateTime> playedChangedAt = new java.util.HashMap<>();
        for (var s : table) playedChangedAt.put(s.getTeam().getId(), s.getPlayedChangedAt());

        java.time.LocalDateTime since = Eojinn.FC1878.global.common.TimeUtil.nowKst().minus(FINISHED_WINDOW);
        List<LiveTableMatch> matches = new java.util.ArrayList<>();
        for (Fixture f : fixtureRepository.findLiveTableCandidates(leagueId, season, since)) {
            Long home = f.getHomeTeam().getId();
            Long away = f.getAwayTeam().getId();
            if (!playedChangedAt.containsKey(home) && !playedChangedAt.containsKey(away)) continue;
            boolean homePending = playedChangedAt.containsKey(home)
                    && isPending(f.getStatus(), f.getFinishedAt(), playedChangedAt.get(home));
            boolean awayPending = playedChangedAt.containsKey(away)
                    && isPending(f.getStatus(), f.getFinishedAt(), playedChangedAt.get(away));
            if (homePending || awayPending) matches.add(new LiveTableMatch(FixtureResponse.from(f), homePending, awayPending));
        }
        return new LiveTableResponse(table.stream().map(StandingResponse::from).toList(), matches);
    }

    /**
     * 이 경기 결과를 순위표 줄에 더해야 하나?
     * - 진행 중: 항상 (순위표에는 끝난 경기만 들어감)
     * - 끝남: 끝난 뒤로 그 팀의 경기 수가 안 바뀌었으면 (= 순위표가 아직 갱신 전)
     */
    static boolean isPending(Eojinn.FC1878.football.domain.FixtureStatus status,
                             java.time.LocalDateTime finishedAt, java.time.LocalDateTime playedChangedAt) {
        return switch (status) {
            case LIVE -> true;
            case FINISHED -> finishedAt != null && (playedChangedAt == null || !playedChangedAt.isAfter(finishedAt));
            default -> false;
        };
    }

    /** 토너먼트 라운드 순서 (이 순서대로 보여 줌, 모르는 라운드는 맨 뒤) */
    static final List<String> KNOCKOUT_ORDER = List.of("플레이오프", "32강", "16강", "8강", "4강", "3·4위전", "결승");

    /** 조별리그(또는 챔스 리그 페이즈) 경기인지: 라운드 이름이 "조별리그 …" · "Regular Season - N" 이거나 비어 있으면 */
    static boolean isGroupStage(String round) {
        return round == null || round.startsWith("조별리그") || round.startsWith("Regular Season");
    }

    /** 대회 경기를 조별리그 / 토너먼트(라운드별)로 나눔 (리그가 없으면 오류) */
    public TournamentResponse tournament(Long leagueId, Integer season) {
        if (!leagueRepository.existsById(leagueId)) throw new BusinessException(ErrorCode.LEAGUE_NOT_FOUND);
        List<FixtureResponse> group = new java.util.ArrayList<>();
        Map<String, List<FixtureResponse>> byRound = new LinkedHashMap<>();
        for (Fixture f : fixtureRepository.findSeason(leagueId, season)) {
            FixtureResponse r = FixtureResponse.from(f);
            if (isGroupStage(f.getRound())) group.add(r);
            else byRound.computeIfAbsent(f.getRound(), k -> new java.util.ArrayList<>()).add(r);
        }
        List<KnockoutRound> knockout = byRound.entrySet().stream()
                .sorted(java.util.Comparator.comparingInt(e -> {
                    int i = KNOCKOUT_ORDER.indexOf(e.getKey());
                    return i < 0 ? Integer.MAX_VALUE : i;
                }))
                .map(e -> new KnockoutRound(e.getKey(), e.getValue())).toList();
        return new TournamentResponse(season, group, knockout);
    }
}
