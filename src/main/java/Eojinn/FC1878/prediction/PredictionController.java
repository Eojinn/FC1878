package Eojinn.FC1878.prediction;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.prediction.PredictionDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "승부예측", description = "승무패 · 스코어 예측 (킥오프 전까지)")
@RestController
@RequestMapping("/api/fixtures/{fixtureId}/predictions")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;

    /** 비로그인도 조회 가능 (로그인 시 myPick 포함) */
    @GetMapping
    public PredictionStatsResponse stats(@PathVariable Long fixtureId, @AuthenticationPrincipal Long memberId) {
        return predictionService.stats(fixtureId, memberId);
    }

    @PostMapping
    public PredictionStatsResponse predict(@PathVariable Long fixtureId,
                                           @AuthenticationPrincipal Long memberId,
                                           @Valid @RequestBody PredictRequest req) {
        return predictionService.predict(memberId, fixtureId, req);
    }
}
