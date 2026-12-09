package Eojinn.FC1878.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 대회 추가 설정: 조 이름 정리, 국가대표 대회는 스쿼드 동기화에서 제외 */
class CompetitionSetupTest {

    @Test
    @DisplayName("조 이름: GROUP_A → A, 조가 없는 리그는 null")
    void groupName() {
        assertThat(FootballSyncService.groupOf("GROUP_A")).isEqualTo("A");
        assertThat(FootballSyncService.groupOf("Group L")).isEqualTo("L");
        assertThat(FootballSyncService.groupOf(null)).isNull();
        assertThat(FootballSyncService.groupOf(" ")).isNull();
    }

    @Test
    @DisplayName("월드컵 · 유로는 클럽 대회 목록에서 빠짐 (선수 소속팀이 국가대표로 바뀌지 않게)")
    void clubCompetitionsExcludeNationalTeams() {
        FootballApiProperties props = new FootballApiProperties(true, "http://x", null, 2026,
                List.of("PL", "CL", "ELC", "BSA", "WC", "EC"));
        assertThat(props.clubCompetitions()).containsExactly("PL", "CL", "ELC", "BSA");
    }
}
