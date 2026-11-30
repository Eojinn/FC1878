package Eojinn.FC1878.review;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchReviewRepository extends JpaRepository<MatchReview, Long> {

    Optional<MatchReview> findByFixtureId(Long fixtureId);
}
