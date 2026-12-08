package Eojinn.FC1878.community.post;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 게시글 좋아요 (회원 · 글 한 쌍에 하나) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_post_like", columnNames = {"post_id", "member_id"}))
public class PostLike extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    /** "이 회원이 이 글에 좋아요를 눌렀다" 기록 만들기 */
    public static PostLike of(Post post, Member member) {
        PostLike l = new PostLike();
        l.post = post;
        l.member = member;
        return l;
    }
}
