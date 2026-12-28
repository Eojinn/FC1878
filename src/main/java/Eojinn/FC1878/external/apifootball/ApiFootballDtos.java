package Eojinn.FC1878.external.apifootball;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * API-Football v3 응답 중 쓰는 부분만 (GET /teams?league=&season=, GET /players?team=&season=&page=, GET /players/squads?team=).
 * 필드 이름은 API 그대로 (appearences · commited 처럼 철자가 틀린 것도 API 표기)
 */
public final class ApiFootballDtos {

    /** 응답을 담는 그릇이라 객체를 만들 일이 없음 */
    private ApiFootballDtos() {
    }

    /**
     * 공통 봉투. errors 는 문제가 없으면 빈 배열 [], 있으면 {"plan": "…", "requests": "…"} 같은 객체라서 Object 로 받음.
     * paging.total: 전체 페이지 수 (1페이지 = 20명)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlayersResponse(Object errors, Integer results, Paging paging, List<PlayerEntry> response) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Paging(Integer current, Integer total) {
    }

    /** 리그 · 시즌 참가 팀 목록 (GET /teams?league=&season=) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TeamsResponse(Object errors, Integer results, List<TeamEntry> response) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TeamEntry(TeamInfo team) {
    }

    /** 선수 한 명: 기본 정보 + 대회 · 팀별 기록 (시즌 중 이적하면 팀마다 한 줄씩) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlayerEntry(PlayerInfo player, List<Statistics> statistics) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlayerInfo(Integer id, String name, String firstname, String lastname, String nationality, String photo) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Statistics(TeamInfo team, LeagueInfo league, Games games, Shots shots, Goals goals, Passes passes,
                             Tackles tackles, Duels duels, Dribbles dribbles, Fouls fouls, Cards cards, Penalty penalty) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TeamInfo(Integer id, String name, String logo) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LeagueInfo(Integer id, String name, Integer season) {
    }

    /** rating 은 문자열 ("7.233333"), 출전이 없으면 null */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Games(@JsonProperty("appearences") Integer appearances, Integer lineups, Integer minutes,
                        String position, String rating) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Shots(Integer total, Integer on) {
    }

    /** conceded · saves 는 골키퍼 기록 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Goals(Integer total, Integer conceded, Integer assists, Integer saves) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Passes(Integer total, Integer key) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Tackles(Integer total, Integer blocks, Integer interceptions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Duels(Integer total, Integer won) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Dribbles(Integer attempts, Integer success) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Fouls(Integer drawn, Integer committed) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Cards(Integer yellow, Integer yellowred, Integer red) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Penalty(Integer saved) {
    }

    /** 팀의 지금 선수단 (GET /players/squads?team=, 시즌을 고르지 않음) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SquadsResponse(Object errors, Integer results, List<SquadEntry> response) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SquadEntry(TeamInfo team, List<SquadPlayer> players) {
    }

    /** 스쿼드 선수: 이름은 "M. Salah" 처럼 줄인 경우가 많고, number 는 지금 등번호 (없으면 null) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SquadPlayer(Integer id, String name, Integer age, Integer number, String position) {
    }
}
