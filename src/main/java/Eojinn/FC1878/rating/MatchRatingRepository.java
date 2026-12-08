package Eojinn.FC1878.rating;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** 경기 평점 DB 조회 */
public interface MatchRatingRepository extends JpaRepository<MatchRating, Long> {

    /** 이 회원의 이 경기 평점 (선수 평점들 함께) */
    @EntityGraph(attributePaths = "ratings")
    Optional<MatchRating> findByMemberIdAndFixtureId(Long memberId, Long fixtureId);

    /** 이 경기에 평점을 남긴 사람 수 */
    long countByFixtureId(Long fixtureId);

    /** [재미도 평균, 매긴 사람 수] */
    @Query("select avg(r.fun), count(r.fun) from MatchRating r where r.fixture.id = :fixtureId and r.fun is not null")
    List<Object[]> funSummary(@Param("fixtureId") Long fixtureId);

    /** MOM 투표: [playerId, 이름, side, 표 수] (표 많은 순) */
    @Query("""
            select mp.id, r.momPlayerName, r.momSide, count(r) from MatchRating r left join r.momPlayer mp
             where r.fixture.id = :fixtureId and r.momPlayerName is not null
             group by mp.id, r.momPlayerName, r.momSide
             order by count(r) desc""")
    List<Object[]> momVotes(@Param("fixtureId") Long fixtureId);

    /** 선수별 평균: [playerId, 이름, 포지션, side, 평균, 매긴 사람 수] */
    @Query("""
            select p.id, pr.playerName, pr.playerRole, pr.side, avg(pr.score), count(pr) from PlayerRating pr left join pr.player p
             where pr.fixture.id = :fixtureId
             group by p.id, pr.playerName, pr.playerRole, pr.side""")
    List<Object[]> playerAverages(@Param("fixtureId") Long fixtureId);
}
