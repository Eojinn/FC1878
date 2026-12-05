package Eojinn.FC1878.football.service;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.Standing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static Eojinn.FC1878.football.domain.FixtureStatus.*;
import static Eojinn.FC1878.football.service.FootballQueryService.isPending;
import static org.assertj.core.api.Assertions.assertThat;

/** 실시간 순위표: 어떤 경기 결과를 순위표 줄에 더할지, 경기가 끝난 시각 · 순위표 경기 수가 바뀐 시각 기록 */
class LiveTableTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 5, 23, 0);

    @Test
    @DisplayName("진행 중인 경기는 항상 더함")
    void liveAlwaysPending() {
        assertThat(isPending(LIVE, null, T)).isTrue();
        assertThat(isPending(LIVE, null, null)).isTrue();
    }

    @Test
    @DisplayName("끝난 경기는 그 뒤로 순위표 경기 수가 안 바뀌었을 때만 더함")
    void finishedPendingUntilStandingsUpdate() {
        LocalDateTime finished = T;
        assertThat(isPending(FINISHED, finished, T.minusHours(3))).isTrue();   // 순위표 갱신 전
        assertThat(isPending(FINISHED, finished, T.plusMinutes(5))).isFalse(); // 순위표에 들어감
        assertThat(isPending(FINISHED, null, T.minusHours(3))).isFalse();      // 예전 경기 (끝난 시각 모름)
    }

    @Test
    @DisplayName("예정 · 연기 · 취소 경기는 더하지 않음")
    void otherStatusesIgnored() {
        assertThat(isPending(SCHEDULED, null, T)).isFalse();
        assertThat(isPending(POSTPONED, null, T)).isFalse();
        assertThat(isPending(CANCELLED, null, T)).isFalse();
    }

    @Test
    @DisplayName("처음 FINISHED 가 될 때만 끝난 시각을 기록")
    void fixtureRecordsFinishedAtOnce() {
        Fixture f = Fixture.of(1, null, null, null, 2026);
        f.updateState("1", T, FixtureStatus.LIVE, 80, 1, 0, null, null);
        assertThat(f.getFinishedAt()).isNull();

        f.updateState("1", T, FixtureStatus.FINISHED, null, 1, 0, null, null);
        LocalDateTime first = f.getFinishedAt();
        assertThat(first).isNotNull();

        f.updateState("1", T, FixtureStatus.FINISHED, null, 2, 0, null, null); // 점수 정정
        assertThat(f.getFinishedAt()).isEqualTo(first);
    }

    @Test
    @DisplayName("순위표는 경기 수가 바뀔 때만 갱신 시각을 바꿈")
    void standingRecordsPlayedChange() {
        Standing s = Standing.of(null, null, 2026);
        s.update(3, 14, 9, 3, 2, 30, 12, 30, "WWDLW");
        LocalDateTime first = s.getPlayedChangedAt();
        assertThat(first).isNotNull();

        s.update(4, 14, 9, 3, 2, 30, 12, 30, "WWDLW"); // 순위만 바뀜
        assertThat(s.getPlayedChangedAt()).isEqualTo(first);

        s.update(3, 15, 10, 3, 2, 32, 12, 33, "WDLWW");
        assertThat(s.getPlayedChangedAt()).isAfterOrEqualTo(first);
        assertThat(s.getPlayed()).isEqualTo(15);
    }
}
