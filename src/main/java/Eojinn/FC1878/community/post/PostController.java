package Eojinn.FC1878.community.post;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.community.post.PostDtos.*;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.member.email.EmailAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 게시판 API (목록 · 상세는 누구나, 쓰기 · 수정 · 삭제 · 좋아요 · 신고는 로그인 필요) */
@Tag(name = "커뮤니티 · 게시글")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final EmailAuthService emailAuthService;

    @Operation(summary = "게시글 목록", description = """
            sort=latest(최신순) | popular(인기순: 최근 days 일 동안 쓴 글을 좋아요 x3 + 댓글 x2 + 조회수 x0.1 점수 순, days=0 이면 전체 기간).
            fallback=true 면 그 기간에 글이 없을 때 전체 기간 인기글을 대신 보여 줌.
            teamId · playerId 를 주면 그 팀 · 선수를 태그한 글만 최신순으로.""")
    @GetMapping
    public PageResponse<PostSummaryResponse> list(@RequestParam(required = false) PostCategory category,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "latest") String sort,
                                                  @RequestParam(defaultValue = "7") int days,
                                                  @RequestParam(defaultValue = "false") boolean fallback,
                                                  @RequestParam(required = false) Long teamId,
                                                  @RequestParam(required = false) Long playerId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        // teamId · playerId 가 있으면 그 팀 · 선수를 태그한 글만 (최신순)
        if (teamId != null) return postService.listByTag(TagType.TEAM, teamId, page, size);
        if (playerId != null) return postService.listByTag(TagType.PLAYER, playerId, page, size);
        return postService.list(category, keyword, sort, days, fallback, page, size);
    }

    /** 로그인했으면 liked(내가 좋아요 눌렀는지)도 채워짐 */
    @GetMapping("/{id}")
    public PostDetailResponse read(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        return postService.read(id, memberId);
    }

    @Operation(summary = "좋아요", description = "이미 눌렀으면 그대로. 내 글에는 누를 수 없음")
    @PostMapping("/{id}/like")
    public LikeResponse like(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        return postService.like(memberId, id);
    }

    @Operation(summary = "신고", description = """
            사유: SPAM(광고 · 도배) · ABUSE(욕설 · 비하) · ADULT(음란물) · ILLEGAL(불법 정보) · PRIVACY(개인정보 노출) · ETC(기타, detail 필수).
            한 글에 한 번, 내 글은 불가. 신고가 쌓이면(기본 5건) 글이 가려짐""")
    @PostMapping("/{id}/report")
    public ReportResponse report(@AuthenticationPrincipal Long memberId, @PathVariable Long id,
                                 @Valid @RequestBody ReportRequest req) {
        return postService.report(memberId, id, req);
    }

    @Operation(summary = "좋아요 취소")
    @DeleteMapping("/{id}/like")
    public LikeResponse unlike(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        return postService.unlike(memberId, id);
    }

    /** 글쓰기. 새 글 id 를 돌려줌 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(@AuthenticationPrincipal Long memberId, @Valid @RequestBody PostRequest req) {
        emailAuthService.requireVerified(memberId); // 이메일 인증을 해야 글쓰기 가능 (설정으로 끌 수 있음)
        return Map.of("id", postService.create(memberId, req));
    }

    /** 글 수정 (내 글만) */
    @PutMapping("/{id}")
    public PostDetailResponse update(@AuthenticationPrincipal Long memberId, @PathVariable Long id,
                                     @Valid @RequestBody PostRequest req) {
        return postService.update(memberId, id, req);
    }

    /** 글 삭제 (내 글만) */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long memberId, @PathVariable Long id) {
        postService.delete(memberId, id);
    }
}
