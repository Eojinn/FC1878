package Eojinn.FC1878.player;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.player.LeaderService.LeadersResponse;
import Eojinn.FC1878.player.LeaderService.Type;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 득점 · 도움 순위: GET /api/leagues/{id}/leaders?type=goals|assists&size=50&season=2026
 * 선수 세부 기록 순위 (API-Football): GET /api/leagues/{id}/player-stats?type=tackles&role=DF
 * (GET /api/leagues/** 는 로그인 없이 열려 있음)
 */
@Tag(name = "득점 · 도움 · 공격포인트 순위")
@RestController
@RequiredArgsConstructor
public class LeaderController {

    private final LeaderService leaderService;
    private final DetailLeaderService detailLeaderService;

    /**
     * 득점 · 도움 · 공격포인트 순위 (type: goals / assists / points, season 생략하면 가장 최근 시즌).
     * role: GK · DF · MF · FW 를 주면 그 포지션 선수만 (생략하면 전체)
     */
    @GetMapping("/api/leagues/{id}/leaders")
    public LeadersResponse leaders(@PathVariable Long id,
                                   @RequestParam(defaultValue = "goals") String type,
                                   @RequestParam(required = false) Integer season,
                                   @RequestParam(defaultValue = "50") int size,
                                   @RequestParam(required = false) String role) {
        Type t = "assists".equalsIgnoreCase(type) ? Type.ASSISTS
                : "points".equalsIgnoreCase(type) ? Type.POINTS : Type.GOALS;
        return leaderService.leaders(id, t, season, size, role);
    }

    /**
     * 선수 세부 기록 순위 (API-Football 에서 받아 둔 기록): type = rating · tackles · interceptions · blocks · duelsWon ·
     * dribbles · keyPasses · shotsOn · saves · yellowCards, role: GK · DF · MF · FW (생략하면 전체).
     * 키가 없거나 아직 못 받았으면 빈 목록과 status(설정 여부 · 진행률 · 오류)만
     */
    @GetMapping("/api/leagues/{id}/player-stats")
    public DetailLeaderService.DetailLeadersResponse playerStats(@PathVariable Long id,
                                                                 @RequestParam(defaultValue = "rating") String type,
                                                                 @RequestParam(defaultValue = "50") int size,
                                                                 @RequestParam(required = false) String role) {
        DetailLeaderService.Type t = DetailLeaderService.Type.parse(type);
        return detailLeaderService.leaders(id, t == null ? DetailLeaderService.Type.RATING : t, role, Math.min(Math.max(size, 1), 100));
    }
}
