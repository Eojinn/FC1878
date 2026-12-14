package Eojinn.FC1878.admin;

import Eojinn.FC1878.admin.AdminDtos.*;
import Eojinn.FC1878.community.post.Post;
import Eojinn.FC1878.community.post.PostReportRepository;
import Eojinn.FC1878.community.post.PostReportRepository.ReasonCount;
import Eojinn.FC1878.community.post.PostRepository;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.Role;
import Eojinn.FC1878.member.SuspensionGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 관리자: 대시보드 숫자, 신고 처리(가리기 · 그대로 두기 · 삭제), 회원 목록 · 권한 · 이용 정지.
 * 요청한 사람이 지금 DB 에서도 관리자인지 매번 확인 (권한을 뺏긴 사람의 토큰이 만료 전이어도 막힘)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    /** 신고 글 목록 필터: 처리 대기 / 가려진 글 / 전체 */
    public enum ReportFilter { PENDING, BLINDED, ALL }

    static final int MAX_PAGE_SIZE = 50;

    private final MemberRepository memberRepository;
    private final PostRepository postRepository;
    private final PostReportRepository reportRepository;
    private final SuspensionGuard suspensionGuard;

    /** 대시보드 숫자 모으기 */
    public Stats stats(Long adminId) {
        requireAdmin(adminId);
        LocalDateTime today = LocalDate.now(TimeUtil.KST).atStartOfDay();
        return new Stats(
                memberRepository.countByRoleNot(Role.WITHDRAWN),
                memberRepository.countByRoleNotAndCreatedAtGreaterThanEqual(Role.WITHDRAWN, today),
                memberRepository.countByRole(Role.ADMIN),
                postRepository.countByDeletedFalse(),
                postRepository.countByDeletedFalseAndCreatedAtGreaterThanEqual(today),
                postRepository.countPendingReports(),
                postRepository.countByDeletedFalseAndBlindedTrue(),
                memberRepository.countBySuspendedUntilAfter(LocalDateTime.now()));
    }

    // ===== 신고 =====

    /** 신고 들어온 글 목록 (필터별) */
    public PageResponse<ReportedPost> reportedPosts(Long adminId, ReportFilter filter, int page, int size) {
        requireAdmin(adminId);
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampSize(size));
        Page<Post> posts = switch (filter == null ? ReportFilter.PENDING : filter) {
            case PENDING -> postRepository.findPendingReports(pageable);
            case BLINDED -> postRepository.findBlinded(pageable);
            case ALL -> postRepository.findReported(pageable);
        };
        Map<Long, List<ReasonCount>> byPost = posts.isEmpty() ? Map.of()
                : reportRepository.countReasons(posts.map(Post::getId).getContent()).stream()
                .collect(Collectors.groupingBy(ReasonCount::getPostId));
        return PageResponse.from(posts.map(p -> {
            List<ReasonCount> rows = byPost.getOrDefault(p.getId(), List.of());
            List<ReasonStat> reasons = rows.stream()
                    .sorted(Comparator.comparingLong(ReasonCount::getCount).reversed()
                            .thenComparing(r -> r.getReason().ordinal()))
                    .map(r -> new ReasonStat(r.getReason(), r.getCount()))
                    .toList();
            LocalDateTime last = rows.stream().map(ReasonCount::getLastAt).filter(Objects::nonNull)
                    .max(Comparator.naturalOrder()).orElse(null);
            return ReportedPost.of(p, reasons, last);
        }));
    }

    /** 한 글에 들어온 신고 목록 (최근 순) */
    public List<ReportItem> reportsOf(Long adminId, Long postId) {
        requireAdmin(adminId);
        return reportRepository.findByPostIdOrderByIdDesc(postId).stream().map(ReportItem::from).toList();
    }

    /** 가리기: 목록에서 빼고 글쓴이 · 관리자만 열람 */
    @Transactional
    public PostActionResponse blind(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = livePost(postId);
        post.blindByAdmin();
        return PostActionResponse.from(post);
    }

    /** 문제없음: 가림 해제, 지금까지 신고는 처리한 것으로 */
    @Transactional
    public PostActionResponse keep(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = livePost(postId);
        post.keepByAdmin();
        return PostActionResponse.from(post);
    }

    /** 삭제 (글쓴이가 지운 것과 같이 목록 · 상세에서 사라짐) */
    @Transactional
    public PostActionResponse delete(Long adminId, Long postId) {
        requireAdmin(adminId);
        Post post = livePost(postId);
        post.deleteByAdmin();
        return PostActionResponse.from(post);
    }

    // ===== 회원 =====

    /** 회원 목록 (닉네임 · 이메일 검색, 권한 필터, 정지 중인 회원만, 최근 가입 순) */
    public PageResponse<MemberRow> members(Long adminId, String q, Role role, boolean suspendedOnly, int page, int size) {
        requireAdmin(adminId);
        String keyword = q == null || q.isBlank() ? null : q.trim();
        Page<Member> members = memberRepository.search(keyword, role, suspendedOnly ? LocalDateTime.now() : null,
                PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by(Sort.Direction.DESC, "id")));
        Map<Long, Long> postCounts = members.isEmpty() ? Map.of()
                : postRepository.countByAuthors(members.map(Member::getId).getContent()).stream()
                .collect(Collectors.toMap(PostRepository.AuthorCount::getMemberId, PostRepository.AuthorCount::getCount));
        return PageResponse.from(members.map(m -> MemberRow.of(m, postCounts.getOrDefault(m.getId(), 0L))));
    }

    /** 권한 바꾸기 (USER ↔ ADMIN). 내 권한 · 탈퇴 회원은 불가. 바뀐 권한은 그 회원이 다음에 토큰을 받을 때(최대 30분) 반영 */
    @Transactional
    public MemberRow changeRole(Long adminId, Long memberId, Role role) {
        requireAdmin(adminId);
        if (role != Role.USER && role != Role.ADMIN) throw new BusinessException(ErrorCode.INVALID_ROLE);
        if (Objects.equals(adminId, memberId)) throw new BusinessException(ErrorCode.CANNOT_CHANGE_OWN_ROLE);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.isWithdrawn()) throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        member.changeRole(role);
        return MemberRow.of(member, postCount(memberId));
    }

    /**
     * 이용 정지: days 일 뒤까지 (비우면 영구). 나 자신 · 관리자 · 탈퇴 회원은 불가.
     * 바로 모든 기기에서 로그아웃되고, 기한이 지나면 저절로 풀림. 이미 정지 중이면 새 기한 · 사유로 바꿈
     */
    @Transactional
    public MemberRow suspend(Long adminId, Long memberId, Integer days, String reason) {
        requireAdmin(adminId);
        Member member = targetMember(adminId, memberId);
        if (member.isAdmin()) throw new BusinessException(ErrorCode.CANNOT_SUSPEND);
        LocalDateTime until = days == null ? Member.PERMANENT : LocalDateTime.now().plusDays(days);
        member.suspend(until, reason == null ? null : reason.strip());
        suspensionGuard.kickOut(memberId);
        return MemberRow.of(member, postCount(memberId));
    }

    /** 이용 정지 해제 */
    @Transactional
    public MemberRow unsuspend(Long adminId, Long memberId) {
        requireAdmin(adminId);
        Member member = targetMember(adminId, memberId);
        member.unsuspend();
        suspensionGuard.release(memberId);
        return MemberRow.of(member, postCount(memberId));
    }

    // ===== 공통 =====

    /** 관리 대상 회원 (나 자신 · 탈퇴 회원은 불가) */
    private Member targetMember(Long adminId, Long memberId) {
        if (Objects.equals(adminId, memberId)) throw new BusinessException(ErrorCode.CANNOT_SUSPEND);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.isWithdrawn()) throw new BusinessException(ErrorCode.WITHDRAWN_MEMBER);
        return member;
    }

    /** 이 회원이 쓴 글 수 */
    private long postCount(Long memberId) {
        return postRepository.countByAuthors(List.of(memberId)).stream()
                .findFirst().map(PostRepository.AuthorCount::getCount).orElse(0L);
    }

    /** 관리자가 아니면 오류 */
    private void requireAdmin(Long adminId) {
        boolean admin = adminId != null && memberRepository.findById(adminId).map(Member::isAdmin).orElse(false);
        if (!admin) throw new BusinessException(ErrorCode.ADMIN_ONLY);
    }

    /** 삭제되지 않은 글 찾기 (없으면 오류) */
    private Post livePost(Long postId) {
        return postRepository.findByIdAndDeletedFalse(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    /** 한 페이지 크기를 1~50 사이로 맞춤 */
    private static int clampSize(int size) {
        return Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    }
}
