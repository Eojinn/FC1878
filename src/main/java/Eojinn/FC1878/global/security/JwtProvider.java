package Eojinn.FC1878.global.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import java.util.Optional;

/**
 * 로그인 토큰(JWT) 만들기 · 확인.
 * 서명 키(jwt.secret, 환경변수 JWT_SECRET)는 코드에 두지 않음:
 * - 비어 있으면 서버를 켤 때마다 무작위 임시 키 (로컬 개발용. 재시작하면 토큰이 무효가 되지만 리프레시 토큰으로 자동 재발급)
 * - 예전에 공개된 기본값 · 32바이트보다 짧은 값이면 서버가 켜지지 않음
 */
@Slf4j
@Component
public class JwtProvider {

    /** HS256 에 필요한 최소 길이 (바이트) */
    static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final long validityMillis;

    /** 설정값으로 서명 키와 토큰 유효 시간을 준비 */
    public JwtProvider(JwtProperties props) {
        this.key = signingKey(props.secret());
        this.validityMillis = props.accessTokenValiditySeconds() * 1000;
    }

    /** 토큰 서명에 쓸 비밀키 만들기. 비어 있으면 이번 실행용 임시 키를 만들고, 예시 값이거나 너무 짧으면 서버를 띄우지 않음 */
    static SecretKey signingKey(String secret) {
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[64];
            new SecureRandom().nextBytes(random);
            log.warn("JWT_SECRET 이 비어 있어 이번 실행용 임시 키를 만들었어요. 서버를 다시 켜면 로그인 토큰이 새로 발급돼요. "
                    + "운영 서버나 서버 여러 대에서는 꼭 JWT_SECRET 에 64자 이상 무작위 값을 넣으세요.");
            return Keys.hmacShaKeyFor(random);
        }
        if (isPublicExample(secret)) {
            throw new IllegalStateException("jwt.secret(JWT_SECRET)에 저장소에 공개됐던 예시 값이 들어 있어요. "
                    + "무작위 값으로 바꾸거나 줄을 지워 주세요 (README 의 'JWT 비밀 값' 참고).");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("jwt.secret(JWT_SECRET)은 " + MIN_SECRET_BYTES + "바이트(영문 32자) 이상이어야 해요. "
                    + "지금 " + bytes.length + "바이트");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    /** 예전 application.yaml 기본값처럼 누구나 아는 값 */
    static boolean isPublicExample(String secret) {
        String s = secret.toLowerCase();
        return s.contains("change-me") || s.contains("local-dev-secret") || s.contains("32자_이상");
    }

    /** 로그인한 회원용 액세스 토큰(JWT) 발급: 회원 id 와 권한을 담고 서명함 */
    public String createAccessToken(Long memberId, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + validityMillis))
                .signWith(key)
                .compact();
    }

    /** 유효하면 Claims, 아니면 empty */
    public Optional<Claims> parse(String token) {
        try {
            return Optional.of(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
