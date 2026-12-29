package Eojinn.FC1878.badge;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 회원이 산 뱃지 (한 뱃지는 한 번만) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_member_badge", columnNames = {"member_id", "badge"}))
public class MemberBadge extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Badge badge;

    /** 산 때의 가격 */
    @Column(nullable = false)
    private int price;

    public static MemberBadge of(Member member, Badge badge) {
        MemberBadge mb = new MemberBadge();
        mb.member = member;
        mb.badge = badge;
        mb.price = badge.price();
        return mb;
    }
}
