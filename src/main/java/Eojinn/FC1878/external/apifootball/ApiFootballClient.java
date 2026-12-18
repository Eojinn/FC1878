package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.apifootball.ApiFootballDtos.PlayersResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Collection;
import java.util.Map;

/**
 * API-Football v3 클라이언트 (API-Sports 직접 가입 기준: 헤더 x-apisports-key, GET 요청만).
 * 무료 플랜은 하루 100회 · 분당 요청 제한이 있어서 요청 사이를 6.5초 띄움
 */
@Slf4j
@Component
public class ApiFootballClient {

    private static final long MIN_GAP_MS = 6_500;

    private final RestClient restClient;
    private long lastRequestAt = 0;

    /** API 주소 · 키 헤더 준비 (키가 없으면 빈 값: 동기화 자체가 안 돌아서 요청도 안 감) */
    public ApiFootballClient(ApiFootballProperties props) {
        this.restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .defaultHeader("x-apisports-key", props.key() == null ? "" : props.key())
                .build();
    }

    /** 직전 요청에서 6.5초가 안 지났으면 기다림 */
    private synchronized void throttle() {
        long wait = lastRequestAt + MIN_GAP_MS - System.currentTimeMillis();
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastRequestAt = System.currentTimeMillis();
    }

    /**
     * 리그 · 시즌 선수 기록 한 페이지 (20명, 요청 1회).
     * remainingToday: 응답 헤더 x-ratelimit-requests-remaining (오늘 남은 요청 수, 모르면 null)
     * error: 플랜 제한 · 키 오류 같은 문제 (없으면 null)
     */
    public PageResult players(int apiLeagueId, int season, int page) {
        throttle();
        try {
            ResponseEntity<PlayersResponse> res = restClient.get()
                    .uri(u -> u.path("/players")
                            .queryParam("league", apiLeagueId)
                            .queryParam("season", season)
                            .queryParam("page", page)
                            .build())
                    .retrieve()
                    .toEntity(PlayersResponse.class);
            Integer remaining = parseInt(res.getHeaders().getFirst("x-ratelimit-requests-remaining"));
            PlayersResponse body = res.getBody();
            return new PageResult(body, remaining, body == null ? "빈 응답" : errorText(body.errors()));
        } catch (RestClientResponseException e) {
            log.warn("API-Football 요청 실패 league={} season={} page={} status={}", apiLeagueId, season, page, e.getStatusCode().value());
            return new PageResult(null, null, "HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            log.warn("API-Football 요청 실패 league={} season={} page={}: {}", apiLeagueId, season, page, e.getMessage());
            return new PageResult(null, null, "연결 실패");
        }
    }

    /**
     * errors 를 한 줄 글로. 문제가 없으면 빈 배열 [] 또는 빈 객체 {} → null.
     * 예) {"plan": "Free plans do not have access to this season, try from 2022 to 2024."}
     */
    static String errorText(Object errors) {
        if (errors == null) return null;
        if (errors instanceof Map<?, ?> m) {
            if (m.isEmpty()) return null;
            StringBuilder sb = new StringBuilder();
            m.forEach((k, v) -> sb.append(sb.isEmpty() ? "" : " / ").append(k).append(": ").append(v));
            return trim(sb.toString());
        }
        if (errors instanceof Collection<?> c) return c.isEmpty() ? null : trim(c.toString());
        String s = errors.toString();
        return s.isBlank() ? null : trim(s);
    }

    private static String trim(String s) {
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    private static Integer parseInt(String s) {
        try {
            return s == null ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 한 페이지 결과 */
    public record PageResult(PlayersResponse body, Integer remainingToday, String error) {
    }
}
