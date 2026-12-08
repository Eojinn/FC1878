package Eojinn.FC1878.global.config;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 앱 전체 기능 스위치 (내용 없이 애너테이션만 있음)
 * - @EnableJpaAuditing: 엔티티의 생성 · 수정 시각 자동 기록 (BaseTimeEntity)
 * - @EnableScheduling: @Scheduled 가 붙은 주기 작업 실행 (경기 · 순위 동기화 등)
 * - @ConfigurationPropertiesScan: application.yaml 설정값을 record(…Properties)로 받기
 */
@Configuration
@EnableJpaAuditing
@EnableScheduling
@ConfigurationPropertiesScan("Eojinn.FC1878")
public class AppConfig {
}
