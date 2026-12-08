package Eojinn.FC1878.news;

import Eojinn.FC1878.news.NewsDtos.NaverNewsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectReader;

/**
 * 네이버 API 허브 뉴스 검색 (GET /search/v1/news). 하루 25,000회 제한.
 * 인증 헤더: X-NCP-APIGW-API-KEY-ID (Client ID), X-NCP-APIGW-API-KEY (Client Secret)
 * 응답 Content-Type 이 JSON 이 아니라 text/plain 으로 올 때가 있어서 글자로 받은 뒤 직접 JSON 으로 읽음
 */
@Slf4j
@Component
public class NaverNewsClient {

    private static final int LOG_PREVIEW = 300;

    private final RestClient restClient;
    private final ObjectReader reader;

    /** 네이버 뉴스 검색 API 연결 준비 (인증 헤더) */
    public NaverNewsClient(NewsProperties props, ObjectMapper objectMapper) {
        this.restClient = RestClient.builder()
                .baseUrl(props.naverBaseUrl())
                .defaultHeader("X-NCP-APIGW-API-KEY-ID", props.naverClientId() == null ? "" : props.naverClientId())
                .defaultHeader("X-NCP-APIGW-API-KEY", props.naverClientSecret() == null ? "" : props.naverClientSecret())
                .build();
        this.reader = objectMapper.readerFor(NaverNewsResponse.class)
                .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    /** 최신순 검색. 실패하면 null */
    public NaverNewsResponse search(String query, int start, int display) {
        String body;
        try {
            body = restClient.get()
                    .uri(u -> u.path("/search/v1/news")
                            .queryParam("query", query)
                            .queryParam("start", start)
                            .queryParam("display", display)
                            .queryParam("sort", "date")
                            .build())
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            // 401: 키가 틀림, 429: 호출 한도 초과, 400 SE01~SE06: 요청 값 문제
            log.warn("네이버 뉴스 검색 오류: HTTP {} {}", e.getStatusCode().value(), preview(e.getResponseBodyAsString()));
            return null;
        } catch (RestClientException e) {
            log.warn("네이버 뉴스 검색 연결 실패: {}", e.getMessage());
            return null;
        }
        return parse(body);
    }

    /** 응답 글자 → 뉴스 목록. JSON 이 아니면(안내 문구 · HTML 등) 앞부분을 로그에 남기고 null */
    NaverNewsResponse parse(String body) {
        if (body == null || body.isBlank()) {
            log.warn("네이버 뉴스 검색 응답이 비어 있어요");
            return null;
        }
        try {
            NaverNewsResponse res = reader.readValue(body);
            if (res == null || res.items() == null) {
                log.warn("네이버 뉴스 검색 응답에 기사 목록(items)이 없어요: {}", preview(body));
                return null;
            }
            return res;
        } catch (RuntimeException e) {
            log.warn("네이버 뉴스 검색 응답을 읽지 못했어요 (JSON 아님): {}", preview(body));
            return null;
        }
    }

    /** 로그에 남길 수 있게 응답 앞부분만 한 줄로 자름 */
    private static String preview(String s) {
        if (s == null) return "";
        String one = s.replaceAll("\\s+", " ").trim();
        return one.length() <= LOG_PREVIEW ? one : one.substring(0, LOG_PREVIEW) + "…";
    }
}
