package Eojinn.FC1878.ranking;

import Eojinn.FC1878.ranking.RankingService.Period;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** 주간 · 월간 랭킹 키와 기간 시작 (한국 시간, 월요일 시작) */
class RankingPeriodTest {

    @Test
    @DisplayName("주간은 그 주 월요일 0시부터, 월간은 1일 0시부터")
    void periodStart() {
        LocalDateTime sunday = LocalDateTime.of(2026, 12, 6, 23, 59);
        assertThat(RankingService.periodStart(Period.WEEK, sunday)).isEqualTo(LocalDateTime.of(2026, 11, 30, 0, 0));
        assertThat(RankingService.periodStart(Period.MONTH, sunday)).isEqualTo(LocalDateTime.of(2026, 12, 1, 0, 0));
        assertThat(RankingService.periodStart(Period.ALL, sunday)).isNull();

        LocalDateTime monday = LocalDateTime.of(2026, 11, 30, 0, 0);
        assertThat(RankingService.periodStart(Period.WEEK, monday)).isEqualTo(monday);
    }

    @Test
    @DisplayName("Redis 키: 누적 / 그 주 월요일 / 연-월")
    void keys() {
        LocalDateTime t = LocalDateTime.of(2026, 12, 3, 12, 0);
        assertThat(RankingService.key(Period.ALL, t)).isEqualTo("ranking:points");
        assertThat(RankingService.key(Period.WEEK, t)).isEqualTo("ranking:week:2026-11-30");
        assertThat(RankingService.key(Period.MONTH, t)).isEqualTo("ranking:month:2026-12");
    }

    @Test
    @DisplayName("주소의 period 값 읽기 (모르는 값은 전체)")
    void parse() {
        assertThat(Period.of("week")).isEqualTo(Period.WEEK);
        assertThat(Period.of("MONTH")).isEqualTo(Period.MONTH);
        assertThat(Period.of(null)).isEqualTo(Period.ALL);
        assertThat(Period.of("year")).isEqualTo(Period.ALL);
    }
}
