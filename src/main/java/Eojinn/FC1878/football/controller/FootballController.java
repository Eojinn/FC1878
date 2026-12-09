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

/** 리그 · 경기 · 순위 조회 API (football-data.org 에서 받아 DB 에 저장해 둔 데이터, 로그인 필요 없음) */
@Tag(name = "경기 · 리그 · 순위", description = "football-data.org 에서 받아 둔 경기 일정 · 결과 · 순위")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FootballController {

    private final FootballQueryService queryService;
    private final FootballApiProperties apiProperties;

    /** 리그 목록 */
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

    /** 메인 화면 "오늘의 승부예측" 경기 (곧 시작할 경기가 없으면 204 빈 응답) */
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

    /** 영문 이름으로 팀 엠블럼 찾기: GET /api/teams/logos?names=Real Madrid,AC Milan (찾은 것만 이름 → 주소) */
    @GetMapping("/teams/logos")
    public java.util.Map<String, String> teamLogos(@RequestParam List<String> names) {
        return queryService.logosByName(names);
    }

    /** 경기 하나 */
    @GetMapping("/fixtures/{id}")
    public FixtureResponse fixture(@PathVariable Long id) {
        return queryService.fixture(id);
    }

    /** 순위표: GET /api/leagues/1/standings?season=2026 */
    @GetMapping("/leagues/{leagueId}/standings")
    public List<StandingResponse> standings(@PathVariable Long leagueId,
                                            @RequestParam(required = false) Integer season) {
        return queryService.standings(leagueId, season != null ? season : queryService.defaultSeason(leagueId, apiProperties.season()));
    }

    /** 실시간 순위표: GET /api/leagues/1/standings/live (순위표 + 진행 중·방금 끝난 경기) */
    @GetMapping("/leagues/{leagueId}/standings/live")
    public LiveTableResponse liveStandings(@PathVariable Long leagueId,
                                           @RequestParam(required = false) Integer season) {
        return queryService.liveTable(leagueId, season != null ? season : queryService.defaultSeason(leagueId, apiProperties.season()));
    }

    /** 대회 경기 나눠 보기: GET /api/leagues/{id}/tournament (조별리그 / 토너먼트 라운드별, 시즌 생략하면 최근 시즌) */
    @GetMapping("/leagues/{leagueId}/tournament")
    public TournamentResponse tournament(@PathVariable Long leagueId,
                                         @RequestParam(required = false) Integer season) {
        return queryService.tournament(leagueId, season != null ? season : queryService.defaultSeason(leagueId, apiProperties.season()));
    }
}
