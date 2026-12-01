package Eojinn.FC1878.community.post;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface PostReportRepository extends JpaRepository<PostReport, Long> {

    boolean existsByPostIdAndMemberId(Long postId, Long memberId);

    /** 관리자: 이 글의 신고 (최근 순, 신고한 회원 함께) */
    @EntityGraph(attributePaths = "member")
    List<PostReport> findByPostIdOrderByIdDesc(Long postId);

    /** 관리자: 글별 · 사유별 신고 수와 마지막 신고 시각 */
    @Query("""
            select r.post.id as postId, r.reason as reason, count(r) as count, max(r.createdAt) as lastAt
              from PostReport r where r.post.id in :ids group by r.post.id, r.reason""")
    List<ReasonCount> countReasons(@Param("ids") Collection<Long> ids);

    interface ReasonCount {
        Long getPostId();
        ReportReason getReason();
        long getCount();
        LocalDateTime getLastAt();
    }
}
