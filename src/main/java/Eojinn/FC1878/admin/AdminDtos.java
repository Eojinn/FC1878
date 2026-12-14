package Eojinn.FC1878.admin;

import Eojinn.FC1878.community.post.Post;
import Eojinn.FC1878.community.post.PostCategory;
import Eojinn.FC1878.community.post.PostReport;
import Eojinn.FC1878.community.post.ReportReason;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

/** 관리자 페이지 요청 · 응답 형식 모음 */
public class AdminDtos {

    /** 대시보드 숫자 (회원은 탈퇴 제외, 글은 삭제 제외. today = 오늘 0시부터) */
    public record Stats(long members, long membersToday, long admins,
                        long posts, long postsToday,
                        long pendingReports, long blindedPosts, long suspendedMembers) {
    }

    /** 신고 사유별 건수 */
    public record ReasonStat(ReportReason reason, long count) {
    }

    /**
     * 신고 들어온 글 한 줄
     * @param pendingReports 관리자가 마지막으로 확인한 뒤 새로 들어온 신고 수
     * @param reasons        사유별 신고 수 (많은 순)
     */
    public record ReportedPost(Long postId, PostCategory category, String title,
                               Long authorId, String authorNickname,
                               int reportCount, int pendingReports, boolean blinded, boolean deleted,
                               List<ReasonStat> reasons, LocalDateTime lastReportedAt, LocalDateTime createdAt) {
        /** 글 엔티티와 신고 사유 통계로 신고 글 한 줄 만들기 */
        public static ReportedPost of(Post p, List<ReasonStat> reasons, LocalDateTime lastReportedAt) {
            return new ReportedPost(p.getId(), p.getCategory(), p.getTitle(),
                    p.getAuthor().getId(), p.getAuthor().getNickname(),
                    p.getReportCount(), p.pendingReportCount(), p.isBlinded(), p.isDeleted(),
                    reasons, lastReportedAt, p.getCreatedAt());
        }
    }

    /** 신고 한 건 */
    public record ReportItem(Long id, Long reporterId, String reporterNickname,
                             ReportReason reason, String detail, LocalDateTime createdAt) {
        /** 신고 엔티티로 신고 한 건 만들기 */
        public static ReportItem from(PostReport r) {
            return new ReportItem(r.getId(), r.getMember().getId(), r.getMember().getNickname(),
                    r.getReason(), r.getDetail(), r.getCreatedAt());
        }
    }

    /** 신고 처리 결과 */
    public record PostActionResponse(Long postId, boolean blinded, boolean deleted, int pendingReports) {
        /** 글에 관리자 처리를 한 뒤의 상태 응답 */
        public static PostActionResponse from(Post p) {
            return new PostActionResponse(p.getId(), p.isBlinded(), p.isDeleted(), p.pendingReportCount());
        }
    }

    /** 회원 한 줄 (소셜 가입 임시 이메일은 빈 값) */
    /**
     * @param suspendedUntil 이용 정지가 끝나는 시각 (정지 중이 아니면 null)
     * @param suspendedForever 영구 정지인지
     */
    public record MemberRow(Long id, String email, String nickname, Role role, int point,
                            long postCount, boolean passwordLogin, LocalDateTime createdAt,
                            LocalDateTime suspendedUntil, boolean suspendedForever, String suspendReason) {
        /** 회원 한 줄 만들기 (소셜 가입 임시 이메일은 숨김, 기한이 지난 정지는 빈 값) */
        public static MemberRow of(Member m, long postCount) {
            String email = m.getEmail().endsWith("@social.fc1878") ? null : m.getEmail();
            boolean suspended = m.isSuspended(LocalDateTime.now());
            return new MemberRow(m.getId(), email, m.getNickname(), m.getRole(), m.getPoint(),
                    postCount, m.isPasswordLogin(), m.getCreatedAt(),
                    suspended ? m.getSuspendedUntil() : null, suspended && m.isPermanentlySuspended(),
                    suspended ? m.getSuspendReason() : null);
        }
    }

    /**
     * 이용 정지
     * @param days   정지 일수 (1~3650). 비우면 영구 정지
     * @param reason 사유 (본인이 로그인할 때 보임)
     */
    public record SuspendRequest(@Min(1) @Max(3650) Integer days,
                                 @NotBlank @Size(max = 200) String reason) {
    }

    /** 권한 바꾸기: USER 또는 ADMIN */
    public record RoleRequest(@NotNull Role role) {
    }
}
