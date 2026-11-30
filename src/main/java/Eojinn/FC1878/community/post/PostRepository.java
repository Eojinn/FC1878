package Eojinn.FC1878.community.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = "author")
    Page<Post> findByDeletedFalseAndBlindedFalse(Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByCategoryAndDeletedFalseAndBlindedFalse(PostCategory category, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByTitleContainingAndDeletedFalseAndBlindedFalse(String keyword, Pageable pageable);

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
     * 신고 수 +1 하고, 기준(threshold) 이상이면 가림.
     * MySQL 은 SET 을 왼쪽부터 차례로 적용해서(앞에서 바꾼 값을 뒤에서 봄) blinded 를 먼저, 바뀌기 전 신고 수 + 1 로 판단
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Post p set p.blinded = case when p.reportCount + 1 >= :threshold then true else p.blinded end,
                   p.reportCount = p.reportCount + 1
             where p.id = :id""")
    int addReport(@Param("id") Long id, @Param("threshold") int threshold);

    /** 좋아요 수 +1 / -1 (동시에 눌러도 숫자가 틀어지지 않게 DB 에서 바로 더함, 0 아래로는 안 내려감) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.likeCount = case when p.likeCount + :delta < 0 then 0 else p.likeCount + :delta end where p.id = :id")
    int addLikeCount(@Param("id") Long id, @Param("delta") int delta);
}
