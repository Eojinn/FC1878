package Eojinn.FC1878.community.post;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 좋아요 DB 조회 */
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /** 이 회원이 이 글에 좋아요를 눌렀는지 */
    boolean existsByPostIdAndMemberId(Long postId, Long memberId);

    /** @return 지운 개수 (0 이면 원래 좋아요를 안 했던 것) */
    @Modifying
    @Query("delete from PostLike l where l.post.id = :postId and l.member.id = :memberId")
    int deleteByPostAndMember(@Param("postId") Long postId, @Param("memberId") Long memberId);
}
