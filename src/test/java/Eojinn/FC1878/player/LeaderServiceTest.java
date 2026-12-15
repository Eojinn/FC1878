package Eojinn.FC1878.player;

import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.player.LeaderService.LeaderRow;
import Eojinn.FC1878.player.LeaderService.LeadersResponse;
import Eojinn.FC1878.player.LeaderService.Type;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** 득점 · 도움 순위 계산 테스트 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LeaderServiceTest {

    @Mock LeagueRepository leagueRepository;
    @Mock PlayerStatRepository statRepository;

    LeaderService service;
    League league;
    Team spurs;

    @BeforeEach
    void setUp() {
        service = new LeaderService(leagueRepository, statRepository);
        league = league(1, 2021, "Premier League");
        spurs = team(2, "Tottenham");
        when(leagueRepository.findById(1L)).thenReturn(Optional.of(league));
        when(statRepository.findLatestSeason(1L)).thenReturn(2026);
    }

    /** 테스트용 선수 기록 한 줄 */
    private PlayerStat stat(long id, String name, String nationality, int played, int goals, Integer assists) {
        return stat(id, name, "Centre-Forward", nationality, played, goals, assists);
    }

    /** 포지션을 정한 테스트용 선수 기록 */
    private PlayerStat stat(long id, String name, String position, String nationality, int played, int goals, Integer assists) {
        Player p = player(id, name, position, nationality, spurs);
        PlayerStat s = PlayerStat.create(p, league, 2026);
        s.update(spurs, played, goals, assists, 0);
        return s;
    }

    @Test
    @DisplayName("득점 순위: 같은 골이면 같은 순위, 도움 많은 선수가 위, 0골은 제외")
    void goalsRanking() {
        when(statRepository.findByLeagueAndSeason(1L, 2026)).thenReturn(List.of(
                stat(1, "A", "England", 13, 10, 2),
                stat(2, "B", "England", 13, 8, 1),
                stat(3, "C", "England", 13, 8, 5),
                stat(4, "D", "England", 13, 5, 0),
                stat(5, "E", "England", 13, 0, 7)));

        LeadersResponse r = service.leaders(1L, Type.GOALS, null, 50);

        assertThat(r.season()).isEqualTo(2026);
        assertThat(r.rows()).extracting(LeaderRow::name).containsExactly("A", "C", "B", "D");
        assertThat(r.rows()).extracting(LeaderRow::rank).containsExactly(1, 2, 2, 4);
    }

    @Test
    @DisplayName("도움 순위는 도움 → 골 순서로, 도움 0 은 제외")
    void assistsRanking() {
        when(statRepository.findByLeagueAndSeason(1L, 2026)).thenReturn(List.of(
                stat(1, "A", "England", 13, 10, 2),
                stat(2, "B", "England", 13, 3, 6),
                stat(3, "C", "England", 13, 5, 6),
                stat(4, "D", "England", 13, 4, null)));

        LeadersResponse r = service.leaders(1L, Type.ASSISTS, null, 50);

        assertThat(r.rows()).extracting(LeaderRow::name).containsExactly("C", "B", "A");
        assertThat(r.rows()).extracting(LeaderRow::rank).containsExactly(1, 1, 3);
    }

    @Test
    @DisplayName("공격포인트 순위: 골 + 도움, 같으면 골 많은 선수가 위")
    void pointsRanking() {
        when(statRepository.findByLeagueAndSeason(1L, 2026)).thenReturn(List.of(
                stat(1, "A", "England", 13, 10, 2),
                stat(2, "B", "England", 13, 4, 8),
                stat(3, "C", "England", 13, 6, 6),
                stat(4, "D", "England", 13, 3, null)));

        LeadersResponse r = service.leaders(1L, Type.POINTS, null, 50);

        assertThat(r.rows()).extracting(LeaderRow::name).containsExactly("A", "C", "B", "D");
        assertThat(r.rows()).extracting(LeaderRow::rank).containsExactly(1, 1, 1, 4);
    }

    @Test
    @DisplayName("포지션 필터: 그 포지션 선수만 모아 순위를 다시 매기고, 모르는 값은 전체")
    void roleFilter() {
        when(statRepository.findByLeagueAndSeason(1L, 2026)).thenReturn(List.of(
                stat(1, "Striker", "Centre-Forward", "England", 13, 10, 1),
                stat(2, "Back1", "Centre-Back", "England", 13, 3, 0),
                stat(3, "Back2", "Left-Back", "Korea Republic", 13, 2, 4),
                stat(4, "Mid", "Central Midfield", "England", 13, 5, 2)));

        LeadersResponse df = service.leaders(1L, Type.GOALS, null, 50, "df");
        assertThat(df.role()).isEqualTo("DF");
        assertThat(df.rows()).extracting(LeaderRow::name).containsExactly("Back1", "Back2");
        assertThat(df.rows()).extracting(LeaderRow::rank).containsExactly(1, 2);
        assertThat(df.koreans()).extracting(LeaderRow::name).containsExactly("Back2");

        LeadersResponse all = service.leaders(1L, Type.GOALS, null, 50, "striker");
        assertThat(all.role()).isNull();
        assertThat(all.rows()).hasSize(4);
    }

    @Test
    @DisplayName("한국 선수는 표(size) 밖 순위여도 koreans 에 들어감")
    void koreansOutsideTable() {
        when(statRepository.findByLeagueAndSeason(1L, 2026)).thenReturn(List.of(
                stat(1, "A", "England", 13, 10, 0),
                stat(2, "B", "Brazil", 13, 9, 0),
                stat(3, "Son", "Korea Republic", 13, 4, 0)));

        LeadersResponse r = service.leaders(1L, Type.GOALS, null, 2);

        assertThat(r.rows()).hasSize(2);
        assertThat(r.rows()).noneMatch(LeaderRow::korean);
        assertThat(r.koreans()).singleElement().satisfies(k -> {
            assertThat(k.name()).isEqualTo("Son");
            assertThat(k.rank()).isEqualTo(3);
            assertThat(k.korean()).isTrue();
        });
    }

    @Test
    @DisplayName("기록이 없는 리그는 빈 목록")
    void noSeason() {
        when(statRepository.findLatestSeason(1L)).thenReturn(null);
        LeadersResponse r = service.leaders(1L, Type.GOALS, null, 50);
        assertThat(r.season()).isNull();
        assertThat(r.rows()).isEmpty();
    }

    @Test
    @DisplayName("없는 리그는 오류")
    void unknownLeague() {
        assertThatThrownBy(() -> service.leaders(99L, Type.GOALS, null, 50)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("한국 국적 판별 (북한 제외)")
    void korean() {
        assertThat(LeaderService.isKorean("Korea Republic")).isTrue();
        assertThat(LeaderService.isKorean("South Korea")).isTrue();
        assertThat(LeaderService.isKorean("Korea DPR")).isFalse();
        assertThat(LeaderService.isKorean("North Korea")).isFalse();
        assertThat(LeaderService.isKorean("Japan")).isFalse();
        assertThat(LeaderService.isKorean(null)).isFalse();
    }
}
