package Eojinn.FC1878.community.post;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 게시글 신고 (회원 · 글 한 쌍에 하나) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_post_report", columnNames = {"post_id", "member_id"}))
public class PostReport extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id")
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private ReportReason reason;

    @Column(length = 300)
    private String detail;

    /** 신고 한 건 만들기 (어느 글, 누가, 사유, 자세한 내용) */
    public static PostReport of(Post post, Member member, ReportReason reason, String detail) {
        PostReport r = new PostReport();
        r.post = post;
        r.member = member;
        r.reason = reason;
        r.detail = detail;
        return r;
    }
}
