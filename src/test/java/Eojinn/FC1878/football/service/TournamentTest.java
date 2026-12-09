package Eojinn.FC1878.football.service;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.dto.FootballDtos.KnockoutRound;
import Eojinn.FC1878.football.dto.FootballDtos.TournamentResponse;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.football.repository.TeamRepository;
import Eojinn.FC1878.support.TestEntities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** 월드컵 · 유로 · 챔스 경기를 조별리그(리그 페이즈) / 토너먼트 라운드별로 나누기 */
@ExtendWith(MockitoExtension.class)
class TournamentTest {

    @Mock LeagueRepository leagueRepository;
    @Mock FixtureRepository fixtureRepository;
    @Mock StandingRepository standingRepository;
    @Mock TeamRepository teamRepository;

    private static final LocalDateTime T = LocalDateTime.of(2026, 6, 12, 4, 0);

    /** 이 라운드 이름의 테스트용 경기 */
    private Fixture match(long id, League wc, String round, int day) {
        Fixture f = TestEntities.fixture(id, wc, TestEntities.team(id * 10, "A" + id), TestEntities.team(id * 10 + 1, "B" + id),
                FixtureStatus.FINISHED, 1, 0, T.plusDays(day));
        f.updateState(round, T.plusDays(day), FixtureStatus.FINISHED, null, 1, 0, null, null);
        return f;
    }

    @Test
    @DisplayName("조별리그 · 리그 페이즈는 groupStage, 나머지는 라운드별로 32강 → 16강 → … → 3·4위전 → 결승 순서")
    void splitsAndOrdersRounds() {
        League wc = TestEntities.league(1, 2000, "World Cup");
        when(leagueRepository.existsById(1L)).thenReturn(true);
        // 저장 순서(킥오프 순)와 상관없이 라운드 순서로 정렬되는지 보려고 일부러 섞음
        when(fixtureRepository.findSeason(1L, 2026)).thenReturn(List.of(
                match(1, wc, "조별리그 1차전", 0), match(2, wc, "조별리그 3차전", 10),
                match(3, wc, "결승", 38), match(4, wc, "16강", 22), match(5, wc, "32강", 17),
                match(6, wc, "3·4위전", 37), match(7, wc, "16강", 23)));

        FootballQueryService service = new FootballQueryService(leagueRepository, fixtureRepository, standingRepository, teamRepository);
        TournamentResponse res = service.tournament(1L, 2026);

        assertThat(res.groupStage()).hasSize(2);
        assertThat(res.knockout()).extracting(KnockoutRound::round).containsExactly("32강", "16강", "3·4위전", "결승");
        assertThat(res.knockout().get(1).fixtures()).hasSize(2);
    }

    @Test
    @DisplayName("조별리그 판단: '조별리그 …', 챔스 'Regular Season - N', 빈 값은 조별리그")
    void groupStageNames() {
        assertThat(FootballQueryService.isGroupStage("조별리그 2차전")).isTrue();
        assertThat(FootballQueryService.isGroupStage("Regular Season - 8")).isTrue();
        assertThat(FootballQueryService.isGroupStage(null)).isTrue();
        assertThat(FootballQueryService.isGroupStage("8강")).isFalse();
        assertThat(FootballQueryService.isGroupStage("플레이오프")).isFalse();
    }
}
