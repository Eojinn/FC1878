package Eojinn.FC1878.search;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.search.SearchService.SearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 팀·선수 검색: GET /api/search?q=아스널&limit=5 */
@Tag(name = "검색", description = "팀 · 선수 검색 (한글 · 영문 · 별명)")
@RestController
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    /** 통합 검색 (팀 · 선수, 한글 · 영문 · 별명) */
    @GetMapping("/api/search")
    public SearchResponse search(@RequestParam(defaultValue = "") String q,
                                 @RequestParam(defaultValue = "20") int limit) {
        return searchService.search(q, limit);
    }
}
