package Eojinn.FC1878.news;

import java.time.LocalDateTime;
import java.util.List;

/** 뉴스 요청 · 응답 형식 모음 */
public final class NewsDtos {

    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private NewsDtos() {
    }

    /** sample: 키가 없어서 샘플 기사를 보여주는 중이면 true */
    public record NewsPageResponse(String topic, String query, List<TopicOption> topics, List<NewsItem> items,
                                   int start, boolean hasMore, boolean sample) {
    }

    /** 주제 선택지 (키, 이름) */
    public record TopicOption(String key, String label) {
    }

    /** publishedAt 은 한국 시간 */
    public record NewsItem(String title, String summary, String link, String originalLink, String source,
                           LocalDateTime publishedAt) {
    }

    /**
     * 해외 매체 뉴스 (RSS + AI 번역)
     *
     * @param translationEnabled AI 키가 있어서 번역을 하는지
     * @param translating        아직 번역 중인 기사가 있으면 true (화면은 잠시 뒤 다시 요청)
     */
    public record GlobalNewsResponse(String topic, List<TopicOption> topics, List<GlobalNewsItem> items,
                                     boolean translationEnabled, boolean translating) {
    }

    /**
     * 해외 매체 기사 하나. title · summary 는 번역됐으면 한국어, 아니면 원문 (translated 로 구분)
     * publishedAt 은 한국 시간
     */
    public record GlobalNewsItem(String title, String summary, String originalTitle, String originalSummary,
                                 boolean translated, String link, String source, LocalDateTime publishedAt) {
    }

    /* ===== 네이버 API 허브 응답 ===== */

    /** 네이버 뉴스 API 응답 */
    public record NaverNewsResponse(Integer total, Integer start, Integer display, List<NaverNewsItem> items) {
    }

    /** 네이버 뉴스 기사 한 개 (제목 · 설명에 <b> 같은 태그가 섞여 옴) */
    public record NaverNewsItem(String title, String originallink, String link, String description, String pubDate) {
    }
}
