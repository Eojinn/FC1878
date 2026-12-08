package Eojinn.FC1878.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** AI 경기 리뷰 DB 조회 */
public interface MatchReviewRepository extends JpaRepository<MatchReview, Long> {

    /** 경기의 리뷰 */
    Optional<MatchReview> findByFixtureId(Long fixtureId);
}
