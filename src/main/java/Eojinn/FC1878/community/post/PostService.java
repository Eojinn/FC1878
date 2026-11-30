package Eojinn.FC1878.community.post;

import Eojinn.FC1878.community.post.PostDtos.*;
import Eojinn.FC1878.global.common.PageResponse;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final PostLikeRepository likeRepository;
    private final MemberService memberService;

    @Transactional(readOnly = true)
    public PageResponse<PostSummaryResponse> list(PostCategory category, String keyword, String sort, int page, int size) {
        // 인기순: 좋아요 많은 순 → 조회수 → 최신
        Sort order = "popular".equals(sort)
                ? Sort.by(Sort.Order.desc("likeCount"), Sort.Order.desc("viewCount"), Sort.Order.desc("id"))
                : Sort.by(Sort.Direction.DESC, "id");
        PageRequest pageable = PageRequest.of(page, Math.min(size, 50), order);
        Page<Post> posts;
        if (keyword != null && !keyword.isBlank()) {
            posts = postRepository.findByTitleContainingAndDeletedFalse(keyword.trim(), pageable);
        } else if (category != null) {
            posts = postRepository.findByCategoryAndDeletedFalse(category, pageable);
        } else {
            posts = postRepository.findByDeletedFalse(pageable);
        }
        return PageResponse.from(posts.map(PostSummaryResponse::from));
    }

    @Transactional
    public PostDetailResponse read(Long id, Long memberIdOrNull) {
        Post post = getPost(id);
        post.increaseView();
        return PostDetailResponse.from(post, liked(id, memberIdOrNull));
    }

    @Transactional
    public Long create(Long memberId, PostRequest req) {
        Post post = Post.create(memberService.getMember(memberId), req.category(), req.title(), req.content());
        return postRepository.save(post).getId();
    }

    @Transactional
    public PostDetailResponse update(Long memberId, Long id, PostRequest req) {
        Post post = getOwnedPost(memberId, id);
        post.edit(req.category(), req.title(), req.content());
        return PostDetailResponse.from(post, liked(id, memberId));
    }

    @Transactional
    public void delete(Long memberId, Long id) {
        getOwnedPost(memberId, id).delete();
    }

    /** 좋아요 (이미 눌렀으면 그대로). 내 글에는 못 누름 */
    @Transactional
    public LikeResponse like(Long memberId, Long postId) {
        Post post = getPost(postId);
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

    private LikeResponse likeResult(Long postId, boolean liked) {
        int count = postRepository.findById(postId).map(Post::getLikeCount).orElse(0);
        return new LikeResponse(postId, liked, count);
    }

    private boolean liked(Long postId, Long memberIdOrNull) {
        return memberIdOrNull != null && likeRepository.existsByPostIdAndMemberId(postId, memberIdOrNull);
    }

    Post getPost(Long id) {
        return postRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    private Post getOwnedPost(Long memberId, Long id) {
        Post post = getPost(id);
        if (!post.isWrittenBy(memberId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return post;
    }
}
