package Eojinn.FC1878.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;
import java.util.List;

/** football-data.org v4 응답 중 필요한 필드만 매핑 (https://docs.football-data.org/general/v4/) */
public final class FootballDataDtos {
    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private FootballDataDtos() {
    }

    // ---- 공통 ----
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Area(String name) {
    }

    /** 대회 정보 (id, 이름, 코드 예: PL, 엠블럼) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Competition(Integer id, String name, String code, String emblem) {
    }

    /** 경기 · 순위에 나오는 팀 정보 (짧은 이름 shortName, 약자 tla, 엠블럼 crest) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TeamRef(Integer id, String name, String shortName, String tla, String crest) {
        /** "Manchester City FC" 보다 "Man City" 처럼 짧은 이름을 우선 사용 */
        public String displayName() {
            return shortName != null && !shortName.isBlank() ? shortName : name;
        }
    }

    /** 시즌 정보 (시작일 예: "2026-08-15") */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Season(String startDate) {
        /** 시즌 시작 연도 (2026-27 시즌이면 2026) */
        public Integer startYear() {
            return startDate == null || startDate.length() < 4 ? null : Integer.valueOf(startDate.substring(0, 4));
        }
    }

    // ---- /v4/matches ----
    @JsonIgnoreProperties(ignoreUnknown = true)
    /** GET /competitions/{code}/teams 응답 (팀마다 squad 가 오면 그대로 사용) */
    public record CompetitionTeamsResponse(List<CompetitionTeam> teams) {
    }

    /** 대회 참가 팀 (스쿼드 포함) */
    public record CompetitionTeam(Integer id, String name, String shortName, String crest, List<SquadPlayer> squad) {
    }

    /** GET /teams/{id} 응답 (팀 정보 + 스쿼드) */
    public record TeamDetail(Integer id, String name, String shortName, String crest, String address, String website,
                             Integer founded, String clubColors, String venue, Coach coach, List<SquadPlayer> squad) {
    }

    /** 감독 (이름, 국적) */
    public record Coach(String name, String nationality) {
    }

    /** position 예: "Goalkeeper", "Centre-Back", "Defence", "Central Midfield", "Offence". dateOfBirth 예: "2001-09-05" */
    public record SquadPlayer(Integer id, String name, String position, String dateOfBirth, Integer shirtNumber,
                              String nationality) {
    }

    /** GET /competitions/{code}/scorers (득점 순위: 골·도움·페널티·출전 경기) */
    public record ScorersResponse(Competition competition, Season season, List<Scorer> scorers) {
    }

    /** 득점 순위 한 줄 (선수, 팀, 경기 수, 골, 도움, PK 골) */
    public record Scorer(SquadPlayer player, TeamRef team, Integer playedMatches, Integer goals, Integer assists,
                         Integer penalties) {
    }

    /** 경기 목록 응답 */
    public record MatchesResponse(List<Match> matches) {
    }

    /** 경기 한 건 (상태 예: SCHEDULED / IN_PLAY / FINISHED, stage: 리그 / 토너먼트 단계) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Match(Integer id, Area area, Competition competition, Season season, OffsetDateTime utcDate,
                        String status, Object minute, Integer matchday, String stage,
                        TeamRef homeTeam, TeamRef awayTeam, Score score) {
        /** minute 은 90 같은 숫자나 "45+2" 같은 문자열로 올 수 있음 → 앞쪽 숫자만 사용 */
        public Integer minuteValue() {
            if (minute instanceof Number n) return n.intValue();
            if (minute instanceof String s) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\d+").matcher(s.trim());
                return m.find() ? Integer.valueOf(m.group()) : null;
            }
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    /** winner: HOME_TEAM · AWAY_TEAM · DRAW (승부차기까지 반영된 최종 승자) */
    public record Score(String duration, Goals fullTime, Goals regularTime, Goals extraTime, Goals penalties, String winner) {
    }

    /** 홈 · 원정 점수 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Goals(Integer home, Integer away) {
    }

    // ---- /v4/competitions/{code}/standings ----
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StandingsResponse(Area area, Competition competition, Season season, List<StandingGroup> standings) {
    }

    /** 순위표 묶음 (type: TOTAL 전체 / HOME 홈 / AWAY 원정, 챔스 조별 리그면 group) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StandingGroup(String stage, String type, String group, List<TableRow> table) {
    }

    /** 순위표 한 줄 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TableRow(int position, TeamRef team, int playedGames, String form, int won, int draw, int lost,
                           int points, int goalsFor, int goalsAgainst) {
    }

    /**
     * 경기 하나 상세 (GET /matches/{id}) 중 라인업 부분.
     * 라인업 · 벤치 · 포메이션은 football-data.org Deep Data 플랜부터 채워짐 (무료 플랜은 비어 있음)
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MatchDetail(Integer id, String status, LineupTeam homeTeam, LineupTeam awayTeam) {
    }

    /** 경기 상세의 한 팀: 포메이션(예: "4-3-3"), 감독, 선발 11명(lineup), 교체 명단(bench) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineupTeam(Integer id, String name, String shortName, String formation, Coach coach,
                             List<LineupPlayer> lineup, List<LineupPlayer> bench) {
    }

    /** 라인업의 선수 한 명 (position 예: "Goalkeeper", "Centre-Back", "Left Winger", 없을 수도 있음) */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineupPlayer(Integer id, String name, String position, Integer shirtNumber) {
    }
}
