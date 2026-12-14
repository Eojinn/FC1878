package Eojinn.FC1878.member;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.global.security.JwtProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 이용 정지된 회원 막기.
 * - 로그인 · 토큰 갱신 · 소셜 로그인: DB 의 정지 기한을 보고 거절 (사유 · 기한을 알려 줌)
 * - 정지 전에 받아 둔 액세스 토큰(최대 30분): 정지할 때 Redis 에 표시를 남겨 두고, 요청마다 확인해서 비로그인으로 취급
 *   표시는 액세스 토큰 유효 시간만큼만 남김 (그 뒤엔 새 토큰을 못 받으니 필요 없음)
 */
@Slf4j
@Component
public class SuspensionGuard {

    private static final String KEY = "auth:suspended:"; // {회원 id}
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final StringRedisTemplate redis;
    private final RefreshTokenService refreshTokenService;
    private final Duration markTtl;

    public SuspensionGuard(StringRedisTemplate redis, RefreshTokenService refreshTokenService, JwtProperties jwt) {
        this.redis = redis;
        this.refreshTokenService = refreshTokenService;
        this.markTtl = Duration.ofSeconds(jwt.accessTokenValiditySeconds() + 60);
    }

    /** 정지 중이면 로그인 거절 (사유 · 기한 안내) */
    public void checkNotSuspended(Member member, LocalDateTime now) {
        if (member.isSuspended(now)) throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED, message(member));
    }

    /** 정지 안내 문구 */
    public static String message(Member m) {
        String until = m.isPermanentlySuspended() ? "영구 정지" : m.getSuspendedUntil().format(FORMAT) + " 까지";
        String reason = m.getSuspendReason() == null || m.getSuspendReason().isBlank() ? "" : " · 사유: " + m.getSuspendReason();
        return "이용이 정지된 계정이에요. (" + until + reason + ")";
    }

    /** 정지하자마자: 모든 기기 로그아웃 + 이미 받은 액세스 토큰도 막기 */
    public void kickOut(Long memberId) {
        refreshTokenService.revokeAll(memberId, null);
        redis.opsForValue().set(KEY + memberId, "1", markTtl);
    }

    /** 정지 해제: 표시 지우기 (다시 로그인하면 바로 이용 가능) */
    public void release(Long memberId) {
        redis.delete(KEY + memberId);
    }

    /** 이 회원의 토큰을 지금 막아야 하는지 (Redis 가 안 되면 막지 않음: 사이트 전체가 멈추지 않게) */
    public boolean isBlocked(Long memberId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(KEY + memberId));
        } catch (RuntimeException e) {
            log.debug("정지 표시 확인 실패: {}", e.getMessage());
            return false;
        }
    }
}
