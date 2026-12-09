package Eojinn.FC1878.football.service;

import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.football.repository.TeamRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** 역대 우승 화면: 영문 이름으로 팀 엠블럼 찾기 */
@ExtendWith(MockitoExtension.class)
class TeamLogosTest {

    @Mock LeagueRepository leagueRepository;
    @Mock FixtureRepository fixtureRepository;
    @Mock StandingRepository standingRepository;
    @Mock TeamRepository teamRepository;

    @Test
    @DisplayName("FC · 악센트 차이는 무시하고 찾고, DB 에 없거나 엠블럼이 없는 팀은 빠짐")
    void findsByNormalizedName() {
        when(teamRepository.findAll()).thenReturn(List.of(
                Team.of(86, "Real Madrid", "https://crests.football-data.org/86.png"),
                Team.of(5, "Bayern", "https://crests.football-data.org/5.png"),
                Team.of(1, "No Logo FC", null)));
        FootballQueryService service = new FootballQueryService(leagueRepository, fixtureRepository, standingRepository, teamRepository);

        Map<String, String> logos = service.logosByName(List.of("Real Madrid CF", "FC Bayern München", "Steaua Bucuresti", "No Logo"));

        assertThat(logos).containsOnlyKeys("Real Madrid CF");
        assertThat(logos.get("Real Madrid CF")).endsWith("/86.png");
    }

    @Test
    @DisplayName("이름이 같은 뜻이면 (Real Madrid CF ↔ Real Madrid) 찾음")
    void matchesAliases() {
        when(teamRepository.findAll()).thenReturn(List.of(Team.of(98, "AC Milan", "milan.png")));
        FootballQueryService service = new FootballQueryService(leagueRepository, fixtureRepository, standingRepository, teamRepository);

        assertThat(service.logosByName(List.of("Milan"))).containsEntry("Milan", "milan.png");
    }
}
