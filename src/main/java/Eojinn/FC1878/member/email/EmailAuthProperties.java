package Eojinn.FC1878.member.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 이메일 인증 · 비밀번호 재설정 설정 (application.yaml 의 app.email-auth.*).
 * 메일 서버(SMTP) 주소 · 계정은 spring.mail.* 에 넣음. 메일 서버를 안 정하면 메일 대신 서버 로그에 링크를 찍음 (로컬 개발용).
 *
 * @param from                   보내는 사람 주소 (비우면 spring.mail.username)
 * @param frontendUrl            메일 속 링크가 열 프론트 주소
 * @param verifyHours            이메일 인증 링크 유효 시간
 * @param resetMinutes           비밀번호 재설정 링크 유효 시간
 * @param resendSeconds          같은 계정에 메일을 다시 보낼 수 있는 간격
 * @param ipMailsPerHour         같은 IP 에서 한 시간에 보낼 수 있는 메일 수
 * @param requireVerifiedToWrite true 면 이메일 인증을 해야 글 · 댓글을 쓸 수 있음
 */
@ConfigurationProperties(prefix = "app.email-auth")
public record EmailAuthProperties(String from, String frontendUrl, int verifyHours, int resetMinutes,
                                  int resendSeconds, int ipMailsPerHour, boolean requireVerifiedToWrite) {

    /** 비어 있는 값은 기본값으로 */
    public EmailAuthProperties {
        if (frontendUrl == null || frontendUrl.isBlank()) frontendUrl = "http://localhost:5173";
        frontendUrl = frontendUrl.replaceAll("/+$", "");
        if (verifyHours <= 0) verifyHours = 24;
        if (resetMinutes <= 0) resetMinutes = 30;
        if (resendSeconds <= 0) resendSeconds = 60;
        if (ipMailsPerHour <= 0) ipMailsPerHour = 20;
    }
}
