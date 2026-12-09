package Eojinn.FC1878.football.lineups;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.FootballDataClient;
import Eojinn.FC1878.external.FootballDataDtos.Coach;
import Eojinn.FC1878.external.FootballDataDtos.LineupPlayer;
import Eojinn.FC1878.external.FootballDataDtos.LineupTeam;
import Eojinn.FC1878.external.FootballDataDtos.MatchDetail;
import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.lineups.MatchLineupService.LineupsResponse;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import Eojinn.FC1878.support.TestEntities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** 경기 라인업: 꺼져 있으면 "준비 중", 켜면 football-data.org 경기 상세를 화면용으로 바꿈 */
@ExtendWith(MockitoExtension.class)
class MatchLineupServiceTest {

    @Mock FixtureRepository fixtureRepository;
    @Mock PlayerRepository playerRepository;
    @Mock FootballDataClient client;

    private final FootballApiProperties props = new FootballApiProperties(true, "http://x", "abc123", 2026, List.of("PL"));

    private Fixture fixture() {
        League pl = TestEntities.league(1, 2021, "Premier League");
        return TestEntities.fixture(7, pl, TestEntities.team(1, "Arsenal"), TestEntities.team(2, "Chelsea"),
                FixtureStatus.FINISHED, 2, 1, LocalDateTime.of(2026, 12, 6, 21, 0));
    }

    private static LineupTeam team(String formation, List<LineupPlayer> lineup) {
        return new LineupTeam(1, "Team", "Team", formation, new Coach("Coach", "Spain"), lineup,
                List.of(new LineupPlayer(500, "Sub Player", "Centre-Forward", 19)));
    }

    @Test
    @DisplayName("설정이 꺼져 있으면 외부 요청 없이 '준비 중'")
    void preparingWhenDisabled() {
        when(fixtureRepository.findDetail(7L)).thenReturn(Optional.of(fixture()));
        MatchLineupService service = new MatchLineupService(fixtureRepository, playerRepository, client, props, false);

        LineupsResponse res = service.get(7L);

        assertThat(res.preparing()).isTrue();
        assertThat(res.available()).isFalse();
        verifyNoInteractions(client);
    }

    @Test
    @DisplayName("켜져 있으면 선발 · 교체 · 포메이션을 돌려주고, DB 에 있는 선수는 한글 이름과 선수 id 를 붙임. 두 번째 요청은 캐시")
    void buildsLineups() {
        when(fixtureRepository.findDetail(7L)).thenReturn(Optional.of(fixture()));
        List<LineupPlayer> xi = List.of(new LineupPlayer(100, "David Raya", "Goalkeeper", 22),
                new LineupPlayer(101, "William Saliba", "Centre-Back", 2),
                new LineupPlayer(102, "Declan Rice", "Central Midfield", 41),
                new LineupPlayer(103, "Bukayo Saka", "Right Winger", 7),
                new LineupPlayer(104, "Someone", null, 99));
        when(client.matchDetail(anyInt())).thenReturn(new MatchDetail(1, "FINISHED", team("4-3-3", xi), team("4-2-3-1", xi)));
        Player saka = TestEntities.player(103, "Bukayo Saka", "Offence", "England", null);
        saka.markKoreanName("부카요 사카", LocalDateTime.now());
        when(playerRepository.findByExternalIdIn(any())).thenReturn(List.of(saka));
        MatchLineupService service = new MatchLineupService(fixtureRepository, playerRepository, client, props, true);

        LineupsResponse res = service.get(7L);
        service.get(7L);

        assertThat(res.available()).isTrue();
        assertThat(res.home().formation()).isEqualTo("4-3-3");
        assertThat(res.home().coach()).isEqualTo("Coach");
        assertThat(res.home().starters()).extracting(MatchLineupService.LineupPlayer::line)
                .containsExactly("GK", "DF", "MF", "FW", null);
        assertThat(res.home().starters().get(3).name()).isEqualTo("부카요 사카");
        assertThat(res.home().starters().get(3).playerId()).isEqualTo(103L);
        assertThat(res.home().bench()).hasSize(1);
        verify(client, times(1)).matchDetail(anyInt());
    }

    @Test
    @DisplayName("무료 플랜처럼 라인업이 비어 있으면 '아직 발표 전' 안내")
    void emptyLineup() {
        when(fixtureRepository.findDetail(7L)).thenReturn(Optional.of(fixture()));
        when(client.matchDetail(anyInt())).thenReturn(new MatchDetail(1, "FINISHED",
                new LineupTeam(1, "A", "A", null, null, List.of(), List.of()),
                new LineupTeam(2, "B", "B", null, null, List.of(), List.of())));
        MatchLineupService service = new MatchLineupService(fixtureRepository, playerRepository, client, props, true);

        LineupsResponse res = service.get(7L);

        assertThat(res.available()).isFalse();
        assertThat(res.preparing()).isFalse();
        assertThat(res.message()).contains("라인업");
    }
}
