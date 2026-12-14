package Eojinn.FC1878.member.email;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 메일로 보낸 일회용 링크 토큰. 원문은 메일에만 있고, 여기에는 SHA-256 해시만 저장 (DB 가 새도 링크를 못 만듦) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailToken extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private EmailTokenPurpose purpose;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    /** 쓴 시각 (또는 새 링크로 대체된 시각). 값이 있으면 다시 못 씀 */
    private LocalDateTime usedAt;

    /** 새 토큰 */
    public static EmailToken of(Member member, EmailTokenPurpose purpose, String tokenHash, LocalDateTime expiresAt) {
        EmailToken t = new EmailToken();
        t.member = member;
        t.purpose = purpose;
        t.tokenHash = tokenHash;
        t.expiresAt = expiresAt;
        return t;
    }

    /** 아직 쓸 수 있는지 (안 썼고, 기한이 안 지났고) */
    public boolean usable(LocalDateTime now) {
        return usedAt == null && now.isBefore(expiresAt);
    }

    /** 다 쓴 것으로 표시 */
    public void markUsed(LocalDateTime now) {
        if (usedAt == null) usedAt = now;
    }
}
