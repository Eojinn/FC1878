package Eojinn.FC1878.tactic;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 회원이 저장한 전술판 (판 전체를 JSON 으로). 공유 코드로 누구나 읽기 전용으로 볼 수 있음 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TacticBoard extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(nullable = false, length = 100)
    private String title;

    /** 판 전체 JSON (@Lob 없이 MEDIUMTEXT: 기존 TEXT 칼럼들과 같은 방식이라 스키마 검증을 통과) */
    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String data;

    @Column(nullable = false, unique = true, length = 12)
    private String shareCode;

    public static TacticBoard of(Member member, String title, String data, String shareCode) {
        TacticBoard b = new TacticBoard();
        b.member = member;
        b.title = title;
        b.data = data;
        b.shareCode = shareCode;
        return b;
    }

    public void update(String title, String data) {
        this.title = title;
        this.data = data;
    }

    public boolean isOwnedBy(Long memberId) {
        return member.getId().equals(memberId);
    }
}
