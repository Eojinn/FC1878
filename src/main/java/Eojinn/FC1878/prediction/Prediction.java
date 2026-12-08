package Eojinn.FC1878.prediction;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

/** 승부예측 한 건 (누가, 어느 경기에, 무엇을 골랐고, 스코어 예측, 결과와 얻은 포인트) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_prediction", columnNames = {"member_id", "fixture_id"}))
public class Prediction extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fixture_id")
    private Fixture fixture;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private Pick pick;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private PredictionResult result;

    /** 정확한 스코어 예측 (선택). 둘 다 null 이면 승무패만 예측 */
    private Integer homeScorePick;
    private Integer awayScorePick;

    /** 정산 결과: 받은 포인트 합계와 보너스 내역 */
    @Column(nullable = false)
    private int earnedPoint;

    @Column(nullable = false)
    private boolean exactHit;

    @Column(nullable = false)
    private boolean upsetHit;

    @Column(nullable = false)
    private int streakBonus;

    private LocalDateTime settledAt;

    /** 새 예측 만들기 (결과는 경기 끝날 때까지 PENDING) */
    public static Prediction of(Member member, Fixture fixture, Pick pick, Integer homeScore, Integer awayScore) {
        Prediction p = new Prediction();
        p.member = member;
        p.fixture = fixture;
        p.result = PredictionResult.PENDING;
        p.change(pick, homeScore, awayScore);
        return p;
    }

    /** 예측 바꾸기 (스코어를 안 보내면 스코어 예측은 지움) */
    public void change(Pick pick, Integer homeScore, Integer awayScore) {
        this.pick = pick;
        this.homeScorePick = homeScore;
        this.awayScorePick = awayScore;
    }

    /** 스코어까지 예측했는지 */
    public boolean hasScorePick() {
        return homeScorePick != null && awayScorePick != null;
    }

    /** 결과 정산. @return 승무패 적중 여부 (스코어까지 맞혔는지는 isExactHit) */
    public boolean settle(Pick actual, int homeScore, int awayScore, LocalDateTime now) {
        this.result = (this.pick == actual) ? PredictionResult.WIN : PredictionResult.LOSE;
        this.exactHit = this.result == PredictionResult.WIN && hasScorePick()
                && Objects.equals(homeScorePick, homeScore) && Objects.equals(awayScorePick, awayScore);
        this.settledAt = now;
        return this.result == PredictionResult.WIN;
    }

    /** 적중 보상 기록 */
    public void reward(int earnedPoint, boolean upsetHit, int streakBonus) {
        this.earnedPoint = earnedPoint;
        this.upsetHit = upsetHit;
        this.streakBonus = streakBonus;
    }
}
