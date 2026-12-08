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

    /** 리그 목록 */
    public List<LeagueResponse> leagues() {
        return leagueRepository.findAll().stream().map(LeagueResponse::from).toList();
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

    /** 경기 하나 (없으면 오류) */
    public FixtureResponse fixture(Long id) {
        return fixtureRepository.findDetail(id).map(FixtureResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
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
}
