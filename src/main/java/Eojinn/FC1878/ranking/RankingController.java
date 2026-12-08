package Eojinn.FC1878.ranking;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.ranking.RankingService.Period;
import Eojinn.FC1878.ranking.RankingService.RankingEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 포인트 랭킹: GET /api/rankings?period=all|week|month&size=50
 * 내 순위:    GET /api/members/me/rank?period=all|week|month → { rank, point, from }
 */
@Tag(name = "랭킹", description = "누적 · 주간 · 월간 포인트 랭킹 (Redis)")
@RestController
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    /** 포인트 랭킹 상위 회원 (기간: all / week / month, 최대 100명) */
    @GetMapping("/api/rankings")
    public List<RankingEntry> top(@RequestParam(defaultValue = "50") int size,
                                  @RequestParam(defaultValue = "all") String period) {
        return rankingService.top(Period.of(period), Math.max(1, Math.min(size, 100)));
    }

    /** 내 순위와 포인트 (기간별) */
    @GetMapping("/api/members/me/rank")
    public Map<String, Object> myRank(@AuthenticationPrincipal Long memberId,
                                      @RequestParam(defaultValue = "all") String period) {
        Period p = Period.of(period);
        LocalDateTime from = RankingService.periodStart(p, TimeUtil.nowKst());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rank", rankingService.myRank(memberId, p).map(Object.class::cast).orElse("-"));
        body.put("point", rankingService.myScore(memberId, p));
        body.put("from", from == null ? null : from.toLocalDate().toString());
        return body;
    }
}
