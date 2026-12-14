package Eojinn.FC1878.member.email;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

/** 메일 링크 토큰 저장소 */
public interface EmailTokenRepository extends JpaRepository<EmailToken, Long> {

    /** 해시로 토큰 찾기 */
    Optional<EmailToken> findByTokenHash(String tokenHash);

    /** 이 회원 · 쓰임새의 아직 안 쓴 토큰을 모두 못 쓰게 (새 링크를 보내면 예전 링크는 무효) */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update EmailToken t set t.usedAt = :now, t.updatedAt = :now "
            + "where t.member.id = :memberId and t.purpose = :purpose and t.usedAt is null")
    int invalidateAll(@Param("memberId") Long memberId, @Param("purpose") EmailTokenPurpose purpose,
                      @Param("now") LocalDateTime now);

    /** 기한이 하루 넘게 지난 토큰 정리 */
    @Modifying
    @Query("delete from EmailToken t where t.expiresAt < :before")
    int deleteExpired(@Param("before") LocalDateTime before);
}
