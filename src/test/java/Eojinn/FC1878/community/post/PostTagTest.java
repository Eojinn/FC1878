package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.PostRequest;
import Eojinn.FC1878.community.post.PostDtos.TagRequest;
import Eojinn.FC1878.community.post.PostDtos.TagResponse;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.TeamRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** 팀 · 선수 태그: 실제 팀 · 선수만, 이름 붙이기, 중복 제거, 5개까지, 글 저장 · 응답 · 태그별 목록 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostTagTest {

    @Mock TeamRepository teamRepository;
    @Mock PlayerRepository playerRepository;
    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostReportRepository reportRepository;
    @Mock MemberService memberService;
    @Mock ImageStorage imageStorage;
    @Mock TacticBoardService tacticBoardService;

    PostTagResolver resolver;
    PostService service;

    @BeforeEach
    void setUp() {
        resolver = new PostTagResolver(teamRepository, playerRepository);
        service = new PostService(postRepository, likeRepository, reportRepository, memberService, imageStorage, resolver, tacticBoardService);
        ReflectionTestUtils.setField(service, "hotLikeCount", 5);

        Team spurs = team(2, "Tottenham");
        spurs.changeKoreanName("토트넘");
        when(teamRepository.findById(2L)).thenReturn(Optional.of(spurs));
        for (long id = 3; id <= 8; id++) when(teamRepository.findById(id)).thenReturn(Optional.of(team(id, "Team " + id)));

        Player son = player(22, "Heung-Min Son", "Left Winger", "Korea Republic", spurs);
        son.markKoreanName("손흥민", java.time.LocalDateTime.now());
        when(playerRepository.findById(22L)).thenReturn(Optional.of(son));
        when(playerRepository.findById(33L)).thenReturn(Optional.of(player(33, "Cole Palmer", "Attacking Midfield", "England", null)));
        when(memberService.getMember(1L)).thenReturn(member(1, "author"));
    }

    @Test
    @DisplayName("태그 이름: 팀은 화면 이름(한글), 선수는 한글 이름이 있으면 한글")
    void names() {
        List<Post.TagValue> tags = resolver.resolve(List.of(
                new TagRequest(TagType.TEAM, 2L), new TagRequest(TagType.PLAYER, 22L), new TagRequest(TagType.PLAYER, 33L)));

        assertThat(tags).extracting(Post.TagValue::name).containsExactly("토트넘", "손흥민", "Cole Palmer");
    }

    @Test
    @DisplayName("같은 태그는 한 번만, 없으면 빈 목록")
    void distinct() {
        assertThat(resolver.resolve(List.of(new TagRequest(TagType.TEAM, 2L), new TagRequest(TagType.TEAM, 2L)))).hasSize(1);
        assertThat(resolver.resolve(null)).isEmpty();
    }

    @Test
    @DisplayName("거절: 없는 팀 · 선수, 6개 이상, 종류 · id 빠짐")
    void rejects() {
        assertThatThrownBy(() -> resolver.resolve(List.of(new TagRequest(TagType.PLAYER, 999L))))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.TAG_NOT_FOUND);
        List<TagRequest> six = List.of(new TagRequest(TagType.TEAM, 3L), new TagRequest(TagType.TEAM, 4L), new TagRequest(TagType.TEAM, 5L),
                new TagRequest(TagType.TEAM, 6L), new TagRequest(TagType.TEAM, 7L), new TagRequest(TagType.TEAM, 8L));
        assertThatThrownBy(() -> resolver.resolve(six))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.TOO_MANY_TAGS);
        assertThatThrownBy(() -> resolver.resolve(List.of(new TagRequest(null, 2L))))
                .isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("글 저장 시 태그가 순서대로 붙고, 응답에는 팀 · 선수 페이지 링크")
    void saveAndResponse() {
        when(postRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 100));

        service.create(1L, new PostRequest(PostCategory.FREE, "제목", "내용", null,
                List.of(new TagRequest(TagType.PLAYER, 22L), new TagRequest(TagType.TEAM, 2L)), null));

        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(saved.capture());
        Post p = saved.getValue();
        assertThat(p.getTags()).extracting(PostTag::getSortOrder).containsExactly(0, 1);
        assertThat(TagResponse.of(p)).extracting(TagResponse::link).containsExactly("/players/22", "/teams/2");
        assertThat(TagResponse.of(p)).extracting(TagResponse::type).containsExactly("PLAYER", "TEAM");
    }

    @Test
    @DisplayName("태그별 목록: 그 팀을 태그한 글을 최신순으로")
    void listByTag() {
        Post post = withId(Post.create(member(1, "author"), PostCategory.FREE, "토트넘 이야기", "내용"), 100);
        post.replaceTags(List.of(new Post.TagValue(TagType.TEAM, 2L, "토트넘")));
        when(postRepository.findByTag(eq(TagType.TEAM), eq(2L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(post)));

        var r = service.listByTag(TagType.TEAM, 2L, 0, 5);

        assertThat(r.content()).singleElement().satisfies(s -> {
            assertThat(s.title()).isEqualTo("토트넘 이야기");
            assertThat(s.tags()).extracting(TagResponse::name).containsExactly("토트넘");
        });
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(postRepository).findByTag(eq(TagType.TEAM), eq(2L), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        assertThat(pageable.getValue().getSort().toString()).isEqualTo("id: DESC");
    }
}
