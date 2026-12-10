package Eojinn.FC1878.news;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.news.NewsDtos.GlobalNewsResponse;
import Eojinn.FC1878.news.NewsDtos.NewsPageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 해외축구 뉴스: GET /api/news?topic=EPL&q=손흥민&start=1
 * - topic: ALL(기본), EPL, LALIGA, BUNDESLIGA, SERIE_A, LIGUE_1, UCL, OVERSEAS, TRANSFER
 * - q: 직접 검색 (있으면 topic 대신 사용)
 * - start: 다음 페이지는 1, 21, 41 … (한 번에 20개)
 *
 * 해외 매체 뉴스: GET /api/news/global?topic=EPL (BBC · ESPN · 가디언 RSS, 제목 · 요약 AI 번역)
 * - topic: ALL(기본), EPL, UCL, EUROPE, TRANSFER
 */
@Tag(name = "뉴스", description = "네이버 뉴스 검색 · 해외 매체 RSS (AI 번역)")
@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;
    private final GlobalNewsService globalNewsService;

    /** 축구 뉴스 목록 (topic: 주제, q: 검색어, start: 몇 번째 기사부터) */
    @GetMapping
    public NewsPageResponse list(@RequestParam(required = false) String topic,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(defaultValue = "1") int start) {
        return newsService.search(topic, q, start);
    }

    /** 해외 매체 기사 (translating 이 true 면 번역 중이라 잠시 뒤 다시 요청하면 한국어로 바뀜) */
    @GetMapping("/global")
    public GlobalNewsResponse global(@RequestParam(required = false) String topic) {
        return globalNewsService.list(topic);
    }
}
