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
    Page<Post> findByDeletedFalse(Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByCategoryAndDeletedFalse(PostCategory category, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Page<Post> findByTitleContainingAndDeletedFalse(String keyword, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Optional<Post> findByIdAndDeletedFalse(Long id);

    /** 좋아요 수 +1 / -1 (동시에 눌러도 숫자가 틀어지지 않게 DB 에서 바로 더함, 0 아래로는 안 내려감) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Post p set p.likeCount = case when p.likeCount + :delta < 0 then 0 else p.likeCount + :delta end where p.id = :id")
    int addLikeCount(@Param("id") Long id, @Param("delta") int delta);
}
