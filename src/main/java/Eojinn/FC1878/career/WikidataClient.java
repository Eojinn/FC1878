package Eojinn.FC1878.career;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.*;

/**
 * Wikidata (누구나 쓸 수 있는 공개 데이터, CC0) 조회.
 * - 이름 검색: https://www.wikidata.org/w/api.php?action=wbsearchentities (이름 · 별칭 앞부분 일치)
 * - 축구 선수만 검색: action=query&list=search 에 haswbstatement:P106=Q937857 (직업 = 축구 선수) 조건
 * - 상세 질의: https://query.wikidata.org/sparql (SPARQL)
 * Wikidata 는 요청에 프로그램 이름(User-Agent)을 적도록 요구함.
 */
@Slf4j
@Component
public class WikidataClient {

    private static final String USER_AGENT = "FC1878/1.0 (https://github.com/Eojinn/FC1878; football community side project)";

    private final RestClient api;
    private final RestClient sparql;

    /** 검색 API 응답 대기 시간 (가벼워서 보통 1초 안쪽) */
    static final Duration SEARCH_TIMEOUT = Duration.ofSeconds(10);
    /**
     * SPARQL 응답 대기 시간. 질의 서버는 전 세계가 함께 써서 붐비면 10초를 넘기기도 함.
     * 서버 쪽 최대 처리 시간(60초)보다는 짧게 둬서 화면이 너무 오래 기다리지 않게
     */
    static final Duration SPARQL_TIMEOUT = Duration.ofSeconds(30);

    /** Wikidata 검색 API 와 SPARQL 질의 서버 연결 준비 (응답이 늦으면 포기하도록 시간 제한) */
    public WikidataClient() {
        this.api = RestClient.builder().requestFactory(factory(SEARCH_TIMEOUT))
                .baseUrl("https://www.wikidata.org").defaultHeader("User-Agent", USER_AGENT).build();
        this.sparql = RestClient.builder().requestFactory(factory(SPARQL_TIMEOUT))
                .baseUrl("https://query.wikidata.org").defaultHeader("User-Agent", USER_AGENT).build();
    }

    /** 연결 5초, 응답은 readTimeout 까지 기다리는 연결 설정 */
    private static SimpleClientHttpRequestFactory factory(Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(readTimeout);
        return factory;
    }

    /** 이름으로 항목 검색 → Q 번호 목록 (검색 순서 유지). 결과가 없으면 빈 목록, 연결 실패 · 시간 초과면 null */
    public List<String> search(String name, String language) {
        try {
            SearchResponse res = api.get()
                    .uri(u -> u.path("/w/api.php")
                            .queryParam("action", "wbsearchentities")
                            .queryParam("search", name)
                            .queryParam("language", language)
                            .queryParam("uselang", language)
                            .queryParam("type", "item")
                            .queryParam("limit", 10)
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(SearchResponse.class);
            if (res == null || res.search() == null) return List.of();
            return res.search().stream().map(SearchItem::id).filter(Objects::nonNull).toList();
        } catch (RestClientException e) {
            log.warn("Wikidata 검색 실패 name={}: {}", name, e.getMessage());
            return null; // 실패(null)와 결과 없음(빈 목록)을 구분해야 "찾지 못함"으로 잘못 저장하지 않음
        }
    }

    /** SPARQL 결과를 [{변수: 값}] 으로. 실패하면 null */
    public List<Map<String, String>> query(String sparqlQuery) {
        try {
            SparqlResponse res = sparql.get()
                    .uri(u -> u.path("/sparql").queryParam("query", "{q}").queryParam("format", "json").build(sparqlQuery))
                    .accept(MediaType.parseMediaType("application/sparql-results+json"))
                    .retrieve()
                    .body(SparqlResponse.class);
            if (res == null || res.results() == null || res.results().bindings() == null) return List.of();
            List<Map<String, String>> rows = new ArrayList<>();
            for (Map<String, Binding> b : res.results().bindings()) {
                Map<String, String> row = new HashMap<>();
                b.forEach((k, v) -> row.put(k, v == null ? null : v.value()));
                rows.add(row);
            }
            return rows;
        } catch (RestClientException e) {
            log.warn("Wikidata 질의 실패: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 축구 선수(직업 P106 = Q937857)만 이름으로 검색 → Q 번호 목록 (검색 순서 유지, 최대 20개).
     * "João Gomes" · "Rodri" 처럼 흔한 이름은 일반 검색 상위 10개가 다른 사람으로 차서, 처음부터 축구 선수만 받으려고 씀.
     * 결과가 없으면 빈 목록, 연결 실패 · 시간 초과면 null
     */
    public List<String> searchFootballers(String name) {
        try {
            QuerySearchResponse res = api.get()
                    .uri(u -> u.path("/w/api.php")
                            .queryParam("action", "query")
                            .queryParam("list", "search")
                            .queryParam("srsearch", "{q}")
                            .queryParam("srnamespace", 0)
                            .queryParam("srlimit", 20)
                            .queryParam("format", "json")
                            .build(name + " haswbstatement:P106=Q937857"))
                    .retrieve()
                    .body(QuerySearchResponse.class);
            if (res == null || res.query() == null || res.query().search() == null) return List.of();
            return res.query().search().stream().map(QueryHit::title)
                    .filter(t -> t != null && t.matches("Q\\d+")).toList();
        } catch (RestClientException e) {
            log.warn("Wikidata 축구 선수 검색 실패 name={}: {}", name, e.getMessage());
            return null;
        }
    }

    /** 이름 검색 응답 */
    record SearchResponse(List<SearchItem> search) {
    }

    /** 축구 선수 검색(list=search) 응답 */
    record QuerySearchResponse(QueryPart query) {
    }

    /** 검색 결과 목록 */
    record QueryPart(List<QueryHit> search) {
    }

    /** 검색 결과 한 개 (title = Q 번호) */
    record QueryHit(String title) {
    }

    /** 이름 검색 결과 한 개 (Q 번호, 이름, 설명) */
    record SearchItem(String id, String label, String description) {
    }

    /** SPARQL 질의 응답 */
    record SparqlResponse(Results results) {
    }

    /** SPARQL 결과 줄 목록 (항목 이름 → 값) */
    record Results(List<Map<String, Binding>> bindings) {
    }

    /** SPARQL 결과 값 하나 */
    record Binding(String type, String value) {
    }
}
