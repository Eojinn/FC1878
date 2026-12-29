package Eojinn.FC1878.member;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 회원 관련 요청 · 응답 형식 모음 */
public final class MemberDtos {
    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private MemberDtos() {
    }

    /**
     * 이메일 정리: 앞뒤 공백 제거 + 소문자. "Test@A.com" 과 "test@a.com" 을 같은 계정으로 취급.
     * (MySQL 기본 설정은 대소문자를 구분하지 않지만, DB 설정에 기대지 않고 저장·비교하는 값을 통일)
     */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * 닉네임 정리: 앞뒤 공백 제거 + 중간의 연속 공백은 한 칸으로.
     * " 골든부트 ", "골든  부트" 같은 값이 다른 닉네임으로 따로 가입되는 것을 막음
     */
    public static String normalizeNickname(String nickname) {
        return nickname == null ? null : nickname.strip().replaceAll("(?U)\\s+", " ");
    }

    /** 회원가입 요청 (이메일 형식, 비밀번호 규칙, 닉네임 2~20자 검사) */
    public record SignupRequest(
            @NotBlank @Email String email,
            @NotBlank @StrongPassword String password,
            @NotBlank @Size(min = 2, max = 20) String nickname) {
        /** 요청을 받자마자 정리 → 형식·길이 검사도 정리된 값으로 함 */
        public SignupRequest {
            email = normalizeEmail(email);
            nickname = normalizeNickname(nickname);
        }
    }

    /** rememberMe: "로그인 상태 유지" 체크 여부 (생략하면 false) */
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, Boolean rememberMe) {
        public LoginRequest {
            email = normalizeEmail(email);
        }

        /** 로그인 유지 체크 여부 (값이 없으면 false) */
        public boolean remember() {
            return Boolean.TRUE.equals(rememberMe);
        }
    }

    /** expiresIn: 액세스 토큰 유효 시간(초) */
    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
        /** "Bearer" 형식의 토큰 응답 만들기 */
        public static TokenResponse bearer(String token, long expiresIn) {
            return new TokenResponse(token, "Bearer", expiresIn);
        }
    }

    /** 좋아하는 팀 변경 요청 */
    public record FavoriteTeamRequest(@NotNull Long teamId) {
    }

    /** 닉네임 변경 요청 (받자마자 공백 정리) */
    public record ChangeNicknameRequest(@NotBlank @Size(min = 2, max = 20) String nickname) {
        public ChangeNicknameRequest {
            nickname = normalizeNickname(nickname);
        }
    }

    /** 비밀번호 변경 요청 (지금 비밀번호 확인 + 새 비밀번호 규칙 검사) */
    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @StrongPassword String newPassword) {
    }

    /** password: 이메일 가입 회원은 필수, 소셜 가입 회원은 생략 */
    public record WithdrawRequest(String password) {
    }

    /**
     * @param passwordLogin   이메일+비밀번호 로그인 가능 여부 (false 면 비밀번호 변경 화면을 숨김)
     * @param socialProviders 연결된 소셜 로그인 (google, kakao, apple)
     */
    public record MemberResponse(Long id, String email, String nickname, int point, int walletPoint, Eojinn.FC1878.badge.BadgeTag badge,
                                 Long favoriteTeamId, String favoriteTeamName, String favoriteTeamLogo,
                                 boolean passwordLogin, java.util.List<String> socialProviders,
                                 int currentStreak, int bestStreak, String role,
                                 boolean emailVerified) {
        /** 회원 엔티티와 연결된 소셜 로그인 목록으로 내 정보 응답 만들기 */
        public static MemberResponse from(Member m, java.util.List<String> socialProviders) {
            var t = m.getFavoriteTeam();
            // 소셜 가입 시 이메일을 못 받은 경우 임시 주소 대신 빈 값으로 보여줌
            String email = m.getEmail().endsWith("@social.fc1878") ? null : m.getEmail();
            return new MemberResponse(m.getId(), email, m.getNickname(), m.getPoint(), m.getWalletPoint(),
                    Eojinn.FC1878.badge.BadgeTag.of(m.getBadge()),
                    t == null ? null : t.getId(), t == null ? null : t.getDisplayName(),
                    t == null ? null : t.getLogoUrl(), m.isPasswordLogin(), socialProviders,
                    m.getCurrentStreak(), m.getBestStreak(), m.getRole().name(),
                    m.isEmailVerified());
        }
    }
}
