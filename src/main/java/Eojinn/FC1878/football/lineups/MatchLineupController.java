package Eojinn.FC1878.football.lineups;

import Eojinn.FC1878.football.lineups.MatchLineupService.LineupsResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** 경기 라인업 API */
@Tag(name = "경기 · 라인업", description = "선발 · 교체 명단과 포메이션 (football-data.org Deep Data 플랜 필요, football.api.lineups 로 켜기)")
@RestController
@RequiredArgsConstructor
public class MatchLineupController {

    private final MatchLineupService service;

    /** 경기 상세의 라인업: GET /api/fixtures/{id}/lineups (로그인 없이) */
    @GetMapping("/api/fixtures/{id}/lineups")
    public LineupsResponse lineups(@PathVariable Long id) {
        return service.get(id);
    }
}
