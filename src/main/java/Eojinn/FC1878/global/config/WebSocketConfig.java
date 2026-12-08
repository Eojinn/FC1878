package Eojinn.FC1878.global.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * 실시간 스코어 푸시용 STOMP 설정.
 * 프론트: new Client({ brokerURL: 'ws://localhost:8080/ws' }) 후 '/topic/live' 또는 '/topic/fixtures/{id}' 구독
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${app.cors.allowed-origins}")
    private String[] allowedOrigins;

    /** 브라우저가 접속할 웹소켓 주소(/ws). 허용한 프론트 주소에서만 연결 가능 */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns(allowedOrigins);
    }

    /** 서버 → 브라우저로 보내는 주소는 /topic/..., 브라우저 → 서버로 보내는 주소는 /app/... 으로 나눔 */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
}
