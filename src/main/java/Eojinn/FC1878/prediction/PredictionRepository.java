package Eojinn.FC1878.prediction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 승부예측 DB 조회 */
public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    /** 이 회원의 이 경기 예측 */
    Optional<Prediction> findByMemberIdAndFixtureId(Long memberId, Long fixtureId);

    /** 경기별 선택(홈 / 무 / 원정)마다 예측 수 */
    @Query("select p.pick, count(p) from Prediction p where p.fixture.id = :fixtureId group by p.pick")
    List<Object[]> countByPick(@Param("fixtureId") Long fixtureId);

    /** 이 경기의 결과별 예측들 (정산할 때 회원 정보도 함께) */
    @EntityGraph(attributePaths = "member")
    List<Prediction> findByFixtureIdAndResult(Long fixtureId, PredictionResult result);

    /** 내 예측 목록 (최근 경기부터). result 가 null 이면 전체 */
    @Query(value = """
            select p from Prediction p
              join fetch p.fixture f join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
             where p.member.id = :memberId and (:result is null or p.result = :result)
             order by f.kickoffAt desc, p.id desc""",
            countQuery = "select count(p) from Prediction p where p.member.id = :memberId and (:result is null or p.result = :result)")
    Page<Prediction> findMine(@Param("memberId") Long memberId, @Param("result") PredictionResult result, Pageable pageable);

    /** 내 예측 요약: [result, 개수, 받은 포인트 합, 스코어 적중 수, 소수 의견 적중 수] */
    @Query("""
            select p.result, count(p), coalesce(sum(p.earnedPoint), 0),
                   sum(case when p.exactHit = true then 1 else 0 end),
                   sum(case when p.upsetHit = true then 1 else 0 end)
              from Prediction p where p.member.id = :memberId group by p.result""")
    List<Object[]> summarize(@Param("memberId") Long memberId);

    /** 기간 랭킹 복구용: [memberId, 받은 포인트 합] (settledAt 이 from 이후) */
    @Query("""
            select p.member.id, sum(p.earnedPoint) from Prediction p
             where p.settledAt >= :from and p.earnedPoint > 0 group by p.member.id""")
    List<Object[]> sumEarnedSince(@Param("from") LocalDateTime from);
}
