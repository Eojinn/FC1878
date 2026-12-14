package Eojinn.FC1878.member;

import io.swagger.v3.oas.annotations.tags.Tag;
import Eojinn.FC1878.member.MemberDtos.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorResponse;
import Eojinn.FC1878.member.email.EmailAuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 회원가입 · 로그인 · 토큰 재발급 · 로그아웃 · 내 정보 API */
@Tag(name = "회원", description = "가입 · 로그인 · 토큰 갱신 · 내 정보")
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final MemberService memberService;
    private final RefreshCookie refreshCookie;
    private final EmailAuthService emailAuthService;

    /** 회원가입. 성공하면 새 회원 id 를 돌려주고, 이메일 인증 메일을 보냄 */
    @PostMapping("/api/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> signup(@Valid @RequestBody SignupRequest req) {
        Long id = authService.signup(req);
        emailAuthService.sendVerificationAfterSignup(id);
        return Map.of("id", id);
    }

    /** 이메일 · 비밀번호 로그인. 액세스 토큰은 응답 본문으로, 리프레시 토큰은 쿠키로 줌 (IP 는 로그인 시도 제한에 사용) */
    @PostMapping("/api/auth/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        // 배포 시 Nginx 등 프록시 뒤에 두면 server.forward-headers-strategy=native 로 실제 IP 를 받도록 설정
        return withCookie(authService.login(req, request.getRemoteAddr()));
    }

    /** 액세스 토큰이 만료되면 프론트가 자동으로 호출 (리프레시 토큰은 HttpOnly 쿠키로 옴) */
    @PostMapping("/api/auth/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        try {
            return withCookie(authService.refresh(refreshToken));
        } catch (BusinessException e) {
            // 쓸 수 없는 쿠키는 지워서, 다음부터 헛된 갱신 요청을 안 보내게
            // 오류 내용도 함께 (이용 정지면 프론트가 사유를 보여 줌)
            return ResponseEntity.status(e.getErrorCode().getStatus())
                    .header(HttpHeaders.SET_COOKIE, refreshCookie.clear().toString())
                    .body(new ErrorResponse(e.getErrorCode().name(), e.getMessage(), Map.of()));
        }
    }

    /** 로그아웃: 리프레시 토큰을 무효로 하고 쿠키도 지움 */
    @PostMapping("/api/auth/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.clear().toString())
                .build();
    }

    /** 리프레시 토큰은 쿠키에 담고, 액세스 토큰은 본문에 담아 응답 */
    private ResponseEntity<TokenResponse> withCookie(AuthService.AuthResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.create(result.refresh()).toString())
                .body(result.body());
    }

    /** 내 정보 (로그인 필요) */
    @GetMapping("/api/members/me")
    public MemberResponse me(@AuthenticationPrincipal Long memberId) {
        return memberService.me(memberId);
    }

    /** 닉네임 변경 */
    @PatchMapping("/api/members/me/nickname")
    public MemberResponse changeNickname(@AuthenticationPrincipal Long memberId,
                                         @Valid @RequestBody ChangeNicknameRequest req) {
        return memberService.changeNickname(memberId, req.nickname());
    }

    /** 비밀번호 변경 (현재 비밀번호 확인) */
    @PatchMapping("/api/members/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Long memberId,
                               @Valid @RequestBody ChangePasswordRequest req,
                               @CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        memberService.changePassword(memberId, req.currentPassword(), req.newPassword(), refreshToken);
    }

    /** 회원 탈퇴 (비밀번호 확인). DELETE 본문을 버리는 환경이 있어 POST 로 받음 */
    @PostMapping("/api/members/me/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@AuthenticationPrincipal Long memberId, @Valid @RequestBody WithdrawRequest req) {
        memberService.withdraw(memberId, req.password());
    }

    /** "로그인하고 좋아하는 팀 팔로우" 기능 */
    @PutMapping("/api/members/me/favorite-team")
    public MemberResponse favoriteTeam(@AuthenticationPrincipal Long memberId,
                                       @Valid @RequestBody FavoriteTeamRequest req) {
        return memberService.changeFavoriteTeam(memberId, req.teamId());
    }

    /** 내 팀 팔로우 해제 */
    @DeleteMapping("/api/members/me/favorite-team")
    public MemberResponse clearFavoriteTeam(@AuthenticationPrincipal Long memberId) {
        return memberService.clearFavoriteTeam(memberId);
    }
}
