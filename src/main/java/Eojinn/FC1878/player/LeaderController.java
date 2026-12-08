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
 * (GET /api/leagues/** 는 로그인 없이 열려 있음)
 */
@Tag(name = "득점 · 도움 순위")
@RestController
@RequiredArgsConstructor
public class LeaderController {

    private final LeaderService leaderService;

    /** 득점 · 도움 순위 (type: goals / assists, season 생략하면 가장 최근 시즌) */
    @GetMapping("/api/leagues/{id}/leaders")
    public LeadersResponse leaders(@PathVariable Long id,
                                   @RequestParam(defaultValue = "goals") String type,
                                   @RequestParam(required = false) Integer season,
                                   @RequestParam(defaultValue = "50") int size) {
        Type t = "assists".equalsIgnoreCase(type) ? Type.ASSISTS : Type.GOALS;
        return leaderService.leaders(id, t, season, size);
    }
}
