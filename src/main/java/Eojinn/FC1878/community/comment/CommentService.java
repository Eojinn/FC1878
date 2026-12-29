package Eojinn.FC1878.community.comment;

import Eojinn.FC1878.badge.BadgeTag;
import Eojinn.FC1878.community.post.PostRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 댓글 목록 · 작성 · 삭제 처리 (글의 댓글 수도 함께 맞춤) */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final MemberService memberService;

    /** 댓글 응답 (글쓴이 id · 닉네임, 내용, 작성 시각) */
    public record CommentResponse(Long id, Long authorId, String authorNickname, BadgeTag authorBadge, String content,
                                  LocalDateTime createdAt) {
        /** 댓글 엔티티를 응답으로 바꿈 */
        static CommentResponse from(Comment c) {
            return new CommentResponse(c.getId(), c.getAuthor().getId(), c.getAuthor().getNickname(),
                    BadgeTag.of(c.getAuthor().getBadge()),
                    c.getContent(), c.getCreatedAt());
        }
    }

    /** 한 글의 댓글 목록 */
    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long postId) {
        return commentRepository.findByPostIdOrderByIdAsc(postId).stream().map(CommentResponse::from).toList();
    }

    /** 댓글 쓰기: 삭제 · 가려진 글이면 막고, 저장 후 글의 댓글 수 +1 */
    @Transactional
    public Long create(Long memberId, Long postId, String content) {
        var post = postRepository.findByIdAndDeletedFalse(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (post.isBlinded()) throw new BusinessException(ErrorCode.POST_BLINDED); // 가려진 글에는 댓글 금지
        Long id = commentRepository.save(Comment.create(post, memberService.getMember(memberId), content)).getId();
        postRepository.addCommentCount(postId, 1);
        return id;
    }

    /** 댓글 삭제: 쓴 사람이나 관리자만, 지운 뒤 글의 댓글 수 -1 */
    @Transactional
    public void delete(Long memberId, Long commentId) {
        Comment c = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
        // 글쓴이 또는 관리자 (욕설 · 광고 댓글 정리)
        if (!c.isWrittenBy(memberId) && !isAdmin(memberId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        Long postId = c.getPost().getId();
        commentRepository.delete(c);
        postRepository.addCommentCount(postId, -1);
    }

    /** 관리자인지 */
    private boolean isAdmin(Long memberId) {
        Member m = memberService.getMember(memberId);
        return m != null && m.isAdmin();
    }
}
