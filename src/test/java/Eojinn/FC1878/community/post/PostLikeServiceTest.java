package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.LikeResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.tactic.TacticBoardService;
import Eojinn.FC1878.upload.ImageStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 게시글 좋아요: 한 번만, 취소, 내 글 금지, 상세의 liked */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostLikeServiceTest {

    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostReportRepository reportRepository;
    @Mock MemberService memberService;
    @Mock ImageStorage imageStorage;
    @Mock TacticBoardService tacticBoardService;
    @Mock PostTagResolver tagResolver;

    PostService service;
    Member author;
    Member fan;
    Post post;

    @BeforeEach
    void setUp() {
        service = new PostService(postRepository, likeRepository, reportRepository, memberService, imageStorage, tagResolver, tacticBoardService);
        author = member(1, "author");
        fan = member(2, "fan");
        post = withId(Post.create(author, PostCategory.FREE, "제목", "내용"), 100);
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));
        when(postRepository.findById(100L)).thenReturn(Optional.of(post));
        when(memberService.getMember(2L)).thenReturn(fan);
    }

    /** DB 에서 좋아요 수가 바뀐 것처럼 */
    private void likeCountBecomes(int n) {
        ReflectionTestUtils.setField(post, "likeCount", n);
    }

    @Test
    @DisplayName("처음 누르면 저장하고 좋아요 수 +1")
    void like() {
        when(likeRepository.existsByPostIdAndMemberId(100L, 2L)).thenReturn(false);
        when(postRepository.addLikeCount(100L, 1)).thenAnswer(inv -> { likeCountBecomes(1); return 1; });

        LikeResponse r = service.like(2L, 100L);

        verify(likeRepository).save(argThat((PostLike l) -> l.getPost() == post && l.getMember() == fan));
        assertThat(r.liked()).isTrue();
        assertThat(r.likeCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("이미 눌렀으면 다시 저장하지 않고 수도 그대로 (두 번 눌러도 1)")
    void likeTwice() {
        likeCountBecomes(1);
        when(likeRepository.existsByPostIdAndMemberId(100L, 2L)).thenReturn(true);

        LikeResponse r = service.like(2L, 100L);

        verify(likeRepository, never()).save(any());
        verify(postRepository, never()).addLikeCount(anyLong(), anyInt());
        assertThat(r.likeCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("취소하면 지우고 좋아요 수 -1, 안 눌렀던 글이면 수는 그대로")
    void unlike() {
        likeCountBecomes(3);
        when(likeRepository.deleteByPostAndMember(100L, 2L)).thenReturn(1);
        when(postRepository.addLikeCount(100L, -1)).thenAnswer(inv -> { likeCountBecomes(2); return 1; });

        LikeResponse r = service.unlike(2L, 100L);
        assertThat(r.liked()).isFalse();
        assertThat(r.likeCount()).isEqualTo(2);

        when(likeRepository.deleteByPostAndMember(100L, 3L)).thenReturn(0);
        service.unlike(3L, 100L);
        verify(postRepository, times(1)).addLikeCount(100L, -1);
    }

    @Test
    @DisplayName("내 글에는 좋아요 금지")
    void ownPost() {
        assertThatThrownBy(() -> service.like(1L, 100L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CANNOT_LIKE_OWN_POST);
        verify(likeRepository, never()).save(any());
    }

    @Test
    @DisplayName("상세: 로그인한 회원이 눌렀는지 liked 로 알려 줌 (손님은 false)")
    void readLiked() {
        when(likeRepository.existsByPostIdAndMemberId(100L, 2L)).thenReturn(true);

        assertThat(service.read(100L, 2L).liked()).isTrue();
        assertThat(service.read(100L, null).liked()).isFalse();
        // 조회수는 엔티티가 아니라 DB 에서 바로 +1 (좋아요 · 신고 수를 덮어쓰지 않게), 응답에는 +1 한 값
        verify(postRepository, times(2)).addViewCount(100L);
        assertThat(post.getViewCount()).isZero();
        assertThat(service.read(100L, null).viewCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("지워진 글은 좋아요 불가")
    void deletedPost() {
        when(postRepository.findByIdAndDeletedFalse(200L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.like(2L, 200L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.POST_NOT_FOUND);
    }
}
