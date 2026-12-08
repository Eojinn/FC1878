package Eojinn.FC1878.prediction;

import Eojinn.FC1878.member.Member;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static Eojinn.FC1878.support.TestEntities.member;
import static org.assertj.core.api.Assertions.assertThat;

/** 승부예측 엔티티 자체 규칙 테스트 (승무패 계산, 정산 결과) */
class PredictionDomainTest {

    @Test
    @DisplayName("스코어로 승무패 계산")
    void resultOf() {
        assertThat(Pick.resultOf(2, 1)).isEqualTo(Pick.HOME);
        assertThat(Pick.resultOf(0, 0)).isEqualTo(Pick.DRAW);
        assertThat(Pick.resultOf(1, 3)).isEqualTo(Pick.AWAY);
    }

    @Test
    @DisplayName("스코어 적중은 승무패를 맞히고 두 숫자까지 같을 때만")
    void exactHit() {
        LocalDateTime now = LocalDateTime.now();
        Prediction exact = Prediction.of(member(1, "a"), null, Pick.HOME, 2, 1);
        assertThat(exact.settle(Pick.HOME, 2, 1, now)).isTrue();
        assertThat(exact.isExactHit()).isTrue();

        Prediction near = Prediction.of(member(2, "b"), null, Pick.HOME, 3, 1);
        assertThat(near.settle(Pick.HOME, 2, 1, now)).isTrue();
        assertThat(near.isExactHit()).isFalse();

        Prediction noScore = Prediction.of(member(3, "c"), null, Pick.HOME, null, null);
        noScore.settle(Pick.HOME, 2, 1, now);
        assertThat(noScore.isExactHit()).isFalse();

        Prediction wrong = Prediction.of(member(4, "d"), null, Pick.DRAW, 1, 1);
        assertThat(wrong.settle(Pick.HOME, 2, 1, now)).isFalse();
        assertThat(wrong.getResult()).isEqualTo(PredictionResult.LOSE);
        assertThat(wrong.getSettledAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("연속 적중: 맞히면 +1, 틀리면 0, 최고 기록은 유지")
    void streak() {
        Member m = member(1, "s");
        assertThat(m.recordHit()).isEqualTo(1);
        assertThat(m.recordHit()).isEqualTo(2);
        m.recordMiss();
        assertThat(m.getCurrentStreak()).isZero();
        assertThat(m.recordHit()).isEqualTo(1);
        assertThat(m.getBestStreak()).isEqualTo(2);
    }
}
