package Eojinn.FC1878.news;

import Eojinn.FC1878.news.NewsDtos.NaverNewsResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/** 네이버 응답 읽기: Content-Type 과 상관없이 JSON 이면 읽고, JSON 이 아니면 null (뉴스 화면은 "불러오지 못함") */
class NaverNewsClientTest {

    private final NaverNewsClient client = new NaverNewsClient(
            new NewsProperties("https://naverapihub.apigw.ntruss.com", "id", "secret", 10),
            JsonMapper.builder().build());

    @Test
    @DisplayName("text/plain 으로 온 JSON 도 읽음 (모르는 칸 lastBuildDate 는 무시)")
    void plainTextJson() {
        String body = """
                {"lastBuildDate":"Tue, 01 Dec 2026 16:44:17 +0900","total":1200,"start":1,"display":1,
                 "items":[{"title":"<b>손흥민</b> 멀티골","originallink":"https://example.com/a","link":"https://n.news.naver.com/a",
                           "description":"설명","pubDate":"Tue, 01 Dec 2026 16:30:00 +0900"}]}""";

        NaverNewsResponse res = client.parse(body);

        assertThat(res.total()).isEqualTo(1200);
        assertThat(res.items()).hasSize(1);
        assertThat(res.items().getFirst().title()).contains("손흥민");
    }

    @Test
    @DisplayName("JSON 이 아니거나 비었거나 items 가 없으면 null")
    void notJson() {
        assertThat(client.parse("Authentication failed")).isNull();
        assertThat(client.parse("<html><body>error</body></html>")).isNull();
        assertThat(client.parse("")).isNull();
        assertThat(client.parse(null)).isNull();
        assertThat(client.parse("{\"errorMessage\":\"quota\"}")).isNull();
    }
}
