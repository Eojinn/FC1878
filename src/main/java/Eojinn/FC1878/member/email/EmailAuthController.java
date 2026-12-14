package Eojinn.FC1878.member.email;

import Eojinn.FC1878.member.StrongPassword;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 비밀번호 재설정 · 이메일 인증 API */
@Tag(name = "회원", description = "가입 · 로그인 · 토큰 갱신 · 내 정보")
@RestController
@RequiredArgsConstructor
public class EmailAuthController {

    private final EmailAuthService emailAuthService;

    /** 비밀번호 재설정 메일 요청 */
    public record ForgotPasswordRequest(@NotBlank @Email String email) {
    }

    /** 메일 링크의 토큰 */
    public record TokenRequest(@NotBlank String token) {
    }

    /** 메일 링크의 토큰 + 새 비밀번호 */
    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @StrongPassword String newPassword) {
    }

    /** 비밀번호를 잊었어요: 가입된 이메일이면 재설정 링크를 보냄. 가입 여부와 상관없이 늘 같은 응답 */
    @PostMapping("/api/auth/password/forgot")
    public Map<String, String> forgot(@Valid @RequestBody ForgotPasswordRequest req, HttpServletRequest request) {
        emailAuthService.requestPasswordReset(req.email(), request.getRemoteAddr());
        return Map.of("message", "가입된 이메일이라면 비밀번호 재설정 메일을 보냈어요. 메일함(스팸함 포함)을 확인해 주세요.");
    }

    /** 재설정 링크가 아직 쓸 수 있는지 (재설정 화면을 열 때 확인) */
    @PostMapping("/api/auth/password/reset/check")
    public Map<String, Boolean> checkReset(@Valid @RequestBody TokenRequest req) {
        return Map.of("valid", emailAuthService.isResetTokenValid(req.token()));
    }

    /** 새 비밀번호 정하기. 성공하면 모든 기기에서 로그아웃 */
    @PostMapping("/api/auth/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody ResetPasswordRequest req) {
        emailAuthService.resetPassword(req.token(), req.newPassword());
    }

    /** 메일 링크로 이메일 인증 (로그인 안 해도 됨: 다른 기기에서 메일을 열 수도 있어서) */
    @PostMapping("/api/auth/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody TokenRequest req) {
        emailAuthService.verifyEmail(req.token());
    }

    /** 인증 메일 다시 보내기 (로그인 필요). 이미 인증했으면 sent=false */
    @PostMapping("/api/members/me/email-verification")
    public Map<String, Boolean> resend(@AuthenticationPrincipal Long memberId) {
        return Map.of("sent", emailAuthService.sendVerification(memberId));
    }
}
