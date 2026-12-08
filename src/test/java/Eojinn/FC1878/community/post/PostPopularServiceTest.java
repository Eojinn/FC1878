package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.PostSummaryResponse;
import Eojinn.FC1878.global.common.PageResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 인기글: 기간 필터, 비었을 때 전체 기간으로 대신(fallback), 인기 배지 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostPopularServiceTest {

    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostReportRepository reportRepository;
    @Mock MemberService memberService;
    @Mock ImageStorage imageStorage;
    @Mock TacticBoardService tacticBoardService;
    @Mock PostTagResolver tagResolver;

    PostService service;

    @BeforeEach
    void setUp() {
        service = new PostService(postRepository, likeRepository, reportRepository, memberService, imageStorage, tagResolver, tacticBoardService);
        ReflectionTestUtils.setField(service, "hotLikeCount", 5);
    }

    /** 좋아요 수가 정해진 테스트용 글 */
    private Post post(long id, int likes) {
        Post p = withId(Post.create(member(1, "author"), PostCategory.FREE, "글 " + id, "내용"), id);
        ReflectionTestUtils.setField(p, "likeCount", likes);
        return p;
    }

    /** 글 목록을 한 페이지로 감싸기 */
    private static Page<Post> page(Post... posts) {
        return new PageImpl<>(List.of(posts));
    }

    @Test
    @DisplayName("인기순은 최근 days 일 글만 (기본 7일), 좋아요 5개 이상이면 인기 배지")
    void popularWithinPeriod() {
        when(postRepository.findPopular(any(), isNull(), any(Pageable.class))).thenReturn(page(post(1, 7), post(2, 1)));

        PageResponse<PostSummaryResponse> r = service.list(null, null, "popular", 7, false, 0, 20);

        ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(postRepository).findPopular(from.capture(), isNull(), any(Pageable.class));
        assertThat(from.getValue()).isBetween(LocalDateTime.now().minusDays(7).minusMinutes(1), LocalDateTime.now().minusDays(7).plusMinutes(1));
        assertThat(r.content()).extracting(PostSummaryResponse::hot).containsExactly(true, false);
    }

    @Test
    @DisplayName("days=0 이면 전체 기간")
    void allTime() {
        when(postRepository.findPopular(isNull(), isNull(), any(Pageable.class))).thenReturn(page(post(1, 0)));
        service.list(null, null, "popular", 0, false, 0, 20);
        verify(postRepository).findPopular(isNull(), isNull(), any(Pageable.class));
    }

    @Test
    @DisplayName("fallback: 기간 안에 글이 없으면 전체 기간 인기글로 대신 (사이드바용)")
    void fallback() {
        when(postRepository.findPopular(notNull(), isNull(), any(Pageable.class))).thenReturn(page());
        when(postRepository.findPopular(isNull(), isNull(), any(Pageable.class))).thenReturn(page(post(9, 3)));

        assertThat(service.list(null, null, "popular", 7, true, 0, 5).content()).hasSize(1);
        assertThat(service.list(null, null, "popular", 7, false, 0, 5).content()).isEmpty();
    }

    @Test
    @DisplayName("검색어가 있으면 기간 없이 좋아요 → 조회수 순")
    void popularSearch() {
        when(postRepository.findByTitleContainingAndDeletedFalseAndBlindedFalse(eq("더비"), any(Pageable.class))).thenReturn(page(post(1, 2)));

        service.list(null, "더비", "popular", 7, false, 0, 20);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(postRepository).findByTitleContainingAndDeletedFalseAndBlindedFalse(eq("더비"), pageable.capture());
        assertThat(pageable.getValue().getSort().toString()).startsWith("likeCount: DESC");
        verify(postRepository, never()).findPopular(any(), any(), any());
    }
}
