package Eojinn.FC1878.member;

import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.global.security.JwtProperties;
import Eojinn.FC1878.global.security.JwtProvider;
import Eojinn.FC1878.member.MemberDtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 회원가입 · 로그인 · 로그아웃 처리 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;
    private final SuspensionGuard suspensionGuard;

    /** 로그인/갱신 결과: 본문으로 줄 액세스 토큰 + 쿠키로 줄 리프레시 토큰 */
    public record AuthResult(TokenResponse body, RefreshTokenService.Issued refresh) {
    }

    /** 회원가입: 이메일 · 닉네임 중복과 금지 닉네임을 확인하고 비밀번호를 암호화해서 저장 */
    @Transactional
    public Long signup(SignupRequest req) {
        if (memberRepository.existsByEmail(req.email())) throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        if (MemberService.isReservedNickname(req.nickname())) throw new BusinessException(ErrorCode.RESERVED_NICKNAME);
        if (memberRepository.existsByNickname(req.nickname())) throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
        PasswordPolicy.personalInfoViolation(req.password(), req.email(), req.nickname()).ifPresent(reason -> {
            throw new BusinessException(ErrorCode.WEAK_PASSWORD, reason);
        });
        Member member = Member.create(req.email(), passwordEncoder.encode(req.password()), req.nickname());
        try {
            // 바로 DB 에 반영해서, 동시에 같은 이메일·닉네임으로 가입하면 여기서 중복 에러를 잡는다
            return memberRepository.saveAndFlush(member).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(MemberConstraint.toErrorCode(e));
        }
    }

    /** 로그인: 시도 횟수 제한을 확인하고, 이메일 · 비밀번호가 맞으면 토큰 발급. 틀리면 실패 횟수를 늘림 */
    @Transactional(readOnly = true)
    public AuthResult login(LoginRequest req, String clientIp) {
        loginAttemptService.checkAllowed(req.email(), clientIp);
        Member member = memberRepository.findByEmail(req.email())
                .filter(m -> !m.isWithdrawn())
                .filter(m -> passwordEncoder.matches(req.password(), m.getPassword()))
                .orElseThrow(() -> loginAttemptService.recordFailure(req.email(), clientIp));
        loginAttemptService.reset(req.email());
        // 비밀번호가 맞은 뒤에만 알려 줌 (남이 정지 여부를 알아낼 수 없게)
        suspensionGuard.checkNotSuspended(member, LocalDateTime.now());
        return new AuthResult(accessToken(member), refreshTokenService.issue(member.getId(), req.remember()));
    }

    /** 쿠키의 리프레시 토큰으로 새 액세스 토큰 발급 (리프레시 토큰도 새로 교체) */
    @Transactional(readOnly = true)
    public AuthResult refresh(String refreshToken) {
        RefreshTokenService.Issued issued = refreshTokenService.rotate(refreshToken);
        Member member = memberRepository.findById(issued.memberId())
                .filter(m -> !m.isWithdrawn())
                .orElseThrow(() -> {
                    refreshTokenService.revoke(issued.token());
                    return new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
                });
        if (member.isSuspended(LocalDateTime.now())) {
            refreshTokenService.revoke(issued.token());
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED, SuspensionGuard.message(member));
        }
        return new AuthResult(accessToken(member), issued);
    }

    /** 로그아웃: 리프레시 토큰을 지워서 다시 쓸 수 없게 함 */
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    /** 회원 id · 권한으로 액세스 토큰 응답 만들기 */
    private TokenResponse accessToken(Member member) {
        return TokenResponse.bearer(jwtProvider.createAccessToken(member.getId(), member.getRole().name()),
                jwtProperties.accessTokenValiditySeconds());
    }
}
