package Eojinn.FC1878.review;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** AI 경기 리뷰 (경기당 하나) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MatchReview extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fixture_id", unique = true)
    private Fixture fixture;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(length = 60)
    private String model;

    /** 리뷰를 쓸 때 팬 평점 참여자 수 */
    @Column(nullable = false)
    private int ratingCount;

    public static MatchReview of(Fixture fixture) {
        MatchReview r = new MatchReview();
        r.fixture = fixture;
        return r;
    }

    public void rewrite(String title, String body, String model, int ratingCount) {
        this.title = title;
        this.body = body;
        this.model = model;
        this.ratingCount = ratingCount;
    }
}
