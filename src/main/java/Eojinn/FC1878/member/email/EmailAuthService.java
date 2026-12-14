package Eojinn.FC1878.member.email;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.LoginAttemptService;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberDtos;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.PasswordPolicy;
import Eojinn.FC1878.member.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * 이메일 인증 · 비밀번호 재설정.
 * - 메일 링크의 토큰은 32바이트 무작위 값. DB 에는 SHA-256 해시만, 한 번 쓰면 끝, 기한이 있음
 * - 새 링크를 보내면 예전 링크는 무효
 * - "비밀번호를 잊었어요"는 가입 여부와 상관없이 늘 같은 응답 (가입된 이메일인지 알아내지 못하게)
 * - 같은 계정은 resendSeconds 에 한 번, 같은 IP 는 한 시간에 ipMailsPerHour 번까지만 메일 발송
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailAuthService {

    private static final String COOLDOWN = "auth:mail-cooldown:"; // {purpose}:{memberId}
    private static final String IP_COUNT = "auth:mail-ip:";       // {ip}

    private final MemberRepository memberRepository;
    private final EmailTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;
    private final AuthMailSender mailSender;
    private final StringRedisTemplate redis;
    private final EmailAuthProperties props;
    private final Clock clock = Clock.systemDefaultZone();
    private final SecureRandom random = new SecureRandom();

    /** 가입 직후 인증 메일 (실패해도 가입은 그대로. 나중에 다시 보내기 가능) */
    @Transactional
    public void sendVerificationAfterSignup(Long memberId) {
        try {
            sendVerification(memberId);
        } catch (BusinessException e) {
            log.debug("가입 인증 메일 생략: {}", e.getMessage());
        }
    }

    /** 인증 메일 (다시) 보내기. 이미 인증했으면 아무것도 안 함. @return 메일을 보냈으면 true */
    @Transactional
    public boolean sendVerification(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .filter(m -> !m.isWithdrawn())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        if (member.isEmailVerified()) return false;
        long wait = cooldown(EmailTokenPurpose.VERIFY_EMAIL, memberId);
        if (wait > 0) throw new BusinessException(ErrorCode.MAIL_TOO_SOON, "메일을 방금 보냈어요. " + wait + "초 뒤에 다시 보낼 수 있어요.");
        String token = issue(member, EmailTokenPurpose.VERIFY_EMAIL, Duration.ofHours(props.verifyHours()));
        mailSender.sendVerification(member.getEmail(), member.getNickname(), token);
        return true;
    }

    /** 메일 링크로 이메일 인증. 같은 링크를 두 번 눌러도(이미 인증됨) 성공으로 봄 */
    @Transactional
    public void verifyEmail(String token) {
        LocalDateTime now = LocalDateTime.now(clock);
        EmailToken t = find(token, EmailTokenPurpose.VERIFY_EMAIL)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_EMAIL_TOKEN));
        Member member = t.getMember();
        if (member.isWithdrawn()) throw new BusinessException(ErrorCode.INVALID_EMAIL_TOKEN);
        if (member.isEmailVerified()) {
            t.markUsed(now);
            return;
        }
        if (!t.usable(now)) throw new BusinessException(ErrorCode.INVALID_EMAIL_TOKEN);
        t.markUsed(now);
        member.markEmailVerified(now);
    }

    /**
     * 비밀번호 재설정 메일 요청. 가입 안 된 이메일 · 소셜 전용 계정 · 너무 잦은 요청이어도 겉으로는 똑같이 성공.
     * 같은 IP 에서 너무 많이 요청하면(계정과 상관없음) 429.
     */
    @Transactional
    public void requestPasswordReset(String rawEmail, String clientIp) {
        checkIpLimit(clientIp);
        String email = MemberDtos.normalizeEmail(rawEmail);
        Optional<Member> found = memberRepository.findByEmail(email)
                .filter(m -> !m.isWithdrawn())
                .filter(Member::isPasswordLogin);
        if (found.isEmpty()) return;
        Member member = found.get();
        if (cooldown(EmailTokenPurpose.RESET_PASSWORD, member.getId()) > 0) return;
        String token = issue(member, EmailTokenPurpose.RESET_PASSWORD, Duration.ofMinutes(props.resetMinutes()));
        mailSender.sendPasswordReset(member.getEmail(), member.getNickname(), token);
    }

    /** 재설정 링크가 아직 쓸 수 있는지 (화면을 열 때 먼저 확인) */
    @Transactional(readOnly = true)
    public boolean isResetTokenValid(String token) {
        LocalDateTime now = LocalDateTime.now(clock);
        return find(token, EmailTokenPurpose.RESET_PASSWORD)
                .filter(t -> t.usable(now) && !t.getMember().isWithdrawn())
                .isPresent();
    }

    /** 메일 링크로 새 비밀번호 정하기. 성공하면 모든 기기에서 로그아웃되고, 메일을 받았으니 이메일 인증도 완료 */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        LocalDateTime now = LocalDateTime.now(clock);
        EmailToken t = find(token, EmailTokenPurpose.RESET_PASSWORD)
                .filter(x -> x.usable(now))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_EMAIL_TOKEN));
        Member member = t.getMember();
        if (member.isWithdrawn() || !member.isPasswordLogin()) throw new BusinessException(ErrorCode.INVALID_EMAIL_TOKEN);
        if (passwordEncoder.matches(newPassword, member.getPassword())) {
            throw new BusinessException(ErrorCode.SAME_PASSWORD);
        }
        PasswordPolicy.personalInfoViolation(newPassword, member.getEmail(), member.getNickname()).ifPresent(reason -> {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, reason);
        });
        member.changePassword(passwordEncoder.encode(newPassword));
        member.markEmailVerified(now);
        t.markUsed(now);
        tokenRepository.invalidateAll(member.getId(), EmailTokenPurpose.RESET_PASSWORD, now);
        refreshTokenService.revokeAll(member.getId(), null);
        loginAttemptService.reset(member.getEmail());
    }

    /** 글 · 댓글 쓰기 전에 확인: 설정이 켜져 있고 인증을 안 했으면 403 */
    @Transactional(readOnly = true)
    public void requireVerified(Long memberId) {
        if (!props.requireVerifiedToWrite() || memberId == null) return;
        memberRepository.findById(memberId)
                .filter(m -> !m.isEmailVerified())
                .ifPresent(m -> {
                    throw new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED);
                });
    }

    /** 하루에 한 번, 기한이 하루 넘게 지난 토큰 정리 */
    @Scheduled(cron = "0 17 4 * * *")
    @Transactional
    public void cleanup() {
        int n = tokenRepository.deleteExpired(LocalDateTime.now(clock).minusDays(1));
        if (n > 0) log.info("만료된 메일 링크 토큰 {}개 정리", n);
    }

    /** 새 토큰 만들기: 예전 링크는 무효로 하고, 해시만 저장한 뒤 원문을 돌려줌 */
    private String issue(Member member, EmailTokenPurpose purpose, Duration ttl) {
        LocalDateTime now = LocalDateTime.now(clock);
        tokenRepository.invalidateAll(member.getId(), purpose, now);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(EmailToken.of(member, purpose, hash(token), now.plus(ttl)));
        return token;
    }

    /** 토큰 원문으로 찾기 (형식이 이상하면 DB 조회 없이 빈 값) */
    private Optional<EmailToken> find(String token, EmailTokenPurpose purpose) {
        if (token == null || token.length() < 20 || token.length() > 100) return Optional.empty();
        return tokenRepository.findByTokenHash(hash(token)).filter(t -> t.getPurpose() == purpose);
    }

    /** 이 계정에 방금 메일을 보냈으면 남은 초, 아니면 0 (보내도 되면 쿨다운을 새로 시작) */
    private long cooldown(EmailTokenPurpose purpose, Long memberId) {
        String key = COOLDOWN + purpose + ":" + memberId;
        Boolean first = redis.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(props.resendSeconds()));
        if (Boolean.TRUE.equals(first)) return 0;
        Long ttl = redis.getExpire(key);
        return ttl == null || ttl <= 0 ? 1 : ttl;
    }

    /** 같은 IP 에서 한 시간에 보낼 수 있는 재설정 요청 수 제한 */
    private void checkIpLimit(String ip) {
        if (ip == null) return;
        String key = IP_COUNT + ip;
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1) redis.expire(key, Duration.ofHours(1));
        if (count != null && count > props.ipMailsPerHour()) {
            throw new BusinessException(ErrorCode.MAIL_TOO_SOON, "요청이 너무 많아요. 잠시 후 다시 시도해 주세요.");
        }
    }

    /** SHA-256 16진수 */
    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
