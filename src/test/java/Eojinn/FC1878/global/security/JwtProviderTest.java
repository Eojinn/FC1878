package Eojinn.FC1878.global.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** JWT 서명 키: 비우면 임시 키, 공개된 예시 값 · 짧은 값은 거절, 같은 키면 서버끼리 토큰이 통함 */
class JwtProviderTest {

    // 테스트 전용 키 (실제 비밀 값처럼 보이지 않게 읽을 수 있는 문장으로, 커밋 전 검사에 걸리지 않음)
    private static final String TEST_KEY = "unit-test-example-signing-key-not-a-real-secret-0001";

    /** 테스트용 JwtProvider (액세스 30분, 리프레시 14일) */
    private static JwtProvider provider(String secret) {
        return new JwtProvider(new JwtProperties(secret, 1800, 14));
    }

    @Test
    @DisplayName("키를 넣으면 토큰을 만들고 읽음 (회원 id · 권한), 같은 키의 다른 서버도 읽음")
    void sameSecret() {
        String token = provider(TEST_KEY).createAccessToken(7L, "ADMIN");

        var claims = provider(TEST_KEY).parse(token).orElseThrow();
        assertThat(claims.getSubject()).isEqualTo("7");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("다른 키로 만든 토큰 · 망가진 토큰은 거절")
    void otherSecret() {
        String token = provider(TEST_KEY).createAccessToken(7L, "USER");

        assertThat(provider(TEST_KEY + "-other").parse(token)).isEmpty();
        assertThat(provider(TEST_KEY).parse(tamperSignature(token))).isEmpty();
        assertThat(provider(TEST_KEY).parse("not-a-token")).isEmpty();
    }

    /**
     * 서명의 첫 글자를 바꿈. 끝에 글자를 붙이는 방식은 Base64 디코더가 남는 비트를 버려서
     * 같은 서명으로 읽힐 수 있음 (그래서 앞 글자를 바꿈)
     */
    private static String tamperSignature(String token) {
        String[] parts = token.split("\\.");
        char first = parts[2].charAt(0);
        return parts[0] + "." + parts[1] + "." + (first == 'A' ? 'B' : 'A') + parts[2].substring(1);
    }

    @Test
    @DisplayName("비어 있으면 실행마다 무작위 임시 키 (다른 실행의 토큰은 거절)")
    void blankSecret() {
        JwtProvider first = provider("");
        JwtProvider second = provider(null);
        String token = first.createAccessToken(1L, "USER");

        assertThat(first.parse(token)).isPresent();
        assertThat(second.parse(token)).isEmpty();
    }

    @Test
    @DisplayName("예전에 공개된 기본값 · 예시 문구는 서버가 켜지지 않게 거절")
    void publicExample() {
        assertThatThrownBy(() -> provider("local-dev-secret-key-change-me-please-32bytes!!"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("공개");
        assertThatThrownBy(() -> provider("my-prod-secret-CHANGE-ME-0000000000000000"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("32바이트보다 짧으면 거절")
    void tooShort() {
        assertThatThrownBy(() -> provider("short-secret"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("32");
    }
}
