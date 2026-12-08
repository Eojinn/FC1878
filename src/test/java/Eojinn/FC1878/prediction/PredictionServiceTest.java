package Eojinn.FC1878.prediction;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.prediction.PredictionDtos.PredictRequest;
import Eojinn.FC1878.ranking.RankingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * 승부예측 정산 · 보너스 · 예측 검증 (포인트가 걸린 핵심 로직)
 * 규칙: 적중 10P, 스코어 적중 +20P, 소수 의견(참여 5명 이상 · 25% 미만) +5P, 연속 적중 3연속 +5 · 5연속 +10 · 10연속부터 5연속마다 +30
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PredictionServiceTest {

    @Mock PredictionRepository predictionRepository;
    @Mock FixtureRepository fixtureRepository;
    @Mock MemberService memberService;
    @Mock RankingService rankingService;

    PredictionService service;
    League league;
    Team home;
    Team away;

    @BeforeEach
    void setUp() {
        service = new PredictionService(predictionRepository, fixtureRepository, memberService, rankingService);
        ReflectionTestUtils.setField(service, "winPoint", 10);
        ReflectionTestUtils.setField(service, "exactBonus", 20);
        ReflectionTestUtils.setField(service, "upsetBonus", 5);
        ReflectionTestUtils.setField(service, "upsetPercent", 25);
        ReflectionTestUtils.setField(service, "upsetMinTotal", 5);
        league = league(1, 2021, "Premier League");
        home = team(1, "Arsenal");
        away = team(2, "Tottenham");
    }

    /** 이 점수로 끝난 테스트용 경기 */
    private Fixture finished(int hs, int as) {
        Fixture f = fixture(10, league, home, away, FixtureStatus.FINISHED, hs, as, TimeUtil.nowKst().minusHours(3));
        when(fixtureRepository.findById(10L)).thenReturn(Optional.of(f));
        return f;
    }

    /** 이 경기의 선택별 예측 수를 정해 둠 */
    private void counts(long homeN, long drawN, long awayN) {
        when(predictionRepository.countByPick(10L)).thenReturn(List.of(
                new Object[]{Pick.HOME, homeN}, new Object[]{Pick.DRAW, drawN}, new Object[]{Pick.AWAY, awayN}));
    }

    /** 이 경기의 정산 전 예측들을 정해 둠 */
    private void pending(Prediction... ps) {
        when(predictionRepository.findByFixtureIdAndResult(10L, PredictionResult.PENDING)).thenReturn(List.of(ps));
    }

    /** 경기 결과 정산 (포인트 · 연속 적중 · 보너스) */
    @Nested
    @DisplayName("정산")
    class Settle {

        @Test
        @DisplayName("승무패 적중 10P, 스코어까지 맞히면 30P, 틀리면 0P와 연속 적중 초기화")
        void winExactLose() {
            Fixture f = finished(2, 1);
            counts(2, 0, 1); // 참여 3명: 소수 의견 보너스 없음
            Member exact = member(1, "exact");
            Member resultOnly = member(2, "result");
            Member wrong = member(3, "wrong");
            wrong.recordHit();
            wrong.recordHit();
            Prediction p1 = Prediction.of(exact, f, Pick.HOME, 2, 1);
            Prediction p2 = Prediction.of(resultOnly, f, Pick.HOME, null, null);
            Prediction p3 = Prediction.of(wrong, f, Pick.AWAY, 0, 1);
            pending(p1, p2, p3);

            service.settle(10L);

            assertThat(p1.getResult()).isEqualTo(PredictionResult.WIN);
            assertThat(p1.isExactHit()).isTrue();
            assertThat(p1.getEarnedPoint()).isEqualTo(30);
            assertThat(exact.getPoint()).isEqualTo(30);

            assertThat(p2.getResult()).isEqualTo(PredictionResult.WIN);
            assertThat(p2.isExactHit()).isFalse();
            assertThat(p2.getEarnedPoint()).isEqualTo(10);

            assertThat(p3.getResult()).isEqualTo(PredictionResult.LOSE);
            assertThat(p3.getEarnedPoint()).isZero();
            assertThat(wrong.getPoint()).isZero();
            assertThat(wrong.getCurrentStreak()).isZero();
            assertThat(wrong.getBestStreak()).isEqualTo(2);

            assertThat(p1.getSettledAt()).isNotNull();
            assertThat(f.isSettled()).isTrue();
            verify(rankingService).addScore(1L, 30);
            verify(rankingService).addScore(2L, 10);
            verify(rankingService, never()).addScore(eq(3L), anyInt());
        }

        @Test
        @DisplayName("참여 5명 이상이고 고른 사람이 25% 미만인 결과를 맞히면 소수 의견 +5P")
        void upsetBonus() {
            Fixture f = finished(1, 0);
            counts(1, 1, 8); // 홈 10%
            Member m = member(1, "upset");
            Prediction p = Prediction.of(m, f, Pick.HOME, null, null);
            pending(p);

            service.settle(10L);

            assertThat(p.isUpsetHit()).isTrue();
            assertThat(p.getEarnedPoint()).isEqualTo(15);
        }

        @Test
        @DisplayName("참여가 5명 미만이면 소수 의견 보너스 없음")
        void noUpsetWhenFewPredictions() {
            Fixture f = finished(1, 0);
            counts(1, 0, 3); // 홈 25% 미만이지만 4명뿐
            Prediction p = Prediction.of(member(1, "a"), f, Pick.HOME, null, null);
            pending(p);

            service.settle(10L);

            assertThat(p.isUpsetHit()).isFalse();
            assertThat(p.getEarnedPoint()).isEqualTo(10);
        }

        @Test
        @DisplayName("3연속 적중이 되면 +5P, 연속 기록이 쌓임")
        void streakBonus() {
            Fixture f = finished(0, 0);
            counts(3, 3, 3);
            Member m = member(1, "streak");
            m.recordHit();
            m.recordHit();
            Prediction p = Prediction.of(m, f, Pick.DRAW, null, null);
            pending(p);

            service.settle(10L);

            assertThat(m.getCurrentStreak()).isEqualTo(3);
            assertThat(m.getBestStreak()).isEqualTo(3);
            assertThat(p.getStreakBonus()).isEqualTo(5);
            assertThat(p.getEarnedPoint()).isEqualTo(15);
        }

        @Test
        @DisplayName("보너스는 함께 더해짐: 스코어 + 소수 의견 + 5연속")
        void allBonuses() {
            Fixture f = finished(3, 2);
            counts(1, 2, 7);
            Member m = member(1, "all");
            for (int i = 0; i < 4; i++) m.recordHit();
            Prediction p = Prediction.of(m, f, Pick.HOME, 3, 2);
            pending(p);

            service.settle(10L);

            assertThat(p.getEarnedPoint()).isEqualTo(10 + 20 + 5 + 10);
            assertThat(m.getPoint()).isEqualTo(45);
        }

        @Test
        @DisplayName("끝나지 않았거나 이미 정산한 경기는 건드리지 않음")
        void skip() {
            Fixture live = fixture(10, league, home, away, FixtureStatus.LIVE, 1, 0, TimeUtil.nowKst());
            when(fixtureRepository.findById(10L)).thenReturn(Optional.of(live));
            service.settle(10L);

            Fixture done = finished(1, 0);
            done.markSettled();
            service.settle(10L);

            verify(predictionRepository, never()).findByFixtureIdAndResult(anyLong(), any());
            verifyNoInteractions(rankingService);
        }
    }

    @ParameterizedTest(name = "{0}연속 → +{1}P")
    @CsvSource({"1,0", "2,0", "3,5", "4,0", "5,10", "6,0", "9,0", "10,30", "12,0", "15,30", "20,30"})
    @DisplayName("연속 적중 보너스 표")
    void streakTable(int streak, int bonus) {
        assertThat(PredictionService.streakBonus(streak)).isEqualTo(bonus);
    }

    /** 승부예측 하기 (마감 · 스코어 확인) */
    @Nested
    @DisplayName("예측하기")
    class Predict {

        Fixture upcoming;

        @BeforeEach
        void setUp() {
            upcoming = fixture(10, league, home, away, FixtureStatus.SCHEDULED, null, null, TimeUtil.nowKst().plusDays(1));
            when(fixtureRepository.findById(10L)).thenReturn(Optional.of(upcoming));
        }

        @Test
        @DisplayName("스코어를 같이 보내면 스코어 예측도 저장")
        void saveWithScore() {
            when(predictionRepository.findByMemberIdAndFixtureId(1L, 10L)).thenReturn(Optional.empty());
            when(memberService.getMember(1L)).thenReturn(member(1, "me"));

            service.predict(1L, 10L, new PredictRequest(Pick.HOME, 2, 1));

            ArgumentCaptor<Prediction> saved = ArgumentCaptor.forClass(Prediction.class);
            verify(predictionRepository).save(saved.capture());
            assertThat(saved.getValue().getPick()).isEqualTo(Pick.HOME);
            assertThat(saved.getValue().getHomeScorePick()).isEqualTo(2);
            assertThat(saved.getValue().getAwayScorePick()).isEqualTo(1);
        }

        @Test
        @DisplayName("다시 예측하면 바꾸고, 스코어를 안 보내면 스코어 예측은 지움")
        void change() {
            Prediction existing = Prediction.of(member(1, "me"), upcoming, Pick.HOME, 2, 0);
            when(predictionRepository.findByMemberIdAndFixtureId(1L, 10L)).thenReturn(Optional.of(existing));

            service.predict(1L, 10L, new PredictRequest(Pick.DRAW, null, null));

            assertThat(existing.getPick()).isEqualTo(Pick.DRAW);
            assertThat(existing.hasScorePick()).isFalse();
            verify(predictionRepository, never()).save(any());
        }

        @Test
        @DisplayName("스코어와 승무패가 안 맞으면 거절 (1:2 인데 홈 승)")
        void mismatch() {
            assertThatThrownBy(() -> service.predict(1L, 10L, new PredictRequest(Pick.HOME, 1, 2)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.SCORE_PICK_MISMATCH);
        }

        @Test
        @DisplayName("스코어를 한쪽만 보내면 거절")
        void halfScore() {
            assertThatThrownBy(() -> service.predict(1L, 10L, new PredictRequest(Pick.HOME, 1, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
        }

        @Test
        @DisplayName("킥오프가 지나면 거절")
        void closed() {
            upcoming.updateState("Regular Season - 13", TimeUtil.nowKst().minusMinutes(1), FixtureStatus.SCHEDULED,
                    null, null, null, null, null);
            assertThatThrownBy(() -> service.predict(1L, 10L, new PredictRequest(Pick.HOME, null, null)))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.PREDICTION_CLOSED);
        }
    }
}
