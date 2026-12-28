package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.apifootball.ApiFootballDtos.PlayersResponse;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.SquadEntry;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.SquadsResponse;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.TeamEntry;
import Eojinn.FC1878.external.apifootball.ApiFootballDtos.TeamsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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

    /** 응답을 아예 못 받았을 때(인터넷 끊김 · 절전 직후 · 주소 못 찾음)의 오류 글. API-Football 이 보낸 오류와 달리 요청이 닿지 않은 것 */
    public static final String UNREACHABLE = "연결 실패";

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
     * 리그 · 시즌 참가 팀 ID 목록 (요청 1회). 무료 플랜은 선수 목록을 page 3(60명)까지만 줘서 팀별로 받으려고 씀
     */
    public TeamsResult teams(int apiLeagueId, int season) {
        throttle();
        try {
            ResponseEntity<TeamsResponse> res = restClient.get()
                    .uri(u -> u.path("/teams").queryParam("league", apiLeagueId).queryParam("season", season).build())
                    .retrieve()
                    .toEntity(TeamsResponse.class);
            Integer remaining = remaining(res);
            TeamsResponse body = res.getBody();
            if (body == null) return new TeamsResult(List.of(), remaining, "빈 응답");
            List<Integer> ids = body.response() == null ? List.of() : body.response().stream()
                    .map(TeamEntry::team).filter(Objects::nonNull).map(ApiFootballDtos.TeamInfo::id)
                    .filter(Objects::nonNull).distinct().toList();
            return new TeamsResult(ids, remaining, errorText(body.errors()));
        } catch (RestClientResponseException e) {
            log.warn("API-Football 팀 목록 실패 league={} season={} status={}", apiLeagueId, season, e.getStatusCode().value());
            return new TeamsResult(List.of(), null, "HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            log.warn("API-Football 팀 목록 실패 league={} season={}: {}", apiLeagueId, season, e.getMessage());
            return new TeamsResult(List.of(), null, UNREACHABLE);
        }
    }

    /**
     * 팀 · 시즌 선수 기록 한 페이지 (20명, 요청 1회). 기록에는 그 시즌 여러 대회가 섞여 있어서 쓰는 쪽에서 리그로 거름.
     * remainingToday: 응답 헤더 x-ratelimit-requests-remaining (오늘 남은 요청 수, 모르면 null)
     * error: 플랜 제한 · 키 오류 같은 문제 (없으면 null)
     */
    public PageResult players(int apiTeamId, int season, int page) {
        throttle();
        try {
            ResponseEntity<PlayersResponse> res = restClient.get()
                    .uri(u -> u.path("/players")
                            .queryParam("team", apiTeamId)
                            .queryParam("season", season)
                            .queryParam("page", page)
                            .build())
                    .retrieve()
                    .toEntity(PlayersResponse.class);
            PlayersResponse body = res.getBody();
            return new PageResult(body, remaining(res), body == null ? "빈 응답" : errorText(body.errors()));
        } catch (RestClientResponseException e) {
            log.warn("API-Football 요청 실패 team={} season={} page={} status={}", apiTeamId, season, page, e.getStatusCode().value());
            return new PageResult(null, null, "HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            log.warn("API-Football 요청 실패 team={} season={} page={}: {}", apiTeamId, season, page, e.getMessage());
            return new PageResult(null, null, UNREACHABLE);
        }
    }

    /** 팀의 지금 선수단 · 등번호 (요청 1회). 시즌을 고르지 않는 요청이라 무료 플랜도 지금 정보를 줌 */
    public SquadResult squad(int apiTeamId) {
        throttle();
        try {
            ResponseEntity<SquadsResponse> res = restClient.get()
                    .uri(u -> u.path("/players/squads").queryParam("team", apiTeamId).build())
                    .retrieve()
                    .toEntity(SquadsResponse.class);
            SquadsResponse body = res.getBody();
            if (body == null) return new SquadResult(null, remaining(res), "빈 응답");
            SquadEntry entry = body.response() == null || body.response().isEmpty() ? null : body.response().get(0);
            return new SquadResult(entry, remaining(res), errorText(body.errors()));
        } catch (RestClientResponseException e) {
            log.warn("API-Football 스쿼드 실패 team={} status={}", apiTeamId, e.getStatusCode().value());
            return new SquadResult(null, null, "HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            log.warn("API-Football 스쿼드 실패 team={}: {}", apiTeamId, e.getMessage());
            return new SquadResult(null, null, UNREACHABLE);
        }
    }

    /** 응답 헤더의 오늘 남은 요청 수 */
    private static Integer remaining(ResponseEntity<?> res) {
        return parseInt(res.getHeaders().getFirst("x-ratelimit-requests-remaining"));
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
        /** 요청이 API-Football 에 닿지 않았음 (한도에서 안 뺌 · 대회에 오류로 안 남김) */
        public boolean unreachable() {
            return UNREACHABLE.equals(error);
        }
    }

    /** 팀 목록 결과 (teamIds: API-Football 팀 ID) */
    public record TeamsResult(List<Integer> teamIds, Integer remainingToday, String error) {
        /** 요청이 API-Football 에 닿지 않았음 (한도에서 안 뺌 · 대회에 오류로 안 남김) */
        public boolean unreachable() {
            return UNREACHABLE.equals(error);
        }
    }

    /** 스쿼드 결과 (entry: 팀 + 선수 목록, 팀이 없으면 null) */
    public record SquadResult(SquadEntry entry, Integer remainingToday, String error) {
        /** 요청이 API-Football 에 닿지 않았음 (한도에서 안 뺌 · 오류로 안 남김) */
        public boolean unreachable() {
            return UNREACHABLE.equals(error);
        }
    }
}
