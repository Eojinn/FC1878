package Eojinn.FC1878.community.comment;

import Eojinn.FC1878.community.post.Post;
import Eojinn.FC1878.community.post.PostCategory;
import Eojinn.FC1878.community.post.PostRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** 댓글을 쓰거나 지우면 글의 댓글 수(인기 점수에 쓰임)가 따라 바뀜 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommentCountTest {

    @Mock CommentRepository commentRepository;
    @Mock PostRepository postRepository;
    @Mock MemberService memberService;
    @InjectMocks CommentService service;

    @Test
    @DisplayName("댓글 쓰기 → 댓글 수 +1, 지우기 → -1")
    void count() {
        Member writer = member(2, "writer");
        Post post = withId(Post.create(member(1, "author"), PostCategory.FREE, "제목", "내용"), 100);
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));
        when(memberService.getMember(2L)).thenReturn(writer);
        when(commentRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 7));

        service.create(2L, 100L, "좋은 글!");
        verify(postRepository).addCommentCount(100L, 1);

        Comment saved = withId(Comment.create(post, writer, "좋은 글!"), 7);
        when(commentRepository.findById(7L)).thenReturn(Optional.of(saved));
        service.delete(2L, 7L);
        verify(commentRepository).delete(saved);
        verify(postRepository).addCommentCount(100L, -1);
    }

    @Test
    @DisplayName("신고로 가려진 글에는 댓글을 쓸 수 없음")
    void blindedPost() {
        Post post = withId(Post.create(member(1, "author"), PostCategory.FREE, "제목", "내용"), 100);
        org.springframework.test.util.ReflectionTestUtils.setField(post, "blinded", true);
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));

        assertThatThrownBy(() -> service.create(2L, 100L, "댓글")).isInstanceOf(BusinessException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    @DisplayName("남의 댓글은 못 지우고 댓글 수도 그대로")
    void forbidden() {
        Post post = withId(Post.create(member(1, "author"), PostCategory.FREE, "제목", "내용"), 100);
        Comment c = withId(Comment.create(post, member(2, "writer"), "댓글"), 7);
        when(commentRepository.findById(7L)).thenReturn(Optional.of(c));
        when(memberService.getMember(3L)).thenReturn(member(3, "other"));

        assertThatThrownBy(() -> service.delete(3L, 7L)).isInstanceOf(BusinessException.class);
        verify(postRepository, never()).addCommentCount(anyLong(), anyInt());
    }

    @Test
    @DisplayName("관리자는 남의 댓글도 지울 수 있음 (댓글 수 -1)")
    void adminDelete() {
        Post post = withId(Post.create(member(1, "author"), PostCategory.FREE, "제목", "내용"), 100);
        Comment c = withId(Comment.create(post, member(2, "writer"), "광고 댓글"), 7);
        Member admin = member(9, "admin");
        admin.changeRole(Eojinn.FC1878.member.Role.ADMIN);
        when(commentRepository.findById(7L)).thenReturn(Optional.of(c));
        when(memberService.getMember(9L)).thenReturn(admin);

        service.delete(9L, 7L);

        verify(commentRepository).delete(c);
        verify(postRepository).addCommentCount(100L, -1);
    }
}
