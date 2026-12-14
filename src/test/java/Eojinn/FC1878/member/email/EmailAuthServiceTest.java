package Eojinn.FC1878.member.email;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.LoginAttemptService;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.member;
import static Eojinn.FC1878.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 이메일 인증 · 비밀번호 재설정: 가입 여부 숨김, 토큰 해시 저장, 한 번만 쓰기, 기한, 재발송 간격, 글쓰기 제한 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailAuthServiceTest {

    static final String NEW_PASSWORD = "Goal!2026kick";

    @Mock MemberRepository memberRepository;
    @Mock EmailTokenRepository tokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock RefreshTokenService refreshTokenService;
    @Mock LoginAttemptService loginAttemptService;
    @Mock AuthMailSender mailSender;
    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> ops;

    EmailAuthService service;
    Member me;

    @BeforeEach
    void setUp() {
        var props = new EmailAuthProperties(null, "http://localhost:5173/", 24, 30, 60, 20, true);
        service = new EmailAuthService(memberRepository, tokenRepository, passwordEncoder, refreshTokenService,
                loginAttemptService, mailSender, redis, props);
        me = member(1, "me");
        when(memberRepository.findById(1L)).thenReturn(Optional.of(me));
        when(memberRepository.findByEmail("me@test.com")).thenReturn(Optional.of(me));
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(ops.increment(anyString())).thenReturn(1L);
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "enc:" + inv.getArgument(0));
        when(tokenRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 10));
    }

    /** 메일 링크 토큰을 DB 에 있는 것처럼 */
    EmailToken stored(String raw, EmailTokenPurpose purpose, LocalDateTime expiresAt) {
        EmailToken t = EmailToken.of(me, purpose, EmailAuthService.hash(raw), expiresAt);
        when(tokenRepository.findByTokenHash(EmailAuthService.hash(raw))).thenReturn(Optional.of(t));
        return t;
    }

    static final String RAW = "abcdefghijklmnopqrstuvwxyz0123456789ABCDEFG";

    @Test
    @DisplayName("가입 안 된 이메일로 재설정을 요청해도 오류 없이 끝나고, 메일은 안 보냄 (가입 여부를 숨김)")
    void forgotUnknownEmail() {
        service.requestPasswordReset("nobody@test.com", "1.2.3.4");
        verifyNoInteractions(mailSender);
        verify(tokenRepository, never()).save(any());
    }

    @Test
    @DisplayName("재설정 메일: DB 에는 토큰 해시만 저장하고, 메일로는 원문을 보냄")
    void forgotSendsHashedToken() {
        service.requestPasswordReset("  ME@test.com ", "1.2.3.4");

        ArgumentCaptor<String> raw = ArgumentCaptor.forClass(String.class);
        verify(mailSender).sendPasswordReset(eq("me@test.com"), eq("me"), raw.capture());
        ArgumentCaptor<EmailToken> saved = ArgumentCaptor.forClass(EmailToken.class);
        verify(tokenRepository).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).isEqualTo(EmailAuthService.hash(raw.getValue()))
                .isNotEqualTo(raw.getValue()).hasSize(64);
        assertThat(saved.getValue().getPurpose()).isEqualTo(EmailTokenPurpose.RESET_PASSWORD);
        verify(tokenRepository).invalidateAll(eq(1L), eq(EmailTokenPurpose.RESET_PASSWORD), any()); // 예전 링크 무효
    }

    @Test
    @DisplayName("소셜로만 가입한 계정 · 방금 보낸 계정에는 재설정 메일을 안 보냄 (응답은 똑같이 성공)")
    void forgotSkipsSocialAndCooldown() {
        Member social = withId(Member.createSocial("s@test.com", "x", "social"), 2);
        when(memberRepository.findByEmail("s@test.com")).thenReturn(Optional.of(social));
        service.requestPasswordReset("s@test.com", "1.2.3.4");

        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        service.requestPasswordReset("me@test.com", "1.2.3.4");

        verifyNoInteractions(mailSender);
    }

    @Test
    @DisplayName("같은 IP 에서 너무 많이 요청하면 429")
    void forgotIpLimit() {
        when(ops.increment(anyString())).thenReturn(21L);
        assertThatThrownBy(() -> service.requestPasswordReset("me@test.com", "1.2.3.4"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.MAIL_TOO_SOON);
    }

    @Test
    @DisplayName("새 비밀번호 정하기: 비밀번호 변경 + 이메일 인증 완료 + 링크 사용 처리 + 모든 기기 로그아웃")
    void resetPassword() {
        EmailToken t = stored(RAW, EmailTokenPurpose.RESET_PASSWORD, LocalDateTime.now().plusMinutes(10));

        service.resetPassword(RAW, NEW_PASSWORD);

        assertThat(me.getPassword()).isEqualTo("enc:" + NEW_PASSWORD);
        assertThat(me.isEmailVerified()).isTrue();
        assertThat(t.getUsedAt()).isNotNull();
        verify(refreshTokenService).revokeAll(1L, null);
        verify(loginAttemptService).reset("me@test.com");
    }

    @Test
    @DisplayName("기한이 지났거나 이미 쓴 링크, 인증용 링크로는 비밀번호를 못 바꿈")
    void resetRejectsBadToken() {
        stored(RAW, EmailTokenPurpose.RESET_PASSWORD, LocalDateTime.now().minusMinutes(1));
        assertInvalid(RAW);

        String used = RAW + "used";
        stored(used, EmailTokenPurpose.RESET_PASSWORD, LocalDateTime.now().plusMinutes(10)).markUsed(LocalDateTime.now());
        assertInvalid(used);

        String verify = RAW + "verify";
        stored(verify, EmailTokenPurpose.VERIFY_EMAIL, LocalDateTime.now().plusHours(1));
        assertInvalid(verify);

        assertInvalid("short");
        assertThat(me.getPassword()).isEqualTo("encoded");
    }

    void assertInvalid(String token) {
        assertThatThrownBy(() -> service.resetPassword(token, NEW_PASSWORD))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_EMAIL_TOKEN);
    }

    @Test
    @DisplayName("이메일 인증: 링크를 누르면 인증 완료, 같은 링크를 또 눌러도 성공")
    void verifyEmail() {
        stored(RAW, EmailTokenPurpose.VERIFY_EMAIL, LocalDateTime.now().plusHours(1));
        assertThat(me.isEmailVerified()).isFalse();

        service.verifyEmail(RAW);
        service.verifyEmail(RAW);

        assertThat(me.isEmailVerified()).isTrue();
    }

    @Test
    @DisplayName("인증 메일 다시 보내기: 60초 안에 또 누르면 429, 이미 인증했으면 안 보냄")
    void resendVerification() {
        assertThat(service.sendVerification(1L)).isTrue();
        verify(mailSender).sendVerification(eq("me@test.com"), eq("me"), anyString());

        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        when(redis.getExpire(anyString())).thenReturn(42L);
        assertThatThrownBy(() -> service.sendVerification(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("42초");

        me.markEmailVerified(LocalDateTime.now());
        assertThat(service.sendVerification(1L)).isFalse();
    }

    @Test
    @DisplayName("인증 안 한 회원은 글 · 댓글을 못 씀, 소셜 가입 회원은 바로 쓸 수 있음")
    void requireVerified() {
        assertThatThrownBy(() -> service.requireVerified(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.EMAIL_NOT_VERIFIED);

        Member social = withId(Member.createSocial("s@test.com", "x", "social"), 2);
        when(memberRepository.findById(2L)).thenReturn(Optional.of(social));
        service.requireVerified(2L);
    }
}
