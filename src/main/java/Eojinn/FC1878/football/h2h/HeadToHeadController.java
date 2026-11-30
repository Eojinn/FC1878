package Eojinn.FC1878.football.h2h;

import Eojinn.FC1878.football.h2h.HeadToHeadService.H2HResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HeadToHeadController {

    private final HeadToHeadService service;

    /** 경기 상세의 상대 전적: GET /api/fixtures/{id}/h2h (로그인 없이) */
    @GetMapping("/api/fixtures/{id}/h2h")
    public H2HResponse headToHead(@PathVariable Long id) {
        return service.get(id);
    }
}
