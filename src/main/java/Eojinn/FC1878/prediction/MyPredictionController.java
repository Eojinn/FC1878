package Eojinn.FC1878.prediction;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.prediction.PredictionDtos.MyPredictionsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 내 예측 기록: GET /api/members/me/predictions?filter=all|pending|win|lose&page=0&size=20 (로그인 필요) */
@Tag(name = "승부예측")
@RestController
@RequiredArgsConstructor
public class MyPredictionController {

    private final PredictionService predictionService;

    /** 내 승부예측 목록 · 통계 (filter: all / pending / win / lose) */
    @GetMapping("/api/members/me/predictions")
    public MyPredictionsResponse mine(@AuthenticationPrincipal Long memberId,
                                      @RequestParam(defaultValue = "all") String filter,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return predictionService.mine(memberId, filter, page, size);
    }
}
