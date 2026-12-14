package Eojinn.FC1878.admin;

import Eojinn.FC1878.admin.AdminDtos.*;
import Eojinn.FC1878.admin.AdminService.ReportFilter;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.member.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 관리자 페이지 API (관리자만 사용 가능) */
@Tag(name = "관리자", description = "관리자(ADMIN)만. 처음 관리자는 ADMIN_EMAILS 환경변수로 지정")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @Operation(summary = "대시보드 숫자", description = "회원(탈퇴 제외) · 오늘 가입 · 관리자 수, 글 · 오늘 글, 처리 대기 신고 글, 가려진 글")
    @GetMapping("/stats")
    public Stats stats(@AuthenticationPrincipal Long adminId) {
        return adminService.stats(adminId);
    }

    @Operation(summary = "신고 들어온 글", description = """
            status=PENDING(처리 대기: 확인 뒤 새 신고가 있는 글, 가려진 글 · 신고 많은 순) | BLINDED(지금 가려진 글) | ALL(신고가 한 번이라도 들어온 글, 삭제 포함)""")
    @GetMapping("/reports")
    public PageResponse<ReportedPost> reports(@AuthenticationPrincipal Long adminId,
                                              @RequestParam(defaultValue = "PENDING") ReportFilter status,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return adminService.reportedPosts(adminId, status, page, size);
    }

    @Operation(summary = "글의 신고 내역", description = "신고한 회원 · 사유 · 내용 (최근 순)")
    @GetMapping("/posts/{postId}/reports")
    public List<ReportItem> reportsOf(@AuthenticationPrincipal Long adminId, @PathVariable Long postId) {
        return adminService.reportsOf(adminId, postId);
    }

    @Operation(summary = "가리기", description = "목록에서 빼고 글쓴이 · 관리자만 열람. 지금까지 신고는 처리한 것으로")
    @PostMapping("/posts/{postId}/blind")
    public PostActionResponse blind(@AuthenticationPrincipal Long adminId, @PathVariable Long postId) {
        return adminService.blind(adminId, postId);
    }

    @Operation(summary = "문제없음 (가림 해제)", description = "가림을 풀고 지금까지 신고는 처리한 것으로. 새 신고가 기준만큼 다시 쌓이면 또 가려짐")
    @PostMapping("/posts/{postId}/keep")
    public PostActionResponse keep(@AuthenticationPrincipal Long adminId, @PathVariable Long postId) {
        return adminService.keep(adminId, postId);
    }

    @Operation(summary = "글 삭제 (관리자)")
    @DeleteMapping("/posts/{postId}")
    public PostActionResponse delete(@AuthenticationPrincipal Long adminId, @PathVariable Long postId) {
        return adminService.delete(adminId, postId);
    }

    @Operation(summary = "회원 목록", description = "q: 닉네임 · 이메일 일부, role: USER | ADMIN | WITHDRAWN (비우면 전체), suspended=true 면 정지 중인 회원만, 최근 가입 순")
    @GetMapping("/members")
    public PageResponse<MemberRow> members(@AuthenticationPrincipal Long adminId,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(required = false) Role role,
                                           @RequestParam(defaultValue = "false") boolean suspended,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return adminService.members(adminId, q, role, suspended, page, size);
    }

    @Operation(summary = "이용 정지", description = "days: 1~3650 (비우면 영구), reason: 사유(필수, 200자). 바로 모든 기기에서 로그아웃. 나 · 관리자 · 탈퇴 회원은 불가")
    @PostMapping("/members/{memberId}/suspension")
    public MemberRow suspend(@AuthenticationPrincipal Long adminId, @PathVariable Long memberId,
                             @Valid @RequestBody SuspendRequest req) {
        return adminService.suspend(adminId, memberId, req.days(), req.reason());
    }

    @Operation(summary = "이용 정지 해제")
    @DeleteMapping("/members/{memberId}/suspension")
    public MemberRow unsuspend(@AuthenticationPrincipal Long adminId, @PathVariable Long memberId) {
        return adminService.unsuspend(adminId, memberId);
    }

    @Operation(summary = "권한 바꾸기", description = "USER ↔ ADMIN. 내 권한 · 탈퇴 회원은 불가. 그 회원이 다음에 토큰을 받을 때(최대 30분, 새로고침하면 바로) 반영")
    @PatchMapping("/members/{memberId}/role")
    public MemberRow changeRole(@AuthenticationPrincipal Long adminId, @PathVariable Long memberId,
                                @Valid @RequestBody RoleRequest req) {
        return adminService.changeRole(adminId, memberId, req.role());
    }
}
