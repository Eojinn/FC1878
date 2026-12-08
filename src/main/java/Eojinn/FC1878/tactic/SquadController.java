package Eojinn.FC1878.tactic;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.tactic.SquadService.SquadPlayerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 전술판용 팀 스쿼드: GET /api/teams/{id}/squad (로그인 없이 조회 가능) */
@Tag(name = "전술판", description = "팀 스쿼드")
@RestController
@RequiredArgsConstructor
public class SquadController {

    private final SquadService squadService;

    /** 전술판에서 고를 팀 선수단 */
    @GetMapping("/api/teams/{id}/squad")
    public List<SquadPlayerResponse> squad(@PathVariable Long id) {
        return squadService.squad(id);
    }
}
