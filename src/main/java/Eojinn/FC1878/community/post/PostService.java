package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.*;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.member.Role;
import Eojinn.FC1878.tactic.TacticBoardService;
import Eojinn.FC1878.upload.ImageStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 게시글 목록 · 상세 · 작성 · 수정 · 삭제, 좋아요, 신고 처리 */
@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository likeRepository;
    private final PostReportRepository reportRepository;
    private final MemberService memberService;
    private final ImageStorage imageStorage;
    private final PostTagResolver tagResolver;
    private final TacticBoardService tacticBoardService;

    static final int MAX_IMAGES = 5;

    /** 신고가 이 수만큼 쌓이면 글을 가림 */
    @Value("${app.community.blind-report-count:5}")
    private int blindReportCount;

    /** 좋아요가 이 수 이상이면 목록에 "인기" 배지 */
    @Value("${app.community.hot-like-count:5}")
    private int hotLikeCount;

    /**
     * 게시글 목록.
     * sort=popular: 최근 days 일(0 이면 전체 기간) 글을 인기 점수(좋아요 x3 + 댓글 x2 + 조회수 x0.1) 순으로.
     * fallback=true 면 그 기간에 글이 하나도 없을 때 전체 기간으로 다시 찾음 (홈 사이드바처럼 비어 있으면 어색한 곳).
     */
    /** 이 팀 · 선수를 태그한 글 (팀 · 선수 페이지의 "커뮤니티 이야기", 커뮤니티 태그 필터) */
    @Transactional(readOnly = true)
    public PageResponse<PostSummaryResponse> listByTag(TagType type, Long refId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 50)),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.from(postRepository.findByTag(type, refId, pageable).map(this::summary));
    }

    /** 글 목록: 카테고리 · 검색어 · 정렬(최신 / 인기) · 기간으로 조회. fallback 이면 인기글이 없을 때 기간을 넓혀서 다시 찾음 */
    @Transactional(readOnly = true)
    public PageResponse<PostSummaryResponse> list(PostCategory category, String keyword, String sort, int days,
                                                  boolean fallback, int page, int size) {
        boolean popular = "popular".equals(sort);
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        int limit = Math.max(1, Math.min(size, 50));
        if (popular && !hasKeyword) {
            LocalDateTime from = days > 0 ? LocalDateTime.now().minusDays(days) : null;
            Page<Post> posts = postRepository.findPopular(from, category, PageRequest.of(Math.max(page, 0), limit));
            if (fallback && from != null && page == 0 && posts.isEmpty()) {
                posts = postRepository.findPopular(null, category, PageRequest.of(0, limit));
            }
            return PageResponse.from(posts.map(this::summary));
        }
        // 검색 결과의 인기순은 좋아요 → 조회수 순 (기간 없이)
        Sort order = popular
                ? Sort.by(Sort.Order.desc("likeCount"), Sort.Order.desc("viewCount"), Sort.Order.desc("id"))
                : Sort.by(Sort.Direction.DESC, "id");
        PageRequest pageable = PageRequest.of(Math.max(page, 0), limit, order);
        Page<Post> posts;
        if (hasKeyword) {
            posts = postRepository.findByTitleContainingAndDeletedFalseAndBlindedFalse(keyword.trim(), pageable);
        } else if (category != null) {
            posts = postRepository.findByCategoryAndDeletedFalseAndBlindedFalse(category, pageable);
        } else {
            posts = postRepository.findByDeletedFalseAndBlindedFalse(pageable);
        }
        return PageResponse.from(posts.map(this::summary));
    }

    /** 목록용 요약으로 바꿈 ("인기" 배지 기준 좋아요 수 포함) */
    private PostSummaryResponse summary(Post p) {
        return PostSummaryResponse.from(p, hotLikeCount);
    }

    /** 가려진 글은 글쓴이 · 관리자만 볼 수 있음 */
    @Transactional
    public PostDetailResponse read(Long id, Long memberIdOrNull) {
        Post post = getVisiblePost(id, memberIdOrNull);
        // 엔티티의 조회수를 올리면 글 전체가 다시 저장되면서 수정 시각이 바뀌고,
        // 그 사이 다른 요청이 올린 좋아요 · 신고 수를 덮어쓸 수 있어서 DB 에서 바로 +1
        PostDetailResponse res = detail(post, memberIdOrNull);
        postRepository.addViewCount(id);
        return res.viewedOnce();
    }

    /** 글쓰기: 이미지 주소 확인, 태그 이름 찾기, 전술판 코드 연결 후 저장 */
    @Transactional
    public Long create(Long memberId, PostRequest req) {
        Post post = Post.create(memberService.getMember(memberId), req.category(), req.title(), req.content());
        post.replaceImages(checkedImages(req.imageUrls()));
        post.replaceTags(tagResolver.resolve(req.tags()));
        post.attachTactic(checkedTactic(req.tacticCode()));
        return postRepository.save(post).getId();
    }

    /** 글 수정 (내 글만): 내용 · 이미지 · 태그를 통째로 바꿈 */
    @Transactional
    public PostDetailResponse update(Long memberId, Long id, PostRequest req) {
        Post post = getOwnedPost(memberId, id);
        post.edit(req.category(), req.title(), req.content());
        post.replaceImages(checkedImages(req.imageUrls()));
        post.replaceTags(tagResolver.resolve(req.tags()));
        post.attachTactic(checkedTactic(req.tacticCode()));
        return detail(post, memberId);
    }

    /** 글 삭제 (내 글만) */
    @Transactional
    public void delete(Long memberId, Long id) {
        getOwnedPost(memberId, id).delete();
    }

    /** 좋아요 (이미 눌렀으면 그대로). 내 글에는 못 누름 */
    @Transactional
    public LikeResponse like(Long memberId, Long postId) {
        Post post = getVisiblePost(postId, memberId);
        if (post.isWrittenBy(memberId)) throw new BusinessException(ErrorCode.CANNOT_LIKE_OWN_POST);
        if (!likeRepository.existsByPostIdAndMemberId(postId, memberId)) {
            likeRepository.save(PostLike.of(post, memberService.getMember(memberId)));
            postRepository.addLikeCount(postId, 1);
        }
        return likeResult(postId, true);
    }

    /** 좋아요 취소 (안 눌렀으면 그대로) */
    @Transactional
    public LikeResponse unlike(Long memberId, Long postId) {
        getPost(postId);
        if (likeRepository.deleteByPostAndMember(postId, memberId) > 0) {
            postRepository.addLikeCount(postId, -1);
        }
        return likeResult(postId, false);
    }

    /** 좋아요 처리 뒤 응답 (지금 좋아요 수 포함) */
    private LikeResponse likeResult(Long postId, boolean liked) {
        int count = postRepository.findById(postId).map(Post::getLikeCount).orElse(0);
        return new LikeResponse(postId, liked, count);
    }

    /**
     * 신고 (한 사람이 한 글에 한 번). 내 글은 신고 못 함, 기타(ETC)는 내용 필수.
     * 신고가 blind-report-count 건 쌓이면 가려짐 (목록에서 빠지고 글쓴이 · 관리자만 열람)
     */
    @Transactional
    public ReportResponse report(Long memberId, Long postId, ReportRequest req) {
        Post post = getVisiblePost(postId, memberId);
        if (post.isWrittenBy(memberId)) throw new BusinessException(ErrorCode.CANNOT_REPORT_OWN_POST);
        String detail = req.detail() == null ? null : req.detail().strip();
        if (req.reason() == ReportReason.ETC && (detail == null || detail.isEmpty())) {
            throw new BusinessException(ErrorCode.REPORT_DETAIL_REQUIRED);
        }
        if (reportRepository.existsByPostIdAndMemberId(postId, memberId)) {
            throw new BusinessException(ErrorCode.ALREADY_REPORTED);
        }
        reportRepository.save(PostReport.of(post, memberService.getMember(memberId), req.reason(),
                detail == null || detail.isEmpty() ? null : detail));
        postRepository.addReport(postId, blindReportCount);
        boolean blinded = postRepository.findById(postId).map(Post::isBlinded).orElse(false);
        return new ReportResponse(postId, true, blinded);
    }

    /** 붙일 전술판이 실제로 있는지 (빈 값이면 붙이지 않음) */
    private String checkedTactic(String code) {
        if (code == null || code.isBlank()) return null;
        if (!tacticBoardService.exists(code.strip())) throw new BusinessException(ErrorCode.TACTIC_NOT_FOUND);
        return code.strip();
    }

    /** 우리 서버에 올린 이미지 주소만, 중복 없이, 5장까지 */
    private List<String> checkedImages(List<String> urls) {
        if (urls == null || urls.isEmpty()) return List.of();
        List<String> distinct = urls.stream().distinct().toList();
        if (distinct.size() > MAX_IMAGES) throw new BusinessException(ErrorCode.TOO_MANY_IMAGES);
        for (String url : distinct) {
            if (!imageStorage.isStored(url)) throw new BusinessException(ErrorCode.INVALID_IMAGE);
        }
        return distinct;
    }

    /** 글 상세 응답 만들기 (로그인했으면 내가 좋아요 · 신고했는지 포함) */
    private PostDetailResponse detail(Post post, Long memberIdOrNull) {
        boolean liked = memberIdOrNull != null && likeRepository.existsByPostIdAndMemberId(post.getId(), memberIdOrNull);
        boolean reported = memberIdOrNull != null && reportRepository.existsByPostIdAndMemberId(post.getId(), memberIdOrNull);
        return PostDetailResponse.from(post, liked, reported);
    }

    /** 지워지지 않았고, 가려졌다면 글쓴이 · 관리자만 */
    private Post getVisiblePost(Long id, Long memberIdOrNull) {
        Post post = getPost(id);
        if (post.isBlinded() && !canSeeBlinded(post, memberIdOrNull)) throw new BusinessException(ErrorCode.POST_BLINDED);
        return post;
    }

    /** 가려진 글을 볼 수 있는 사람인지 (글쓴이 또는 관리자) */
    private boolean canSeeBlinded(Post post, Long memberIdOrNull) {
        if (memberIdOrNull == null) return false;
        return post.isWrittenBy(memberIdOrNull) || memberService.getMember(memberIdOrNull).getRole() == Role.ADMIN;
    }

    Post getPost(Long id) {
        return postRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    /** 내 글 찾기 (남의 글이면 오류) */
    private Post getOwnedPost(Long memberId, Long id) {
        Post post = getPost(id);
        if (!post.isWrittenBy(memberId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return post;
    }
}
