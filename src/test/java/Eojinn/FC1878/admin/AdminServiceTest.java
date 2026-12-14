package Eojinn.FC1878.admin;

import Eojinn.FC1878.admin.AdminDtos.MemberRow;
import Eojinn.FC1878.admin.AdminDtos.PostActionResponse;
import Eojinn.FC1878.admin.AdminDtos.ReportedPost;
import Eojinn.FC1878.admin.AdminService.ReportFilter;
import Eojinn.FC1878.community.post.Post;
import Eojinn.FC1878.community.post.PostCategory;
import Eojinn.FC1878.community.post.PostReportRepository;
import Eojinn.FC1878.community.post.PostRepository;
import Eojinn.FC1878.community.post.ReportReason;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.Role;
import Eojinn.FC1878.member.SuspensionGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 관리자: DB 권한 확인, 신고 처리(가리기 · 문제없음 · 삭제)와 처리 대기 수, 신고 목록 사유 집계, 권한 바꾸기 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminServiceTest {

    @Mock MemberRepository memberRepository;
    @Mock PostRepository postRepository;
    @Mock PostReportRepository reportRepository;
    @Mock SuspensionGuard suspensionGuard;

    AdminService service;
    Member admin;
    Member user;
    Post post;

    @BeforeEach
    void setUp() {
        service = new AdminService(memberRepository, postRepository, reportRepository, suspensionGuard);
        admin = member(1, "admin");
        admin.changeRole(Role.ADMIN);
        user = member(2, "user");
        post = withId(Post.create(user, PostCategory.FREE, "제목", "내용"), 100);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(memberRepository.findById(2L)).thenReturn(Optional.of(user));
        when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.of(post));
    }

    /** 신고 n건이 쌓이고(그중 기준 이상이면 가려진) 상태로 */
    private void reported(int count, boolean blinded) {
        ReflectionTestUtils.setField(post, "reportCount", count);
        ReflectionTestUtils.setField(post, "blinded", blinded);
    }

    @Test
    @DisplayName("DB 에서 관리자가 아니면 거절 (토큰에 ADMIN 이 남아 있어도), 로그인 안 했어도 거절")
    void requireAdmin() {
        assertThatThrownBy(() -> service.stats(2L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ADMIN_ONLY);
        assertThatThrownBy(() -> service.blind(null, 100L))
                .extracting("errorCode").isEqualTo(ErrorCode.ADMIN_ONLY);
        assertThat(post.isBlinded()).isFalse();
    }

    /** 신고 글 처리 (문제없음 · 가리기 · 삭제) */
    @Nested
    @DisplayName("신고 처리")
    class Actions {

        @Test
        @DisplayName("문제없음: 가림을 풀고 지금까지 신고는 처리한 것으로 (처리 대기 0)")
        void keep() {
            reported(5, true);

            PostActionResponse res = service.keep(1L, 100L);

            assertThat(res.blinded()).isFalse();
            assertThat(res.pendingReports()).isZero();
            assertThat(post.getReportCount()).isEqualTo(5);           // 신고 기록은 그대로
            assertThat(post.getReportReviewedCount()).isEqualTo(5);
        }

        @Test
        @DisplayName("문제없음 뒤에 새 신고가 들어오면 그 수만 처리 대기")
        void pendingAfterReview() {
            reported(5, true);
            service.keep(1L, 100L);

            reported(7, false);

            assertThat(post.pendingReportCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("가리기: 신고가 기준보다 적어도 바로 가림, 처리 대기 0")
        void blind() {
            reported(2, false);

            PostActionResponse res = service.blind(1L, 100L);

            assertThat(res.blinded()).isTrue();
            assertThat(res.pendingReports()).isZero();
        }

        @Test
        @DisplayName("삭제: 글이 지워지고 신고도 처리됨, 이미 지운 글은 없는 글")
        void delete() {
            reported(3, false);

            PostActionResponse res = service.delete(1L, 100L);

            assertThat(res.deleted()).isTrue();
            assertThat(post.isDeleted()).isTrue();
            assertThat(res.pendingReports()).isZero();

            when(postRepository.findByIdAndDeletedFalse(100L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.keep(1L, 100L))
                    .extracting("errorCode").isEqualTo(ErrorCode.POST_NOT_FOUND);
        }
    }

    @Test
    @DisplayName("신고 목록: 사유별 수는 많은 순, 마지막 신고 시각, 처리 대기 수")
    void reportedPosts() {
        reported(4, false);
        when(postRepository.findPendingReports(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(post)));
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 1, 12, 0);
        when(reportRepository.countReasons(List.of(100L))).thenReturn(List.of(
                reason(100L, ReportReason.ABUSE, 1, t1),
                reason(100L, ReportReason.SPAM, 3, t2)));

        PageResponse<ReportedPost> page = service.reportedPosts(1L, ReportFilter.PENDING, 0, 20);

        ReportedPost row = page.content().getFirst();
        assertThat(row.pendingReports()).isEqualTo(4);
        assertThat(row.authorNickname()).isEqualTo("user");
        assertThat(row.reasons()).extracting(AdminDtos.ReasonStat::reason)
                .containsExactly(ReportReason.SPAM, ReportReason.ABUSE);
        assertThat(row.lastReportedAt()).isEqualTo(t2);
    }

    @Test
    @DisplayName("신고 목록: BLINDED · ALL 은 각자 다른 조회, 페이지 크기는 50 까지")
    void reportFilters() {
        when(postRepository.findBlinded(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(postRepository.findReported(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        service.reportedPosts(1L, ReportFilter.BLINDED, 0, 20);
        service.reportedPosts(1L, ReportFilter.ALL, 0, 500);

        verify(postRepository).findBlinded(any(Pageable.class));
        verify(postRepository).findReported(argThat((Pageable p) -> p.getPageSize() == AdminService.MAX_PAGE_SIZE));
        verify(reportRepository, never()).countReasons(any());   // 빈 페이지면 집계 안 함
    }

    /** 회원 권한 바꾸기 */
    @Nested
    @DisplayName("권한 바꾸기")
    class ChangeRole {

        @Test
        @DisplayName("일반 회원 → 관리자 → 일반 회원")
        void promoteAndDemote() {
            MemberRow row = service.changeRole(1L, 2L, Role.ADMIN);
            assertThat(row.role()).isEqualTo(Role.ADMIN);
            assertThat(user.isAdmin()).isTrue();

            service.changeRole(1L, 2L, Role.USER);
            assertThat(user.getRole()).isEqualTo(Role.USER);
        }

        @Test
        @DisplayName("거절: 내 권한, 탈퇴로 바꾸기, 탈퇴한 회원, 없는 회원")
        void reject() {
            assertThatThrownBy(() -> service.changeRole(1L, 1L, Role.USER))
                    .extracting("errorCode").isEqualTo(ErrorCode.CANNOT_CHANGE_OWN_ROLE);
            assertThatThrownBy(() -> service.changeRole(1L, 2L, Role.WITHDRAWN))
                    .extracting("errorCode").isEqualTo(ErrorCode.INVALID_ROLE);

            user.withdraw("x");
            assertThatThrownBy(() -> service.changeRole(1L, 2L, Role.ADMIN))
                    .extracting("errorCode").isEqualTo(ErrorCode.WITHDRAWN_MEMBER);

            when(memberRepository.findById(9L)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> service.changeRole(1L, 9L, Role.ADMIN))
                    .extracting("errorCode").isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("이용 정지")
    class Suspend {

        @Test
        @DisplayName("기간 정지: 그 날짜까지 정지 + 바로 모든 기기 로그아웃, 기한이 지나면 저절로 풀림")
        void days() {
            MemberRow row = service.suspend(1L, 2L, 7, "  욕설 반복 ");

            LocalDateTime now = LocalDateTime.now();
            assertThat(user.isSuspended(now)).isTrue();
            assertThat(user.isSuspended(now.plusDays(8))).isFalse();
            assertThat(user.getSuspendReason()).isEqualTo("욕설 반복");
            assertThat(row.suspendedUntil()).isNotNull();
            assertThat(row.suspendedForever()).isFalse();
            verify(suspensionGuard).kickOut(2L);
        }

        @Test
        @DisplayName("기간을 비우면 영구 정지, 해제하면 바로 풀리고 표시도 지움")
        void permanentAndRelease() {
            MemberRow row = service.suspend(1L, 2L, null, "광고");
            assertThat(row.suspendedForever()).isTrue();
            assertThat(user.isSuspended(LocalDateTime.now().plusYears(100))).isTrue();

            MemberRow released = service.unsuspend(1L, 2L);
            assertThat(released.suspendedUntil()).isNull();
            assertThat(user.isSuspended(LocalDateTime.now())).isFalse();
            verify(suspensionGuard).release(2L);
        }

        @Test
        @DisplayName("나 자신 · 관리자 · 탈퇴 회원은 정지 불가, 관리자가 아니면 거절")
        void rejects() {
            assertThatThrownBy(() -> service.suspend(1L, 1L, 1, "x"))
                    .extracting("errorCode").isEqualTo(ErrorCode.CANNOT_SUSPEND);

            Member other = member(3, "other");
            other.changeRole(Role.ADMIN);
            when(memberRepository.findById(3L)).thenReturn(Optional.of(other));
            assertThatThrownBy(() -> service.suspend(1L, 3L, 1, "x"))
                    .extracting("errorCode").isEqualTo(ErrorCode.CANNOT_SUSPEND);

            assertThatThrownBy(() -> service.suspend(2L, 1L, 1, "x"))
                    .extracting("errorCode").isEqualTo(ErrorCode.ADMIN_ONLY);

            user.withdraw("x");
            assertThatThrownBy(() -> service.suspend(1L, 2L, 1, "x"))
                    .extracting("errorCode").isEqualTo(ErrorCode.WITHDRAWN_MEMBER);
            verify(suspensionGuard, never()).kickOut(any());
        }
    }

    @Test
    @DisplayName("ADMIN_EMAILS: 쉼표로 나누고 공백 · 대소문자 정리, 가입한 회원만 관리자로 (탈퇴 회원 제외)")
    void bootstrap() {
        assertThat(AdminBootstrap.parse(" Admin@Test.com , ,b@test.com,admin@test.com ")).containsExactly("admin@test.com", "b@test.com");
        assertThat(AdminBootstrap.parse(null)).isEmpty();

        Member withdrawn = member(3, "gone");
        withdrawn.withdraw("x");
        when(memberRepository.findByEmailIn(anyCollection())).thenReturn(List.of(user, withdrawn));
        AdminBootstrap bootstrap = new AdminBootstrap(memberRepository);
        ReflectionTestUtils.setField(bootstrap, "emails", "user@test.com, gone@test.com, nobody@test.com");

        bootstrap.run(null);

        assertThat(user.isAdmin()).isTrue();
        assertThat(withdrawn.getRole()).isEqualTo(Role.WITHDRAWN);
    }

    /** 신고 사유 통계 한 줄을 테스트용으로 만들기 */
    private static PostReportRepository.ReasonCount reason(Long postId, ReportReason reason, long count, LocalDateTime lastAt) {
        return new PostReportRepository.ReasonCount() {
            public Long getPostId() { return postId; }
            public ReportReason getReason() { return reason; }
            public long getCount() { return count; }
            public LocalDateTime getLastAt() { return lastAt; }
        };
    }
}
