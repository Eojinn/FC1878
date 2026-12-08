package Eojinn.FC1878.rating;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.rating.RatingDtos.RatingRequest;
import Eojinn.FC1878.rating.RatingDtos.RatingsResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * 팬 평점
 * - GET /api/fixtures/{id}/ratings : 평균 · MOM · 재미도 (누구나, 로그인하면 내 평점과 선수단 포함)
 * - PUT /api/fixtures/{id}/ratings : 내 평점 저장 (로그인 필요)
 */
@Tag(name = "팬 평점", description = "선수 평점 · MOM · 경기 재미도")
@RestController
@RequestMapping("/api/fixtures/{fixtureId}/ratings")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;

    /** 경기 팬 평점 (누구나 볼 수 있고, 로그인했으면 내 평점 포함) */
    @GetMapping
    public RatingsResponse get(@PathVariable Long fixtureId, @AuthenticationPrincipal Long memberId) {
        return ratingService.get(fixtureId, memberId);
    }

    /** 내 평점 저장 (로그인 필요, 경기 후 14일까지) */
    @PutMapping
    public RatingsResponse save(@PathVariable Long fixtureId, @AuthenticationPrincipal Long memberId,
                                @Valid @RequestBody RatingRequest req) {
        return ratingService.save(memberId, fixtureId, req);
    }
}
