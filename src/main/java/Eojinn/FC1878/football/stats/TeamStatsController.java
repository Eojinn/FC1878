package Eojinn.FC1878.football.stats;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.football.service.FootballQueryService;
import Eojinn.FC1878.football.stats.TeamStatsService.TeamStatsResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 통계 화면의 팀 기록 API (로그인 필요 없음) */
@Tag(name = "통계", description = "끝난 경기 결과로 계산한 팀 기록")
@RestController
@RequiredArgsConstructor
public class TeamStatsController {

    private final TeamStatsService teamStatsService;
    private final FootballQueryService queryService;
    private final FootballApiProperties apiProperties;

    /** 팀 기록: GET /api/leagues/1/team-stats?season=2026 (시즌 생략하면 순위표와 같은 기본 시즌) */
    @GetMapping("/api/leagues/{leagueId}/team-stats")
    public TeamStatsResponse teamStats(@PathVariable Long leagueId,
                                       @RequestParam(required = false) Integer season) {
        return teamStatsService.teamStats(leagueId,
                season != null ? season : queryService.defaultSeason(leagueId, apiProperties.season()));
    }
}
