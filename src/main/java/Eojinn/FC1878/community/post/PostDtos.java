package Eojinn.FC1878.community.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class PostDtos {
    private PostDtos() {
    }

    public record PostRequest(@NotNull PostCategory category,
                              @NotBlank @Size(max = 200) String title,
                              @NotBlank @Size(max = 20000) String content) {
    }

    /** hot: 반응이 많은 글 (좋아요가 app.community.hot-like-count 이상) → 목록에 "인기" 배지 */
    public record PostSummaryResponse(Long id, String category, String title, String authorNickname,
                                      int viewCount, int likeCount, int commentCount, boolean hot,
                                      LocalDateTime createdAt) {
        public static PostSummaryResponse from(Post p, int hotLikeCount) {
            return new PostSummaryResponse(p.getId(), p.getCategory().name(), p.getTitle(),
                    p.getAuthor().getNickname(), p.getViewCount(), p.getLikeCount(), p.getCommentCount(),
                    p.getLikeCount() >= hotLikeCount, p.getCreatedAt());
        }
    }

    /** liked: 지금 로그인한 회원이 좋아요를 눌렀는지 (로그인 안 했으면 false) */
    public record PostDetailResponse(Long id, String category, String title, String content,
                                     Long authorId, String authorNickname, int viewCount, int likeCount, boolean liked,
                                     int commentCount, LocalDateTime createdAt, LocalDateTime updatedAt) {
        public static PostDetailResponse from(Post p, boolean liked) {
            return new PostDetailResponse(p.getId(), p.getCategory().name(), p.getTitle(), p.getContent(),
                    p.getAuthor().getId(), p.getAuthor().getNickname(), p.getViewCount(), p.getLikeCount(), liked,
                    p.getCommentCount(), p.getCreatedAt(), p.getUpdatedAt());
        }
    }

    /** 좋아요 누른 뒤 결과 */
    public record LikeResponse(Long postId, boolean liked, int likeCount) {
    }
}
