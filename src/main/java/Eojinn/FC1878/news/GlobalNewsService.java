package Eojinn.FC1878.news;

import Eojinn.FC1878.news.GlobalNewsTopic.Feed;
import Eojinn.FC1878.news.NewsDtos.GlobalNewsItem;
import Eojinn.FC1878.news.NewsDtos.GlobalNewsResponse;
import Eojinn.FC1878.news.NewsDtos.TopicOption;
import Eojinn.FC1878.news.NewsTranslator.Article;
import Eojinn.FC1878.news.NewsTranslator.Translation;
import Eojinn.FC1878.news.RssClient.RssItem;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 해외 매체 뉴스: BBC · ESPN · 가디언 RSS 를 모아 최신순으로, 제목 · 요약은 AI 로 한국어 번역.
 * - 피드는 주제별로 몇 분 동안 저장해 두고 씀 (뉴스 설정의 cache-minutes)
 * - 원문 링크 · 매체 이름을 함께 보여 주고, 원문 제목도 같이 내려 줌 (화면에서 원문 보기)
 */
@Service
public class GlobalNewsService {

    /** 한 화면에 보여 줄 기사 수 */
    static final int MAX_ITEMS = 40;
    /** 요약은 너무 길면 자름 (번역량 · 화면 길이) */
    static final int MAX_SUMMARY = 300;

    private final RssClient rss;
    private final NewsTranslator translator;
    private final NewsProperties props;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<GlobalNewsTopic, Cached> cache = new ConcurrentHashMap<>();

    /** RSS 읽기 · 번역 · 캐시 시간 설정 준비 */
    public GlobalNewsService(RssClient rss, NewsTranslator translator, NewsProperties props) {
        this.rss = rss;
        this.translator = translator;
        this.props = props;
    }

    /** 주제별 해외 기사 (번역된 건 한국어, 번역 중이면 원문 + translating) */
    public GlobalNewsResponse list(String topicKey) {
        GlobalNewsTopic topic = GlobalNewsTopic.from(topicKey);
        List<Article> articles = articles(topic);
        boolean translating = translator.translateLater(articles);
        List<GlobalNewsItem> items = articles.stream().map(a -> {
            Translation t = translator.get(a.link());
            return new GlobalNewsItem(t != null ? t.title() : a.title(), t != null && t.summary() != null ? t.summary() : a.summary(),
                    a.title(), a.summary(), t != null, a.link(), a.source(), a.publishedAt());
        }).toList();
        List<TopicOption> topics = Arrays.stream(GlobalNewsTopic.values()).map(t -> new TopicOption(t.name(), t.label())).toList();
        return new GlobalNewsResponse(topic.name(), topics, items, translator.enabled(), translating);
    }

    /** 주제의 기사들 (캐시가 있으면 그대로, 없으면 피드를 동시에 읽어서 합침) */
    List<Article> articles(GlobalNewsTopic topic) {
        Cached hit = cache.get(topic);
        if (hit != null && hit.expiresAt().isAfter(Instant.now())) return hit.articles();

        List<CompletableFuture<List<Article>>> jobs = topic.feeds().stream()
                .map(feed -> CompletableFuture.supplyAsync(() -> read(feed), executor)).toList();
        List<Article> all = jobs.stream().flatMap(j -> j.join().stream()).toList();
        List<Article> merged = merge(all);
        // 전부 실패했으면 짧게만 저장 (곧 다시 시도)
        Duration ttl = merged.isEmpty() ? Duration.ofMinutes(1) : Duration.ofMinutes(props.cacheMinutes());
        cache.put(topic, new Cached(merged, Instant.now().plus(ttl)));
        return merged;
    }

    /** 피드 하나 → 기사 (HTML 태그 · 문자 정리, 요약 길이 제한) */
    private List<Article> read(Feed feed) {
        List<Article> out = new ArrayList<>();
        for (RssItem it : rss.fetch(feed.url())) {
            String title = NewsService.clean(it.title());
            if (title.isEmpty()) continue;
            String summary = NewsService.clean(it.description());
            if (summary.length() > MAX_SUMMARY) summary = summary.substring(0, MAX_SUMMARY).trim() + "…";
            out.add(new Article(title, summary.isEmpty() ? null : summary, it.link().trim(), feed.source(), it.publishedAt()));
        }
        return out;
    }

    /** 같은 기사(주소 또는 제목) 한 번만, 최신순, 최대 MAX_ITEMS 개 */
    static List<Article> merge(List<Article> all) {
        Set<String> seen = new HashSet<>();
        return all.stream()
                .filter(a -> seen.add(keyOf(a.link())) & seen.add("t:" + a.title().toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(Article::publishedAt, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())))
                .limit(MAX_ITEMS)
                .toList();
    }

    /** 주소에서 추적용 ?at_medium=RSS 같은 뒷부분을 뺀 비교용 키 */
    private static String keyOf(String link) {
        int q = link.indexOf('?');
        return q < 0 ? link : link.substring(0, q);
    }

    /** 캐시 한 칸 (기사들, 만료 시각) */
    private record Cached(List<Article> articles, Instant expiresAt) {
    }
}
