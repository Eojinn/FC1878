package Eojinn.FC1878.football.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.football.dto.FootballDtos.*;
import Eojinn.FC1878.football.service.FootballQueryService;
import Eojinn.FC1878.global.common.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "경기 · 리그 · 순위", description = "football-data.org 에서 받아 둔 경기 일정 · 결과 · 순위")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FootballController {

    private final FootballQueryService queryService;
    private final FootballApiProperties apiProperties;

    @GetMapping("/leagues")
    public List<LeagueResponse> leagues() {
        return queryService.leagues();
    }

    /** 경기일정: GET /api/fixtures?date=2026-11-22&leagueId=1&teamId=3 (date 생략 시 오늘) */
    @GetMapping("/fixtures")
    public List<LeagueFixturesResponse> fixtures(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long leagueId,
            @RequestParam(required = false) Long teamId) {
        LocalDate target = date != null ? date : LocalDate.now(TimeUtil.KST);
        return queryService.fixturesByDate(target, leagueId, teamId);
    }

    @GetMapping("/fixtures/featured")
    public org.springframework.http.ResponseEntity<FixtureResponse> featured() {
        return queryService.featured().map(org.springframework.http.ResponseEntity::ok)
                .orElseGet(() -> org.springframework.http.ResponseEntity.noContent().build());
    }

    /** 좋아하는 팀 선택용 팀 목록 */
    @GetMapping("/teams")
    public List<TeamResponse> teams() {
        return queryService.teams();
    }

    @GetMapping("/fixtures/{id}")
    public FixtureResponse fixture(@PathVariable Long id) {
        return queryService.fixture(id);
    }

    /** 순위표: GET /api/leagues/1/standings?season=2026 */
    @GetMapping("/leagues/{leagueId}/standings")
    public List<StandingResponse> standings(@PathVariable Long leagueId,
                                            @RequestParam(required = false) Integer season) {
        return queryService.standings(leagueId, season != null ? season : apiProperties.season());
    }

    /** 실시간 순위표: GET /api/leagues/1/standings/live (순위표 + 진행 중·방금 끝난 경기) */
    @GetMapping("/leagues/{leagueId}/standings/live")
    public LiveTableResponse liveStandings(@PathVariable Long leagueId,
                                           @RequestParam(required = false) Integer season) {
        return queryService.liveTable(leagueId, season != null ? season : apiProperties.season());
    }
}
