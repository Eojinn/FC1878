package Eojinn.FC1878.lineup;

import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.lineup.LineupDtos.PlayerCard;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import Eojinn.FC1878.player.PlayerStatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static Eojinn.FC1878.support.TestEntities.player;
import static Eojinn.FC1878.support.TestEntities.team;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 팀빌더 선수 조회: 공유 링크 id 순서, 인기 선수 포지션 · 개수 제한, 팀 불러오기 정렬 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LineupServiceTest {

    @Mock PlayerRepository playerRepository;
    @Mock PlayerStatRepository statRepository;

    LineupService service;
    Team spurs;

    @BeforeEach
    void setUp() {
        service = new LineupService(playerRepository, statRepository);
        spurs = team(2, "Tottenham Hotspur FC");
    }

    @Test
    @DisplayName("공유 링크의 id 는 요청한 순서대로, 중복 · 없는 id 는 빠지고 30명까지")
    void cardsKeepOrder() {
        Player a = player(1, "A", "Goalkeeper", "England", spurs);
        Player b = player(2, "B", "Centre-Forward", "England", spurs);
        when(playerRepository.findAllById(anyIterable())).thenReturn(List.of(a, b));

        List<PlayerCard> cards = service.cards(List.of(2L, 9L, 1L, 2L));

        assertThat(cards).extracting(PlayerCard::id).containsExactly(2L, 1L);
        assertThat(cards.getFirst().teamName()).isEqualTo("Tottenham Hotspur FC");
        assertThat(service.cards(List.of())).isEmpty();
        assertThat(service.cards(null)).isEmpty();

        service.cards(java.util.stream.LongStream.rangeClosed(1, 50).boxed().toList());
        verify(playerRepository).findAllById(argThat((Iterable<Long> ids) -> {
            int n = 0;
            for (Long ignored : ids) n++;
            return n == LineupService.MAX_IDS;
        }));
    }

    @Test
    @DisplayName("인기 선수: 포지션은 GK · DF · MF · FW 만 (소문자 허용), 개수는 1~30")
    void popular() {
        when(playerRepository.findPopular(eq("FW"), any(Pageable.class)))
                .thenReturn(List.of(player(3, "Kane", "Centre-Forward", "England", null)));

        assertThat(service.popular("fw", 12)).extracting(PlayerCard::name).containsExactly("Kane");
        assertThat(service.popular("STRIKER", 12)).isEmpty();
        assertThat(service.popular(null, 12)).isEmpty();

        service.popular("FW", 500);
        verify(playerRepository).findPopular(eq("FW"), argThat((Pageable p) -> p.getPageSize() == LineupService.MAX_POPULAR));
    }

    @Test
    @DisplayName("팀 불러오기: 골키퍼 → 수비 → 미드 → 공격, 같은 포지션은 많이 뛴 선수 먼저")
    void teamOrder() {
        Player fw = player(10, "FW1", "Centre-Forward", "England", spurs);
        Player mfBench = player(11, "MF bench", "Central Midfield", "England", spurs);
        Player mfStar = player(12, "MF star", "Central Midfield", "England", spurs);
        Player gk = player(13, "GK", "Goalkeeper", "England", spurs);
        when(playerRepository.findByTeamId(2L)).thenReturn(List.of(fw, mfBench, mfStar, gk));
        when(statRepository.sumPlayed(anyCollection())).thenReturn(List.of(played(12L, 14L), played(11L, 2L)));

        assertThat(service.team(2L)).extracting(PlayerCard::name)
                .containsExactly("GK", "MF star", "MF bench", "FW1");
        when(playerRepository.findByTeamId(9L)).thenReturn(List.of());
        assertThat(service.team(9L)).isEmpty();
    }

    /** 선수별 출전 수 합계 한 줄을 테스트용으로 만들기 */
    private static PlayerStatRepository.PlayedCount played(Long id, Long n) {
        return new PlayerStatRepository.PlayedCount() {
            public Long getPlayerId() { return id; }
            public Long getPlayed() { return n; }
        };
    }
}
