package Eojinn.FC1878.community.post;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/*
 * DynamicUpdate: 바뀐 칸만 UPDATE. 좋아요 · 댓글 · 신고 수는 DB 에서 바로 더하는데(PostRepository),
 * 글을 고치거나 관리자가 가릴 때 전체 칸을 덮어쓰면 그 사이 늘어난 숫자가 사라질 수 있어서
 */
@org.hibernate.annotations.DynamicUpdate
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private PostCategory category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private int viewCount;

    @Column(nullable = false)
    private boolean deleted;

    /** 좋아요 수 (post_like 개수와 같게 PostRepository.addLikeCount 로만 바꿈) */
    @Column(nullable = false)
    private int likeCount;

    /** 댓글 수 (댓글을 쓰거나 지울 때 PostRepository.addCommentCount 로 바꿈) */
    @Column(nullable = false)
    private int commentCount;

    /** 신고 수와 가림 여부 (신고가 기준 이상 쌓이면 목록에서 빠지고 글쓴이 · 관리자만 볼 수 있음) */
    @Column(nullable = false)
    private int reportCount;

    @Column(nullable = false)
    private boolean blinded;

    /** 관리자가 마지막으로 확인했을 때의 신고 수. reportCount 가 이보다 크면 처리 대기 */
    @Column(nullable = false)
    private int reportReviewedCount;

    /** 붙인 전술판 공유 코드 (없으면 null) → 상세에서 전술판을 그대로 보여 줌 */
    @Column(length = 12)
    private String tacticCode;

    /** 첨부 이미지 (순서대로, 최대 5장) */
    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private List<PostImage> images = new ArrayList<>();

    /** 팀 · 선수 태그 (순서대로, 최대 5개) */
    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private List<PostTag> tags = new ArrayList<>();

    /** 태그 값 (서비스에서 팀 · 선수가 있는지 확인한 뒤 넘김) */
    public record TagValue(TagType type, Long refId, String name) {
    }

    /** 새 글 만들기 */
    public static Post create(Member author, PostCategory category, String title, String content) {
        Post p = new Post();
        p.author = author;
        p.category = category;
        p.title = title;
        p.content = content;
        return p;
    }

    /** 글 고치기 (카테고리 · 제목 · 내용) */
    public void edit(PostCategory category, String title, String content) {
        this.category = category;
        this.title = title;
        this.content = content;
    }

    /** 샘플 데이터처럼 저장 전에 댓글 수를 맞출 때만 */
    public void increaseCommentCount() {
        this.commentCount++;
    }

    /** 이미지를 통째로 바꾸기 (주소 검증은 서비스에서) */
    public void replaceImages(List<String> urls) {
        this.images.clear();
        for (int i = 0; i < urls.size(); i++) this.images.add(PostImage.of(this, urls.get(i), i));
    }

    /** 전술판 공유 코드 붙이기 (전술 게시판 글) */
    public void attachTactic(String code) {
        this.tacticCode = code;
    }

    /** 태그를 통째로 바꾸기 */
    public void replaceTags(List<TagValue> values) {
        this.tags.clear();
        for (int i = 0; i < values.size(); i++) {
            TagValue v = values.get(i);
            this.tags.add(PostTag.of(this, v.type(), v.refId(), v.name(), i));
        }
    }

    /** 첨부 이미지 주소들 (순서대로) */
    public List<String> imageUrls() {
        return images.stream().map(PostImage::getUrl).toList();
    }

    /** 조회수 +1 */
    public void increaseView() {
        this.viewCount++;
    }

    /** 글 삭제 (실제로 지우지 않고 삭제 표시만 함) */
    public void delete() {
        this.deleted = true;
    }

    /** 관리자 확인 뒤 새로 들어온 신고 수 */
    public int pendingReportCount() {
        return Math.max(0, reportCount - reportReviewedCount);
    }

    /** 관리자: 가리기 (지금까지 신고는 확인한 것으로) */
    public void blindByAdmin() {
        this.blinded = true;
        this.reportReviewedCount = reportCount;
    }

    /** 관리자: 문제없음 → 가림 해제 (지금까지 신고는 확인한 것으로, 새 신고가 기준만큼 쌓이면 다시 가려짐) */
    public void keepByAdmin() {
        this.blinded = false;
        this.reportReviewedCount = reportCount;
    }

    /** 관리자: 삭제 (신고도 처리한 것으로) */
    public void deleteByAdmin() {
        this.deleted = true;
        this.reportReviewedCount = reportCount;
    }

    /** 이 회원이 쓴 글인지 */
    public boolean isWrittenBy(Long memberId) {
        return author.getId().equals(memberId);
    }
}
