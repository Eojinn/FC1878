package Eojinn.FC1878.football.dto;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Standing;
import Eojinn.FC1878.football.domain.Team;

import java.time.LocalDateTime;
import java.util.List;

/** 리그 · 팀 · 경기 · 순위 응답 형식 모음 */
public final class FootballDtos {
    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private FootballDtos() {
    }

    /** 리그 응답 */
    public record LeagueResponse(Long id, Integer externalId, String name, String country, String logoUrl) {
        /** 리그 엔티티를 응답으로 (이름은 한글 우선) */
        public static LeagueResponse from(League l) {
            return new LeagueResponse(l.getId(), l.getExternalId(), l.getDisplayName(), l.getCountry(), l.getLogoUrl());
        }
    }

    /** form: 최근 5경기 승무패 "WDLWW" (왼쪽이 오래된 경기, 없으면 null) */
    public record TeamResponse(Long id, String name, String logoUrl, String form) {
        /** 팀 엔티티를 응답으로 (이름은 한글 우선) */
        public static TeamResponse from(Team t) {
            return new TeamResponse(t.getId(), t.getDisplayName(), t.getLogoUrl(), t.getRecentForm());
        }
    }

    /** 경기 응답 (상태: SCHEDULED / LIVE / FINISHED …, elapsed: 진행 시간(분), 승부차기 점수 포함) */
    public record FixtureResponse(Long id, LeagueResponse league, String round, LocalDateTime kickoffAt,
                                  String status, Integer elapsed,
                                  TeamResponse home, TeamResponse away,
                                  Integer homeScore, Integer awayScore,
                                  Integer homePenalty, Integer awayPenalty) {
        /** 경기 엔티티를 응답으로 */
        public static FixtureResponse from(Fixture f) {
            return new FixtureResponse(f.getId(), LeagueResponse.from(f.getLeague()), f.getRound(), f.getKickoffAt(),
                    f.getStatus().name(), f.getElapsed(),
                    TeamResponse.from(f.getHomeTeam()), TeamResponse.from(f.getAwayTeam()),
                    f.getHomeScore(), f.getAwayScore(), f.getHomePenalty(), f.getAwayPenalty());
        }
    }

    /** 홈 화면처럼 리그별로 묶어서 보여주기 위한 응답 */
    public record LeagueFixturesResponse(LeagueResponse league, List<FixtureResponse> fixtures) {
    }

    /** 순위표 한 줄 응답 */
    public record StandingResponse(int rank, TeamResponse team, int played, int win, int draw, int lose,
                                   int goalsFor, int goalsAgainst, int goalDiff, int points, String form,
                                   String group) {
        /** 순위표 엔티티를 응답으로 (group: 조 이름, 조가 없는 리그는 null) */
        public static StandingResponse from(Standing s) {
            return new StandingResponse(s.getRank(), TeamResponse.from(s.getTeam()), s.getPlayed(), s.getWin(),
                    s.getDraw(), s.getLose(), s.getGoalsFor(), s.getGoalsAgainst(), s.getGoalDiff(),
                    s.getPoints(), s.getForm(), s.getGroupName());
        }
    }

    /**
     * 실시간 순위표의 경기 한 건.
     * homePending/awayPending: 그 팀의 순위표 줄에 이 경기 결과를 더해야 하면 true
     * (진행 중이면 둘 다 true, 끝난 경기는 순위표가 아직 갱신되지 않은 팀만 true)
     */
    public record LiveTableMatch(FixtureResponse fixture, boolean homePending, boolean awayPending) {
    }

    /** 실시간 순위표: 저장된 순위표 + 아직 반영 안 된 경기 (계산은 프론트에서, 실시간 스코어가 오면 다시 계산) */
    public record LiveTableResponse(List<StandingResponse> standings, List<LiveTableMatch> matches) {
    }

    /** 토너먼트 한 라운드 (예: "16강")와 그 경기들 */
    public record KnockoutRound(String round, List<FixtureResponse> fixtures) {
    }

    /** 대회 경기를 조별리그(챔스는 리그 페이즈)와 토너먼트로 나눈 응답 */
    public record TournamentResponse(Integer season, List<FixtureResponse> groupStage, List<KnockoutRound> knockout) {
    }
}
