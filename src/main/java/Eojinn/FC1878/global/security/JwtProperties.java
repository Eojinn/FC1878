package Eojinn.FC1878.global.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yaml 의 jwt 설정값 (서명 비밀키, 액세스 토큰 유효 시간(초), 리프레시 토큰 유효 기간(일)) */
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String secret, long accessTokenValiditySeconds, long refreshTokenValidityDays) {
}
