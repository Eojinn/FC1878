package Eojinn.FC1878.community.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import Eojinn.FC1878.badge.BadgeTag;
import java.time.LocalDateTime;
import java.util.List;

/** 게시글 요청 · 응답 형식 모음 */
public final class PostDtos {
    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private PostDtos() {
    }

    /**
     * imageUrls: POST /api/uploads/images 로 받은 주소들 (순서대로, 최대 5장, 생략하면 이미지 없음)
     * tacticCode: 붙일 전술판 공유 코드 (POST /api/tactics 응답의 shareCode, 생략하면 없음)
     */
    public record PostRequest(@NotNull PostCategory category,
                              @NotBlank @Size(max = 200) String title,
                              @NotBlank @Size(max = 20000) String content,
                              @Size(max = 5, message = "이미지는 5장까지 올릴 수 있어요.") List<String> imageUrls,
                              @Size(max = 5, message = "태그는 5개까지 달 수 있어요.") List<TagRequest> tags,
                              @Size(max = 12) String tacticCode) {
    }

    /** 태그 요청: TEAM 이면 팀 id, PLAYER 면 선수 id (선수 페이지가 있는 선수만) */
    public record TagRequest(TagType type, Long id) {
    }

    /** 태그 응답: link 는 팀 · 선수 페이지 */
    public record TagResponse(String type, Long id, String name, String link) {
        /** 글의 태그들을 응답으로 바꿈 (팀은 /teams/id, 선수는 /players/id 링크 포함) */
        static List<TagResponse> of(Post p) {
            return p.getTags().stream().map(t -> new TagResponse(t.getType().name(), t.getRefId(), t.getName(),
                    (t.getType() == TagType.TEAM ? "/teams/" : "/players/") + t.getRefId())).toList();
        }
    }

    /** hot: 반응이 많은 글 (좋아요가 app.community.hot-like-count 이상) → 목록에 "인기" 배지 */
    public record PostSummaryResponse(Long id, String category, String title, String authorNickname,
                                      BadgeTag authorBadge, int viewCount, int likeCount, int commentCount, boolean hot,
                                      String thumbnail, int imageCount, List<TagResponse> tags, boolean hasTactic,
                                      LocalDateTime createdAt) {
        /** thumbnail: 첫 번째 이미지 주소 (없으면 null) */
        public static PostSummaryResponse from(Post p, int hotLikeCount) {
            List<String> images = p.imageUrls();
            return new PostSummaryResponse(p.getId(), p.getCategory().name(), p.getTitle(),
                    p.getAuthor().getNickname(), BadgeTag.of(p.getAuthor().getBadge()),
                    p.getViewCount(), p.getLikeCount(), p.getCommentCount(),
                    p.getLikeCount() >= hotLikeCount, images.isEmpty() ? null : images.get(0), images.size(),
                    TagResponse.of(p), p.getTacticCode() != null, p.getCreatedAt());
        }
    }

    /**
     * liked · reported: 지금 로그인한 회원이 좋아요 · 신고를 했는지 (로그인 안 했으면 false)
     * blinded: 신고가 쌓여 가려진 글 (글쓴이 · 관리자에게만 이 값이 true 로 내려감)
     */
    public record PostDetailResponse(Long id, String category, String title, String content,
                                     Long authorId, String authorNickname, BadgeTag authorBadge, int viewCount, int likeCount, boolean liked,
                                     int commentCount, boolean reported, boolean blinded, List<String> images,
                                     List<TagResponse> tags, String tacticCode, LocalDateTime createdAt, LocalDateTime updatedAt) {
        /** 글 상세 응답 만들기 (내가 좋아요 · 신고했는지 포함) */
        public static PostDetailResponse from(Post p, boolean liked, boolean reported) {
            return new PostDetailResponse(p.getId(), p.getCategory().name(), p.getTitle(), p.getContent(),
                    p.getAuthor().getId(), p.getAuthor().getNickname(), BadgeTag.of(p.getAuthor().getBadge()), p.getViewCount(), p.getLikeCount(), liked,
                    p.getCommentCount(), reported, p.isBlinded(), p.imageUrls(), TagResponse.of(p),
                    p.getTacticCode(), p.getCreatedAt(), p.getUpdatedAt());
        }

        /** 이번 조회를 더한 조회수로 */
        public PostDetailResponse viewedOnce() {
            return new PostDetailResponse(id, category, title, content, authorId, authorNickname, authorBadge, viewCount + 1,
                    likeCount, liked, commentCount, reported, blinded, images, tags, tacticCode, createdAt, updatedAt);
        }
    }

    /** 신고: 사유는 필수, 기타(ETC)면 detail 도 필수 */
    public record ReportRequest(@NotNull ReportReason reason, @Size(max = 300) String detail) {
    }

    /** blinded: 이번 신고로 글이 가려졌는지 */
    public record ReportResponse(Long postId, boolean reported, boolean blinded) {
    }

    /** 좋아요 누른 뒤 결과 */
    public record LikeResponse(Long postId, boolean liked, int likeCount) {
    }
}
