package Eojinn.FC1878.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * API 문서 (springdoc-openapi): http://localhost:8080/swagger-ui.html , JSON 은 /v3/api-docs
 * 로그인이 필요한 API 는 오른쪽 위 Authorize 에 POST /api/auth/login 응답의 accessToken 을 넣고 시험.
 * 운영에서 문서를 숨기려면 환경변수 SWAGGER_ENABLED=false.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    /** Swagger 문서(/swagger-ui) 맨 위에 보이는 API 이름 · 버전 · 설명과 로그인 토큰 입력칸 설정 */
    @Bean
    public OpenAPI fc1878OpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FC1878 API")
                        .version("v1")
                        .description("""
                                축구 커뮤니티 FC1878 의 REST API.
                                경기 · 순위 · 선수 데이터는 football-data.org 에서 받아 저장한 것이고, 시간은 모두 한국 시간(KST)입니다.

                                **로그인이 필요한 API 시험하기**
                                1. `회원` → `POST /api/auth/login` 으로 로그인해서 응답의 `accessToken` 복사
                                2. 오른쪽 위 **Authorize** 에 토큰만 붙여 넣기 (앞에 Bearer 는 안 붙여도 됨)
                                """))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("로그인 응답의 accessToken (30분 유효)")))
                // 자물쇠 표시: 토큰을 넣으면 모든 요청에 붙음 (로그인 없이 되는 API 는 토큰이 없어도 동작)
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
