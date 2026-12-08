package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.PostRequest;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** 글에 이미지 붙이기: 우리 서버 이미지만, 중복 제거, 5장까지, 수정하면 통째로 바뀜 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostImageServiceTest {

    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostReportRepository reportRepository;
    @Mock MemberService memberService;
    @Mock ImageStorage imageStorage;
    @Mock TacticBoardService tacticBoardService;
    @Mock PostTagResolver tagResolver;

    PostService service;
    Member author;

    /** 테스트용 업로드 이미지 주소 (n 번째) */
    static String img(int n) {
        return "/uploads/posts/2026/11/0000000" + n + "-0000-0000-0000-000000000000.png";
    }

    @BeforeEach
    void setUp() {
        service = new PostService(postRepository, likeRepository, reportRepository, memberService, imageStorage, tagResolver, tacticBoardService);
        author = member(1, "author");
        when(memberService.getMember(1L)).thenReturn(author);
        when(imageStorage.isStored(anyString())).thenReturn(true);
        when(postRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 100));
    }

    /** 저장된 글을 꺼내 봄 (postRepository.save 에 넘어간 값) */
    private Post created() {
        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(saved.capture());
        return saved.getValue();
    }

    @Test
    @DisplayName("이미지 주소를 순서대로 저장 (중복은 한 번만)")
    void create() {
        service.create(1L, new PostRequest(PostCategory.FREE, "제목", "내용", List.of(img(2), img(1), img(2)), null, null));

        Post p = created();
        assertThat(p.imageUrls()).containsExactly(img(2), img(1));
        assertThat(p.getImages()).extracting(PostImage::getSortOrder).containsExactly(0, 1);
    }

    @Test
    @DisplayName("이미지 없이도 글쓰기 가능 (null · 빈 목록)")
    void noImages() {
        service.create(1L, new PostRequest(PostCategory.FREE, "제목", "내용", null, null, null));
        assertThat(created().imageUrls()).isEmpty();
    }

    @Test
    @DisplayName("우리 서버에 올린 이미지가 아니면 거절")
    void foreignImage() {
        when(imageStorage.isStored("https://evil.example.com/x.png")).thenReturn(false);
        assertThatThrownBy(() -> service.create(1L, new PostRequest(PostCategory.FREE, "제목", "내용",
                List.of("https://evil.example.com/x.png"), null, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_IMAGE);
        verify(postRepository, never()).save(any());
    }

    @Test
    @DisplayName("6장 이상이면 거절")
    void tooMany() {
        List<String> six = List.of(img(1), img(2), img(3), img(4), img(5), img(6));
        assertThatThrownBy(() -> service.create(1L, new PostRequest(PostCategory.FREE, "제목", "내용", six, null, null)))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.TOO_MANY_IMAGES);
    }

    @Test
    @DisplayName("수정하면 이미지가 통째로 바뀌고 응답에 새 목록")
    void update() {
        Post post = withId(Post.create(author, PostCategory.FREE, "제목", "내용"), 100);
        post.replaceImages(List.of(img(1), img(2)));
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));

        var r = service.update(1L, 100L, new PostRequest(PostCategory.FREE, "새 제목", "새 내용", List.of(img(3)), null, null));

        assertThat(r.images()).containsExactly(img(3));
        assertThat(post.getImages()).singleElement().extracting(PostImage::getSortOrder).isEqualTo(0);
    }

    @Test
    @DisplayName("전술판 붙이기: 있는 공유 코드만 (없는 코드는 거절, 빈 값은 안 붙임)")
    void tactic() {
        when(tacticBoardService.exists("Abcdefgh23")).thenReturn(true);
        service.create(1L, new PostRequest(PostCategory.TACTICS, "전술", "내용", null, null, " Abcdefgh23 "));
        assertThat(created().getTacticCode()).isEqualTo("Abcdefgh23");

        assertThatThrownBy(() -> service.create(1L, new PostRequest(PostCategory.TACTICS, "전술", "내용", null, null, "missing")))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.TACTIC_NOT_FOUND);
    }
}
