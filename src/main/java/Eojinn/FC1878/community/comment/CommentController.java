package Eojinn.FC1878.community.comment;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.community.comment.CommentService.CommentResponse;
import Eojinn.FC1878.member.email.EmailAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 게시글 댓글 API (목록은 누구나, 쓰기 · 삭제는 로그인 필요) */
@Tag(name = "커뮤니티 · 댓글")
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;
    private final EmailAuthService emailAuthService;

    /** 댓글 작성 요청 (빈 내용 금지, 최대 1000자) */
    public record CommentRequest(@NotBlank @Size(max = 1000) String content) {
    }

    /** 한 글의 댓글 목록 (오래된 순) */
    @GetMapping("/api/posts/{postId}/comments")
    public List<CommentResponse> list(@PathVariable Long postId) {
        return commentService.list(postId);
    }

    /** 댓글 쓰기. 새 댓글 id 를 돌려줌 */
    @PostMapping("/api/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(@AuthenticationPrincipal Long memberId, @PathVariable Long postId,
                                    @Valid @RequestBody CommentRequest req) {
        emailAuthService.requireVerified(memberId); // 이메일 인증을 해야 댓글 가능 (설정으로 끌 수 있음)
        return Map.of("id", commentService.create(memberId, postId, req.content()));
    }

    /** 댓글 삭제 (쓴 사람 또는 관리자) */
    @DeleteMapping("/api/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        commentService.delete(memberId, id);
    }
}
