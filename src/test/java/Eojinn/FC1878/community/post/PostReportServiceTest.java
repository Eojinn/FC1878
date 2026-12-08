package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.ReportRequest;
import Eojinn.FC1878.community.post.PostDtos.ReportResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.tactic.TacticBoardService;
import Eojinn.FC1878.upload.ImageStorage;
import Eojinn.FC1878.member.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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

/** 게시글 신고: 한 번만, 내 글 금지, 기타는 내용 필수, 쌓이면 가림, 가려진 글은 글쓴이 · 관리자만 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostReportServiceTest {

    @Mock PostRepository postRepository;
    @Mock PostLikeRepository likeRepository;
    @Mock PostReportRepository reportRepository;
    @Mock MemberService memberService;
    @Mock ImageStorage imageStorage;
    @Mock TacticBoardService tacticBoardService;
    @Mock PostTagResolver tagResolver;

    PostService service;
    Member author;
    Member reporter;
    Post post;

    @BeforeEach
    void setUp() {
        service = new PostService(postRepository, likeRepository, reportRepository, memberService, imageStorage, tagResolver, tacticBoardService);
        ReflectionTestUtils.setField(service, "blindReportCount", 5);
        author = member(1, "author");
        reporter = member(2, "reporter");
        post = withId(Post.create(author, PostCategory.FREE, "제목", "내용"), 100);
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));
        when(postRepository.findById(100L)).thenReturn(Optional.of(post));
        when(memberService.getMember(1L)).thenReturn(author);
        when(memberService.getMember(2L)).thenReturn(reporter);
    }

    /** 이 코드를 실행하면 이 ErrorCode 의 BusinessException 이 나는지 확인 */
    private static void expectError(Runnable r, ErrorCode code) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("신고하면 저장하고 신고 수를 올림 (기준 5건을 함께 넘김)")
    void report() {
        ReportResponse r = service.report(2L, 100L, new ReportRequest(ReportReason.SPAM, "  홍보 링크  "));

        ArgumentCaptor<PostReport> saved = ArgumentCaptor.forClass(PostReport.class);
        verify(reportRepository).save(saved.capture());
        assertThat(saved.getValue().getReason()).isEqualTo(ReportReason.SPAM);
        assertThat(saved.getValue().getDetail()).isEqualTo("홍보 링크");
        assertThat(saved.getValue().getMember()).isSameAs(reporter);
        verify(postRepository).addReport(100L, 5);
        assertThat(r.reported()).isTrue();
        assertThat(r.blinded()).isFalse();
    }

    @Test
    @DisplayName("이번 신고로 기준을 넘으면 blinded=true 로 알려 줌")
    void blindedByThisReport() {
        when(postRepository.addReport(100L, 5)).thenAnswer(inv -> {
            ReflectionTestUtils.setField(post, "blinded", true);
            return 1;
        });
        assertThat(service.report(2L, 100L, new ReportRequest(ReportReason.ABUSE, null)).blinded()).isTrue();
    }

    @Test
    @DisplayName("빈 내용은 저장하지 않음 (null)")
    void blankDetail() {
        service.report(2L, 100L, new ReportRequest(ReportReason.ABUSE, "   "));
        verify(reportRepository).save(argThat((PostReport r) -> r.getDetail() == null));
    }

    @Test
    @DisplayName("거절: 내 글, 이미 신고함, 기타인데 내용 없음")
    void rejects() {
        expectError(() -> service.report(1L, 100L, new ReportRequest(ReportReason.SPAM, null)), ErrorCode.CANNOT_REPORT_OWN_POST);
        expectError(() -> service.report(2L, 100L, new ReportRequest(ReportReason.ETC, " ")), ErrorCode.REPORT_DETAIL_REQUIRED);
        when(reportRepository.existsByPostIdAndMemberId(100L, 2L)).thenReturn(true);
        expectError(() -> service.report(2L, 100L, new ReportRequest(ReportReason.SPAM, null)), ErrorCode.ALREADY_REPORTED);
        verify(reportRepository, never()).save(any());
        verify(postRepository, never()).addReport(anyLong(), anyInt());
    }

    @Test
    @DisplayName("가려진 글: 손님 · 다른 회원은 못 보고, 글쓴이 · 관리자는 봄 (blinded=true)")
    void blindedVisibility() {
        ReflectionTestUtils.setField(post, "blinded", true);
        Member admin = member(9, "admin");
        ReflectionTestUtils.setField(admin, "role", Role.ADMIN);
        when(memberService.getMember(9L)).thenReturn(admin);

        expectError(() -> service.read(100L, null), ErrorCode.POST_BLINDED);
        expectError(() -> service.read(100L, 2L), ErrorCode.POST_BLINDED);
        assertThat(service.read(100L, 1L).blinded()).isTrue();
        assertThat(service.read(100L, 9L).blinded()).isTrue();
    }

    @Test
    @DisplayName("가려진 글에는 좋아요 · 신고도 불가")
    void blindedActions() {
        ReflectionTestUtils.setField(post, "blinded", true);
        expectError(() -> service.like(2L, 100L), ErrorCode.POST_BLINDED);
        expectError(() -> service.report(2L, 100L, new ReportRequest(ReportReason.SPAM, null)), ErrorCode.POST_BLINDED);
    }

    @Test
    @DisplayName("상세의 reported: 내가 신고했는지")
    void reportedFlag() {
        when(reportRepository.existsByPostIdAndMemberId(100L, 2L)).thenReturn(true);
        assertThat(service.read(100L, 2L).reported()).isTrue();
        assertThat(service.read(100L, null).reported()).isFalse();
    }
}
