package Eojinn.FC1878.community.post;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** 신고 DB 조회 */
public interface PostReportRepository extends JpaRepository<PostReport, Long> {

    /** 이 회원이 이 글을 이미 신고했는지 */
    boolean existsByPostIdAndMemberId(Long postId, Long memberId);

    /** 관리자: 이 글의 신고 (최근 순, 신고한 회원 함께) */
    @EntityGraph(attributePaths = "member")
    List<PostReport> findByPostIdOrderByIdDesc(Long postId);

    /** 관리자: 글별 · 사유별 신고 수와 마지막 신고 시각 */
    @Query("""
            select r.post.id as postId, r.reason as reason, count(r) as count, max(r.createdAt) as lastAt
              from PostReport r where r.post.id in :ids group by r.post.id, r.reason""")
    List<ReasonCount> countReasons(@Param("ids") Collection<Long> ids);

    /** 글별 · 사유별 신고 건수 조회 결과 한 줄 */
    interface ReasonCount {
        /** 글 id */
        Long getPostId();
        /** 신고 사유 */
        ReportReason getReason();
        /** 그 사유의 신고 건수 */
        long getCount();
        /** 그 사유로 마지막 신고가 들어온 시각 */
        LocalDateTime getLastAt();
    }
}
