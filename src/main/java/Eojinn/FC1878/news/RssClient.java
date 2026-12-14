package Eojinn.FC1878.news;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RSS 피드 읽기 (BBC · ESPN · 가디언 등 해외 매체). 실패하면 빈 목록.
 * 외부 XML 이라 DOCTYPE · 외부 엔티티를 막고 읽음 (XXE 공격 방지)
 */
@Slf4j
@Component
public class RssClient {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    /** "Wed, 10 Dec 2026 05:12:33 EST" 처럼 RFC 1123 에 없는 시간대 이름도 읽기 */
    private static final DateTimeFormatter ZONE_NAME = DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss zzz", Locale.ENGLISH);

    /** 피드 하나 최대 크기 (보통 수십 KB, 이상하게 큰 응답으로 메모리를 쓰지 않게) */
    static final int MAX_BYTES = 2 * 1024 * 1024;

    private final RestClient restClient;

    /** 피드 서버가 느리면 오래 기다리지 않도록 시간 제한 */
    public RssClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("User-Agent", "FC1878/1.0 (football community; RSS reader)")
                .defaultHeader("Accept", "application/rss+xml, application/xml, text/xml")
                .build();
    }

    /** 피드 하나 읽기 (실패하면 빈 목록) */
    public List<RssItem> fetch(String url) {
        try {
            byte[] body = restClient.get().uri(url).exchange((req, res) -> {
                if (!res.getStatusCode().is2xxSuccessful()) throw new IllegalStateException("HTTP " + res.getStatusCode().value());
                try (var in = res.getBody()) {
                    byte[] bytes = in.readNBytes(MAX_BYTES + 1);
                    if (bytes.length > MAX_BYTES) throw new IllegalStateException("피드가 너무 커요 (" + MAX_BYTES / 1024 + "KB 넘음)");
                    return bytes;
                }
            });
            return body == null || body.length == 0 ? List.of() : parse(body);
        } catch (Exception e) {
            log.warn("RSS 읽기 실패 {}: {}", url, e.toString());
            return List.of();
        }
    }

    /** RSS XML → 기사 목록 (<item> 의 title · link · description · pubDate) */
    static List<RssItem> parse(byte[] xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        Document doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        NodeList nodes = doc.getElementsByTagName("item");
        List<RssItem> items = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element e = (Element) nodes.item(i);
            String title = text(e, "title");
            String link = text(e, "link");
            if (title == null || link == null) continue;
            items.add(new RssItem(title, text(e, "description"), link, parseDate(text(e, "pubDate"))));
        }
        return items;
    }

    /** 자식 태그 글자 (없으면 null) */
    private static String text(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() == 0) return null;
        String t = list.item(0).getTextContent();
        return t == null || t.isBlank() ? null : t.trim();
    }

    /** RSS 날짜 → 한국 시간 (못 읽으면 null) */
    static LocalDateTime parseDate(String s) {
        if (s == null) return null;
        for (DateTimeFormatter fmt : List.of(DateTimeFormatter.RFC_1123_DATE_TIME, ZONE_NAME)) {
            try {
                return ZonedDateTime.parse(s.trim(), fmt).withZoneSameInstant(KST).toLocalDateTime();
            } catch (Exception ignored) {
                // 다음 형식으로
            }
        }
        return null;
    }

    /** 피드의 기사 하나 (description 에 HTML 이 섞일 수 있음) */
    public record RssItem(String title, String description, String link, LocalDateTime publishedAt) {
    }
}
