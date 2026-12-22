package Eojinn.FC1878.player;

import Eojinn.FC1878.external.FootballApiProperties;
import Eojinn.FC1878.external.apifootball.ApiFootballProperties;
import Eojinn.FC1878.external.apifootball.ApiFootballSyncRepository;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.football.service.FootballQueryService;
import Eojinn.FC1878.player.DetailLeaderService.DetailLeadersResponse;
import Eojinn.FC1878.player.DetailLeaderService.DetailRow;
import Eojinn.FC1878.player.DetailLeaderService.Type;
import Eojinn.FC1878.player.PlayerDetailStat.DetailTotals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** 선수 세부 기록 순위 (평점 · 태클 · 선방 …) 테스트 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DetailLeaderServiceTest {

    @Mock LeagueRepository leagueRepository;
    @Mock PlayerDetailStatRepository statRepository;
    @Mock ApiFootballSyncRepository syncRepository;
    @Mock FootballQueryService queryService;

    DetailLeaderService service;
    League league;

    @BeforeEach
    void setUp() {
        league = league(1, 2021, "Premier League");
        ApiFootballProperties props = new ApiFootballProperties(true, null, "abc123", null, null, null, Map.of(2021, 39), 2024, null, null);
        FootballApiProperties footballProps = new FootballApiProperties(true, "http://x", null, 2026, List.of("PL"));
        service = new DetailLeaderService(leagueRepository, statRepository, syncRepository, props, queryService, footballProps);
        when(queryService.defaultSeason(1L, 2026)).thenReturn(2026);
        when(leagueRepository.findById(1L)).thenReturn(Optional.of(league));
        when(statRepository.latestSeason(1L)).thenReturn(2024);
        when(syncRepository.findByLeagueIdAndSeason(1L, 2024)).thenReturn(Optional.empty());
    }

    /** 테스트용 세부 기록 (포지션 · 국적 · 출전 시간 · 평점 · 태클 · 선방) */
    private PlayerDetailStat stat(int apiId, String name, String position, String nationality, int minutes,
                                  Double rating, Integer tackles, Integer saves) {
        PlayerDetailStat s = PlayerDetailStat.create(league, 2024, apiId);
        s.update(new DetailTotals(name, nationality, "p.png", position, "Spurs", "logo.png",
                minutes / 90, minutes / 90, minutes, rating, null, null, null, null, null, null, tackles, null, null,
                null, null, null, null, null, null, null, null, saves, null, null), null);
        return s;
    }

    private static List<String> names(List<DetailRow> rows) {
        return rows.stream().map(DetailRow::name).toList();
    }

    @Test
    @DisplayName("태클 순위: 많은 순, 같으면 같은 순위 · 출전 시간 적은 선수가 위, 90분당 값, 0 은 빼기")
    void tackles() {
        when(statRepository.findByLeagueAndSeason(1L, 2024)).thenReturn(List.of(
                stat(1, "A", "Defender", "England", 900, 7.0, 30, null),
                stat(2, "B", "Midfielder", "England", 450, 7.1, 30, null),
                stat(3, "C", "Defender", "England", 900, 6.9, 12, null),
                stat(4, "D", "Attacker", "England", 900, 7.2, 0, null)));

        DetailLeadersResponse r = service.leaders(1L, Type.TACKLES, null, 50);

        assertThat(names(r.rows())).containsExactly("B", "A", "C");
        assertThat(r.rows()).extracting(DetailRow::rank).containsExactly(1, 1, 3);
        assertThat(r.rows().get(0).per90()).isEqualTo(6.0);
        assertThat(r.label()).isEqualTo("태클");
        assertThat(r.season()).isEqualTo(2024);
        assertThat(r.currentSeason()).isEqualTo(2026);
        assertThat(r.status().enabled()).isTrue();
    }

    @Test
    @DisplayName("포지션 필터와 한국 선수 모음 (표 밖이어도)")
    void roleAndKoreans() {
        when(statRepository.findByLeagueAndSeason(1L, 2024)).thenReturn(List.of(
                stat(1, "A", "Defender", "England", 900, 7.0, 30, null),
                stat(2, "Kim", "Defender", "Korea Republic", 900, 7.0, 20, null),
                stat(3, "M", "Midfielder", "England", 900, 7.0, 40, null)));

        DetailLeadersResponse r = service.leaders(1L, Type.TACKLES, "df", 1);

        assertThat(r.role()).isEqualTo("DF");
        assertThat(names(r.rows())).containsExactly("A");
        assertThat(names(r.koreans())).containsExactly("Kim");
        assertThat(r.koreans().get(0).rank()).isEqualTo(2);
    }

    @Test
    @DisplayName("평점 순위: 최다 출전 시간의 40% 미만은 빼고, 90분당 값은 없음")
    void ratingNeedsMinutes() {
        when(statRepository.findByLeagueAndSeason(1L, 2024)).thenReturn(List.of(
                stat(1, "Regular", "Midfielder", "England", 1000, 7.3, 1, null),
                stat(2, "Sub", "Attacker", "England", 200, 9.0, 1, null),
                stat(3, "Half", "Defender", "England", 400, 7.5, 1, null)));

        DetailLeadersResponse r = service.leaders(1L, Type.RATING, null, 50);

        assertThat(names(r.rows())).containsExactly("Half", "Regular");
        assertThat(r.rows().get(0).per90()).isNull();
    }

    @Test
    @DisplayName("선방은 골키퍼 기록만 (값이 없는 선수 제외)")
    void saves() {
        when(statRepository.findByLeagueAndSeason(1L, 2024)).thenReturn(List.of(
                stat(1, "Keeper", "Goalkeeper", "England", 900, 7.0, null, 45),
                stat(2, "Back", "Defender", "England", 900, 7.0, 10, null)));

        DetailLeadersResponse r = service.leaders(1L, Type.SAVES, null, 50);

        assertThat(names(r.rows())).containsExactly("Keeper");
        assertThat(r.rows().get(0).role()).isEqualTo("GK");
    }

    @Test
    @DisplayName("아직 받은 기록이 없으면 빈 목록과 상태만")
    void empty() {
        when(statRepository.latestSeason(1L)).thenReturn(null);

        DetailLeadersResponse r = service.leaders(1L, Type.TACKLES, null, 50);

        assertThat(r.rows()).isEmpty();
        assertThat(r.season()).isNull();
        assertThat(r.status().keyConfigured()).isTrue();
        assertThat(r.status().syncedAt()).isNull();
    }

    @Test
    @DisplayName("주소의 type 값: 대소문자 · 밑줄과 상관없이, 모르면 null")
    void parseType() {
        assertThat(Type.parse("duelsWon")).isEqualTo(Type.DUELS_WON);
        assertThat(Type.parse("KEY_PASSES")).isEqualTo(Type.KEY_PASSES);
        assertThat(Type.parse("nope")).isNull();
    }
}
