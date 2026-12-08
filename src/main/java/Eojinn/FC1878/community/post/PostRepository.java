package Eojinn.FC1878.community.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** 게시글 DB 조회 (삭제 · 가려진 글을 빼는 조건이 이름에 들어 있음) */
public interface PostRepository extends JpaRepository<Post, Long> {

    /** 전체 글 목록 (삭제 · 가려진 글 제외, 글쓴이 함께) */
    @EntityGraph(attributePaths = "author")
    Page<Post> findByDeletedFalseAndBlindedFalse(Pageable pageable);

    /** 카테고리별 글 목록 */
    @EntityGraph(attributePaths = "author")
    Page<Post> findByCategoryAndDeletedFalseAndBlindedFalse(PostCategory category, Pageable pageable);

    /** 제목 검색 */
    @EntityGraph(attributePaths = "author")
    Page<Post> findByTitleContainingAndDeletedFalseAndBlindedFalse(String keyword, Pageable pageable);

    /** 삭제되지 않은 글 하나 */
    @EntityGraph(attributePaths = "author")
    Optional<Post> findByIdAndDeletedFalse(Long id);

    /** 댓글 수 +1 / -1 (0 아래로는 안 내려감) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.commentCount = case when p.commentCount + :delta < 0 then 0 else p.commentCount + :delta end where p.id = :id")
    int addCommentCount(@Param("id") Long id, @Param("delta") int delta);

    /**
     * 인기글: from 이후에 쓴 글을 인기 점수(좋아요 x3 + 댓글 x2 + 조회수 x0.1) 높은 순으로. from 이 null 이면 전체 기간.
     * category 가 null 이면 모든 카테고리.
     */
    @Query(value = """
            select p from Post p join fetch p.author
             where p.deleted = false and p.blinded = false
               and (:from is null or p.createdAt >= :from)
               and (:category is null or p.category = :category)
             order by (p.likeCount * 3 + p.commentCount * 2 + p.viewCount * 0.1) desc, p.id desc""",
            countQuery = """
            select count(p) from Post p
             where p.deleted = false and p.blinded = false
               and (:from is null or p.createdAt >= :from)
               and (:category is null or p.category = :category)""")
    Page<Post> findPopular(@Param("from") java.time.LocalDateTime from, @Param("category") PostCategory category,
                           Pageable pageable);

    /** 이 팀 · 선수를 태그한 글 (최신순) */
    @Query(value = """
            select p from Post p join fetch p.author
             where p.deleted = false and p.blinded = false
               and exists (select 1 from PostTag t where t.post = p and t.type = :type and t.refId = :refId)""",
            countQuery = """
            select count(p) from Post p
             where p.deleted = false and p.blinded = false
               and exists (select 1 from PostTag t where t.post = p and t.type = :type and t.refId = :refId)""")
    Page<Post> findByTag(@Param("type") TagType type, @Param("refId") Long refId, Pageable pageable);

    /**
     * 신고 수 +1 하고, 관리자 확인 뒤 들어온 신고가 기준(threshold) 이상이면 가림.
     * MySQL 은 SET 을 왼쪽부터 차례로 적용해서(앞에서 바꾼 값을 뒤에서 봄) blinded 를 먼저, 바뀌기 전 신고 수 + 1 로 판단
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Post p set p.blinded = case when p.reportCount + 1 - p.reportReviewedCount >= :threshold then true else p.blinded end,
                   p.reportCount = p.reportCount + 1
             where p.id = :id""")
    int addReport(@Param("id") Long id, @Param("threshold") int threshold);

    // ===== 관리자 =====

    /** 처리 대기: 관리자 확인 뒤 새 신고가 있는 글 (가려진 글 먼저, 신고 많은 순) */
    @EntityGraph(attributePaths = "author")
    @Query(value = """
            select p from Post p where p.deleted = false and p.reportCount > p.reportReviewedCount
             order by p.blinded desc, (p.reportCount - p.reportReviewedCount) desc, p.id desc""",
            countQuery = "select count(p) from Post p where p.deleted = false and p.reportCount > p.reportReviewedCount")
    Page<Post> findPendingReports(Pageable pageable);

    /** 지금 가려진 글 */
    @EntityGraph(attributePaths = "author")
    @Query(value = "select p from Post p where p.deleted = false and p.blinded = true order by p.id desc",
            countQuery = "select count(p) from Post p where p.deleted = false and p.blinded = true")
    Page<Post> findBlinded(Pageable pageable);

    /** 신고가 한 번이라도 들어온 글 (삭제한 글 포함) */
    @EntityGraph(attributePaths = "author")
    @Query(value = "select p from Post p where p.reportCount > 0 order by p.id desc",
            countQuery = "select count(p) from Post p where p.reportCount > 0")
    Page<Post> findReported(Pageable pageable);

    /** 관리자 확인을 기다리는 신고 글 수 */
    @Query("select count(p) from Post p where p.deleted = false and p.reportCount > p.reportReviewedCount")
    long countPendingReports();

    /** 삭제되지 않은 글 수 */
    long countByDeletedFalse();

    /** 가려진 글 수 */
    long countByDeletedFalseAndBlindedTrue();

    /** 이 시각 이후 쓴 글 수 (예: 오늘 글) */
    long countByDeletedFalseAndCreatedAtGreaterThanEqual(java.time.LocalDateTime from);

    /** 회원별 글 수 (삭제한 글 제외) */
    @Query("select p.author.id as memberId, count(p) as count from Post p where p.deleted = false and p.author.id in :ids group by p.author.id")
    java.util.List<AuthorCount> countByAuthors(@Param("ids") java.util.Collection<Long> ids);

    /** 회원별 글 수 조회 결과 한 줄 */
    interface AuthorCount {
        /** 회원 id */
        Long getMemberId();
        /** 그 회원의 글 수 */
        long getCount();
    }

    /** 조회수 +1 (DB 에서 바로 더해서 동시에 봐도 숫자가 맞고, 다른 숫자 · 수정 시각을 건드리지 않음) */
    @Modifying
    @Query("update Post p set p.viewCount = p.viewCount + 1 where p.id = :id")
    int addViewCount(@Param("id") Long id);

    /** 좋아요 수 +1 / -1 (동시에 눌러도 숫자가 틀어지지 않게 DB 에서 바로 더함, 0 아래로는 안 내려감) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.likeCount = case when p.likeCount + :delta < 0 then 0 else p.likeCount + :delta end where p.id = :id")
    int addLikeCount(@Param("id") Long id, @Param("delta") int delta);
}
