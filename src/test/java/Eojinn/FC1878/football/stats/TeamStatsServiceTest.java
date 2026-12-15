package Eojinn.FC1878.football.stats;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.stats.TeamStatsService.TeamStatRow;
import Eojinn.FC1878.football.stats.TeamStatsService.TeamStatsResponse;
import Eojinn.FC1878.global.error.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** 통계 화면 팀 기록 계산 테스트 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TeamStatsServiceTest {

    @Mock LeagueRepository leagueRepository;
    @Mock FixtureRepository fixtureRepository;

    TeamStatsService service;
    League league;
    Team spurs, arsenal, chelsea;
    private static final LocalDateTime T = LocalDateTime.of(2026, 8, 15, 20, 0);

    @BeforeEach
    void setUp() {
        service = new TeamStatsService(leagueRepository, fixtureRepository);
        league = league(1, 2021, "Premier League");
        spurs = team(1, "Tottenham");
        arsenal = team(2, "Arsenal");
        chelsea = team(3, "Chelsea");
        when(leagueRepository.findById(1L)).thenReturn(Optional.of(league));
    }

    private Fixture match(long id, Team home, Team away, FixtureStatus status, Integer h, Integer a, int day) {
        return fixture(id, league, home, away, status, h, a, T.plusDays(day));
    }

    private static TeamStatRow row(TeamStatsResponse r, String name) {
        return r.rows().stream().filter(x -> x.team().name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("끝난 경기만으로 득점 · 실점 · 홈/원정 · 무실점 · 무득점 · 연승 · 최다 점수 차 승리를 계산")
    void aggregates() {
        when(fixtureRepository.findSeason(1L, 2026)).thenReturn(List.of(
                match(1, spurs, arsenal, FixtureStatus.FINISHED, 3, 0, 0),
                match(2, chelsea, spurs, FixtureStatus.FINISHED, 1, 2, 7),
                match(3, spurs, chelsea, FixtureStatus.FINISHED, 1, 1, 14),
                match(4, arsenal, spurs, FixtureStatus.FINISHED, 2, 0, 21),
                match(5, spurs, chelsea, FixtureStatus.LIVE, 5, 0, 28),        // 진행 중: 빼야 함
                match(6, arsenal, chelsea, FixtureStatus.SCHEDULED, null, null, 35)));

        TeamStatsResponse r = service.teamStats(1L, 2026);

        assertThat(r.season()).isEqualTo(2026);
        assertThat(r.summary().matches()).isEqualTo(4);
        assertThat(r.summary().goals()).isEqualTo(10);
        assertThat(r.summary().homeWins()).isEqualTo(2);
        assertThat(r.summary().draws()).isEqualTo(1);
        assertThat(r.summary().awayWins()).isEqualTo(1);

        TeamStatRow s = row(r, "Tottenham");
        assertThat(s.total().played()).isEqualTo(4);
        assertThat(s.total().goalsFor()).isEqualTo(6);
        assertThat(s.total().goalsAgainst()).isEqualTo(4);
        assertThat(s.home().played()).isEqualTo(2);
        assertThat(s.home().win()).isEqualTo(1);
        assertThat(s.away().goalsFor()).isEqualTo(2);
        assertThat(s.cleanSheets()).isEqualTo(1);
        assertThat(s.failedToScore()).isEqualTo(1);
        assertThat(s.winStreak()).isEqualTo(2);
        assertThat(s.unbeatenStreak()).isEqualTo(3);
        assertThat(s.currentWinStreak()).isZero();
        assertThat(s.currentUnbeaten()).isZero();
        assertThat(s.biggestWin()).isEqualTo("3-0");

        // 기본 순서: 득점 많은 순 → 실점 적은 순 → 이름 (아스널 · 첼시는 2득점 3실점으로 같아서 이름 순)
        assertThat(r.rows()).extracting(x -> x.team().name()).containsExactly("Tottenham", "Arsenal", "Chelsea");
        assertThat(row(r, "Chelsea").biggestWin()).isNull();
    }

    @Test
    @DisplayName("끝난 경기가 없으면 빈 목록")
    void empty() {
        when(fixtureRepository.findSeason(1L, 2026)).thenReturn(List.of());
        TeamStatsResponse r = service.teamStats(1L, 2026);
        assertThat(r.rows()).isEmpty();
        assertThat(r.summary().matches()).isZero();
    }

    @Test
    @DisplayName("없는 리그는 오류")
    void unknownLeague() {
        assertThatThrownBy(() -> service.teamStats(99L, 2026)).isInstanceOf(BusinessException.class);
    }
}
