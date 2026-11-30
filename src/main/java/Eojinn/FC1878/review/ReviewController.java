package Eojinn.FC1878.review;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** AI 경기 리뷰: GET /api/fixtures/{id}/review (누구나). status 가 GENERATING 이면 몇 초 뒤 다시 요청 */
@Tag(name = "AI 경기 리뷰", description = "팬 평점 기반 Gemini 리뷰")
@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/api/fixtures/{fixtureId}/review")
    public ReviewResponse get(@PathVariable Long fixtureId) {
        return reviewService.get(fixtureId);
    }
}
