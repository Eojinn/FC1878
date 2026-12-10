package Eojinn.FC1878.news;

import Eojinn.FC1878.chat.ChatProperties;
import Eojinn.FC1878.chat.GeminiClient;
import Eojinn.FC1878.news.NewsTranslator.Article;
import Eojinn.FC1878.news.NewsTranslator.Translation;
import Eojinn.FC1878.news.RssClient.RssItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 해외 매체 뉴스: RSS 읽기 · 기사 합치기 · AI 번역 응답 읽기 */
class GlobalNewsTest {

    @Test
    @DisplayName("RSS 의 item 에서 제목 · 링크 · 요약 · 날짜(한국 시간)를 읽음")
    void parsesRss() throws Exception {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0"><channel><title>BBC Sport</title>
                  <item><title><![CDATA[Saka scores twice as Arsenal win]]></title>
                    <description><![CDATA[Bukayo Saka scores <b>twice</b>.]]></description>
                    <link>https://www.bbc.com/sport/football/articles/abc?at_medium=RSS</link>
                    <pubDate>Wed, 09 Dec 2026 21:30:00 GMT</pubDate></item>
                  <item><title>No link</title></item>
                </channel></rss>""";

        List<RssItem> items = RssClient.parse(xml.getBytes(StandardCharsets.UTF_8));

        assertThat(items).hasSize(1);
        assertThat(items.getFirst().title()).isEqualTo("Saka scores twice as Arsenal win");
        assertThat(items.getFirst().publishedAt()).isEqualTo(LocalDateTime.of(2026, 12, 10, 6, 30));
    }

    @Test
    @DisplayName("DOCTYPE 이 들어 있는 XML 은 읽지 않음 (외부 엔티티 공격 막기)")
    void rejectsDoctype() {
        String xml = """
                <?xml version="1.0"?><!DOCTYPE rss [<!ENTITY x SYSTEM "file:///etc/passwd">]>
                <rss><channel><item><title>&x;</title><link>https://a</link></item></channel></rss>""";

        assertThatThrownBy(() -> RssClient.parse(xml.getBytes(StandardCharsets.UTF_8))).isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("EST 같은 시간대 이름이 붙은 날짜도 읽음")
    void parsesZoneName() {
        assertThat(RssClient.parseDate("Wed, 9 Dec 2026 16:30:00 EST")).isEqualTo(LocalDateTime.of(2026, 12, 10, 6, 30));
        assertThat(RssClient.parseDate("not a date")).isNull();
    }

    @Test
    @DisplayName("여러 피드를 합칠 때 같은 기사(추적용 주소 뒷부분만 다르거나 제목이 같음)는 한 번만, 최신순")
    void mergesFeeds() {
        LocalDateTime t = LocalDateTime.of(2026, 12, 10, 9, 0);
        List<Article> merged = GlobalNewsService.merge(List.of(
                new Article("Old news", null, "https://a.com/1", "BBC Sport", t.minusHours(5)),
                new Article("Big win", null, "https://a.com/2?at_medium=RSS", "BBC Sport", t),
                new Article("Big win", null, "https://espn.com/x", "ESPN", t.minusHours(1)),
                new Article("Same link", null, "https://a.com/2", "BBC Sport", t.minusHours(2)),
                new Article("No date", null, "https://a.com/3", "BBC Sport", null)));

        assertThat(merged).extracting(Article::title).containsExactly("Big win", "Old news", "No date");
    }

    @Test
    @DisplayName("Gemini 가 돌려준 JSON 배열을 기사 주소별 번역으로 바꿈 (모르는 id · 빈 제목은 무시)")
    @SuppressWarnings("unchecked")
    void readsTranslation() {
        GeminiClient gemini = mock(GeminiClient.class);
        String json = """
                [{"id":0,"title":"사카 멀티골, 아스널 승리","summary":"부카요 사카가 두 골을 넣었다."},
                 {"id":1,"title":"","summary":""},{"id":7,"title":"없는 기사"}]""";
        Map<String, Object> body = Map.of("candidates", List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", json))))));
        when(gemini.generate(any(Map.class), isNull())).thenReturn(new GeminiClient.Reply(body, "gemini-flash"));
        NewsTranslator translator = new NewsTranslator(gemini,
                new ChatProperties(null, "key", null, null, null, null, null), JsonMapper.builder().build());

        Map<String, Translation> out = translator.translate(List.of(
                new Article("Saka scores twice", "Saka scores twice.", "https://a.com/1", "BBC Sport", null),
                new Article("Empty", null, "https://a.com/2", "BBC Sport", null)));

        assertThat(out).containsOnlyKeys("https://a.com/1");
        assertThat(out.get("https://a.com/1").title()).isEqualTo("사카 멀티골, 아스널 승리");
    }
}
