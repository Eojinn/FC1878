package Eojinn.FC1878.community.comment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 댓글 DB 조회 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** 한 글의 댓글을 오래된 순으로 (글쓴이 정보도 함께 가져와서 추가 조회가 안 생김) */
    @EntityGraph(attributePaths = "author")
    List<Comment> findByPostIdOrderByIdAsc(Long postId);
}
