package Eojinn.FC1878.football.stats;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.dto.FootballDtos.LeagueResponse;
import Eojinn.FC1878.football.dto.FootballDtos.TeamResponse;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 팀 기록 (통계 화면): 저장해 둔 끝난 경기 결과로 팀별 득점 · 실점 · 무실점 · 홈/원정 성적 · 연승을 계산.
 * football-data.org 무료 플랜에는 슈팅 · 점유율 같은 경기 통계가 없어서, 스코어로 알 수 있는 기록만 다룸.
 * 승부차기로 끝난 토너먼트 경기는 연장까지의 스코어로 계산 (승부차기는 무승부로 봄).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamStatsService {

    private final LeagueRepository leagueRepository;
    private final FixtureRepository fixtureRepository;

    /** 리그 · 시즌의 팀 기록 (끝난 경기가 없으면 빈 목록) */
    public TeamStatsResponse teamStats(Long leagueId, Integer season) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEAGUE_NOT_FOUND));
        // findSeason 은 킥오프 순이라 연승 계산에 그대로 씀
        List<Fixture> finished = fixtureRepository.findSeason(leagueId, season).stream()
                .filter(f -> f.getStatus() == FixtureStatus.FINISHED && f.getHomeScore() != null && f.getAwayScore() != null)
                .toList();

        Map<Long, Acc> byTeam = new LinkedHashMap<>();
        int goals = 0, homeWins = 0, draws = 0, awayWins = 0;
        for (Fixture f : finished) {
            int h = f.getHomeScore(), a = f.getAwayScore();
            goals += h + a;
            if (h > a) homeWins++;
            else if (h < a) awayWins++;
            else draws++;
            acc(byTeam, f.getHomeTeam()).add(true, h, a);
            acc(byTeam, f.getAwayTeam()).add(false, a, h);
        }

        // 기본 순서: 득점 많은 순 → 실점 적은 순 → 이름 (화면에서 다시 정렬할 수 있음)
        List<TeamStatRow> rows = byTeam.values().stream()
                .map(Acc::toRow)
                .sorted(Comparator.comparingInt((TeamStatRow r) -> r.total().goalsFor()).reversed()
                        .thenComparingInt(r -> r.total().goalsAgainst())
                        .thenComparing(r -> r.team().name(), Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return new TeamStatsResponse(LeagueResponse.from(league), season,
                new Summary(finished.size(), goals, homeWins, draws, awayWins), rows);
    }

    private static Acc acc(Map<Long, Acc> byTeam, Team team) {
        return byTeam.computeIfAbsent(team.getId(), id -> new Acc(team));
    }

    /** 한 팀의 기록을 경기 순서대로 쌓는 계산기 */
    static final class Acc {
        private final Team team;
        private final Place total = new Place(), home = new Place(), away = new Place();
        private int cleanSheets, failedToScore;
        private int winRun, unbeatenRun, bestWinRun, bestUnbeatenRun;
        /** 가장 큰 점수 차 승리 (같은 차이면 골 많은 경기) */
        private int bestWinFor = -1, bestWinAgainst;

        Acc(Team team) {
            this.team = team;
        }

        void add(boolean isHome, int scored, int conceded) {
            total.add(scored, conceded);
            (isHome ? home : away).add(scored, conceded);
            if (conceded == 0) cleanSheets++;
            if (scored == 0) failedToScore++;
            winRun = scored > conceded ? winRun + 1 : 0;
            unbeatenRun = scored >= conceded ? unbeatenRun + 1 : 0;
            bestWinRun = Math.max(bestWinRun, winRun);
            bestUnbeatenRun = Math.max(bestUnbeatenRun, unbeatenRun);
            if (scored > conceded) {
                int diff = scored - conceded, bestDiff = bestWinFor - bestWinAgainst;
                if (bestWinFor < 0 || diff > bestDiff || (diff == bestDiff && scored > bestWinFor)) {
                    bestWinFor = scored;
                    bestWinAgainst = conceded;
                }
            }
        }

        TeamStatRow toRow() {
            return new TeamStatRow(TeamResponse.from(team), total.toTotals(), home.toTotals(), away.toTotals(),
                    cleanSheets, failedToScore, bestWinRun, bestUnbeatenRun, winRun, unbeatenRun,
                    bestWinFor < 0 ? null : bestWinFor + "-" + bestWinAgainst);
        }
    }

    /** 전체 · 홈 · 원정 한 묶음 */
    static final class Place {
        private int played, win, draw, lose, goalsFor, goalsAgainst;

        void add(int scored, int conceded) {
            played++;
            goalsFor += scored;
            goalsAgainst += conceded;
            if (scored > conceded) win++;
            else if (scored < conceded) lose++;
            else draw++;
        }

        Totals toTotals() {
            return new Totals(played, win, draw, lose, goalsFor, goalsAgainst);
        }
    }

    /** 경기 · 승 · 무 · 패 · 득점 · 실점 */
    public record Totals(int played, int win, int draw, int lose, int goalsFor, int goalsAgainst) {
    }

    /**
     * 팀 한 줄. winStreak · unbeatenStreak: 시즌 최다 연승 · 최다 무패,
     * currentWinStreak · currentUnbeaten: 지금 이어지고 있는 연승 · 무패, biggestWin: 가장 큰 점수 차 승리 ("5-0", 없으면 null)
     */
    public record TeamStatRow(TeamResponse team, Totals total, Totals home, Totals away,
                              int cleanSheets, int failedToScore, int winStreak, int unbeatenStreak,
                              int currentWinStreak, int currentUnbeaten, String biggestWin) {
    }

    /** 리그 전체: 끝난 경기 수 · 총 골 · 홈 승 · 무승부 · 원정 승 */
    public record Summary(int matches, int goals, int homeWins, int draws, int awayWins) {
    }

    public record TeamStatsResponse(LeagueResponse league, Integer season, Summary summary, List<TeamStatRow> rows) {
    }
}
