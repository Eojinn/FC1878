package Eojinn.FC1878.external.apifootball;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API-Football 연동 설정 (application.yaml 의 apifootball.*). 선수 세부 기록(태클 · 가로채기 · 선방 · 평점 …)용.
 * 무료 플랜은 하루 100회라서, 리그마다 선수 기록(1회 = 20명)을 몇 번에 나눠 받고 DB 에 저장해 둠.
 *
 * @param enabled     false 면 동기화하지 않음 (키가 없어도 동기화 안 함)
 * @param baseUrl     API 주소 (API-Sports 직접 가입: https://v3.football.api-sports.io)
 * @param key         API 키 (환경변수 API_FOOTBALL_KEY 또는 config/application.yaml 에만)
 * @param dailyLimit  하루에 쓸 최대 요청 수 (무료 100회 중 여유를 남겨 둠)
 * @param pagesPerRun 한 번 돌 때 받을 최대 페이지 수 (분당 요청 제한 때문에 요청 사이 6.5초 쉼)
 * @param refreshHours 리그 하나를 끝까지 받은 뒤 다시 받기까지 기다리는 시간
 * @param leagues     football-data.org 대회 ID → API-Football 리그 ID (적은 순서대로 먼저 받음)
 * @param season      받을 시즌 (시즌 시작 연도). 무료 플랜은 지난 시즌만 열려 있어서(예: 2022~2024) 직접 정함.
 *                    비우면 순위표와 같은 이번 시즌 (유료 플랜용)
 * @param seasonOverrides 대회별로 시즌을 따로 정할 때 (football-data.org 대회 ID → 시즌). 월드컵 · 유로처럼 4년마다 열리는 대회용
 * @param maxPages    한 팀에서 받을 최대 페이지 수 (무료 플랜은 page 3까지만 허용, 팀 선수단은 보통 2페이지)
 */
@ConfigurationProperties(prefix = "apifootball")
public record ApiFootballProperties(boolean enabled, String baseUrl, String key, Integer dailyLimit,
                                    Integer pagesPerRun, Integer refreshHours, Map<Integer, Integer> leagues,
                                    Integer season, Map<Integer, Integer> seasonOverrides, Integer maxPages) {

    /** 비어 있는 값은 기본값으로, 키에 예시 문구 · 한글 같은 게 들어 있으면 서버 시작 때 바로 알려 줌 */
    public ApiFootballProperties {
        if (key != null && !key.isBlank() && !key.trim().matches("[A-Za-z0-9]+")) {
            throw new IllegalStateException("apifootball.key 값이 올바르지 않아요. "
                    + "config/application.yaml 의 apifootball.key 에 API-Football 키(영문·숫자)를 넣었는지 확인해 주세요. "
                    + "키가 없으면 그 줄을 지우거나 # 으로 주석 처리하면 돼요.");
        }
        key = key == null ? null : key.trim();
        if (baseUrl == null || baseUrl.isBlank()) baseUrl = "https://v3.football.api-sports.io";
        if (dailyLimit == null || dailyLimit <= 0) dailyLimit = 90;
        if (pagesPerRun == null || pagesPerRun <= 0) pagesPerRun = 8;
        if (refreshHours == null || refreshHours <= 0) refreshHours = 24;
        if (maxPages == null || maxPages <= 0) maxPages = 3;
        leagues = leagues == null ? Map.of() : new LinkedHashMap<>(leagues);
        seasonOverrides = seasonOverrides == null ? Map.of() : Map.copyOf(seasonOverrides);
    }

    /**
     * 이 대회에서 받을 시즌: 대회별 지정 → 설정한 시즌 → (둘 다 없으면) currentSeason(순위표의 이번 시즌)
     *
     * @param externalId football-data.org 대회 ID
     */
    public int seasonFor(Integer externalId, int currentSeason) {
        Integer s = seasonOverrides.get(externalId);
        if (s != null) return s;
        return season != null ? season : currentSeason;
    }

    /** 키가 있고 켜져 있을 때만 동기화 */
    public boolean active() {
        return enabled && key != null && !key.isBlank();
    }
}
