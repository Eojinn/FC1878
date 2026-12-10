package Eojinn.FC1878.news;

import java.util.Arrays;
import java.util.List;

/**
 * 해외 매체 뉴스 주제 → RSS 피드 주소.
 * 피드는 각 매체가 공개한 RSS (키 없음). 한 피드가 실패해도 나머지 피드 기사는 보여 줌
 */
public enum GlobalNewsTopic {
    ALL("전체", List.of(
            new Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/rss.xml"),
            new Feed("ESPN", "https://www.espn.co.uk/espn/rss/football/news"),
            new Feed("The Guardian", "https://www.theguardian.com/football/rss"))),
    EPL("프리미어리그", List.of(new Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/premier-league/rss.xml"))),
    UCL("챔피언스리그", List.of(new Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/champions-league/rss.xml"))),
    EUROPE("유럽 축구", List.of(new Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/european/rss.xml"))),
    TRANSFER("이적설", List.of(new Feed("BBC Sport", "https://feeds.bbci.co.uk/sport/football/gossip/rss.xml")));

    private final String label;
    private final List<Feed> feeds;

    GlobalNewsTopic(String label, List<Feed> feeds) {
        this.label = label;
        this.feeds = feeds;
    }

    /** 화면에 보여 줄 주제 이름 */
    public String label() {
        return label;
    }

    /** 이 주제에서 읽을 피드들 */
    public List<Feed> feeds() {
        return feeds;
    }

    /** 모르는 값이면 전체 */
    public static GlobalNewsTopic from(String key) {
        return Arrays.stream(values()).filter(t -> t.name().equalsIgnoreCase(key)).findFirst().orElse(ALL);
    }

    /** RSS 피드 하나 (매체 이름, 주소) */
    public record Feed(String source, String url) {
    }
}
