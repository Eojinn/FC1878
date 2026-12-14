package Eojinn.FC1878.member.email;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 인증 · 재설정 메일 보내기.
 * - 메일 서버 응답을 기다리지 않도록 따로 보냄 (응답 시간으로 가입 여부를 알아내지 못하게 하는 효과도 있음)
 * - spring.mail.host 를 안 정하면 메일 대신 서버 로그에 링크를 찍음 (로컬 개발용)
 */
@Slf4j
@Component
public class AuthMailSender {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final EmailAuthProperties props;
    private final String username;
    private final boolean configured;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public AuthMailSender(ObjectProvider<JavaMailSender> mailSender, EmailAuthProperties props,
                          @Value("${spring.mail.host:}") String host,
                          @Value("${spring.mail.username:}") String username) {
        this.mailSender = mailSender;
        this.props = props;
        this.username = username;
        this.configured = host != null && !host.isBlank();
    }

    /** 이메일 인증 메일 */
    public void sendVerification(String to, String nickname, String token) {
        String link = props.frontendUrl() + "/verify-email?token=" + token;
        send(to, "[FC1878] 이메일 인증을 완료해 주세요", nickname,
                "아래 버튼을 누르면 이메일 인증이 끝나요. 인증해야 글과 댓글을 쓸 수 있어요.",
                "이메일 인증하기", link, props.verifyHours() + "시간");
    }

    /** 비밀번호 재설정 메일 */
    public void sendPasswordReset(String to, String nickname, String token) {
        String link = props.frontendUrl() + "/reset-password?token=" + token;
        send(to, "[FC1878] 비밀번호 재설정 안내", nickname,
                "비밀번호 재설정을 요청하셨어요. 아래 버튼을 눌러 새 비밀번호를 정해 주세요. "
                        + "요청한 적이 없다면 이 메일은 무시하셔도 돼요. 비밀번호는 바뀌지 않아요.",
                "새 비밀번호 정하기", link, props.resetMinutes() + "분");
    }

    private void send(String to, String subject, String nickname, String message, String button, String link,
                      String validFor) {
        JavaMailSender sender = configured ? mailSender.getIfAvailable() : null;
        if (sender == null) {
            log.warn("메일 서버(spring.mail.host)가 설정되지 않아 메일 대신 로그로 남깁니다. to={} subject={} link={}",
                    mask(to), subject, link);
            return;
        }
        String text = nickname + "님, 안녕하세요.\n\n" + message + "\n\n" + link
                + "\n\n이 링크는 " + validFor + " 동안, 한 번만 쓸 수 있어요.\n\nFC1878";
        String html = html(nickname, message, button, link, validFor);
        executor.submit(() -> {
            try {
                var mime = sender.createMimeMessage();
                var helper = new MimeMessageHelper(mime, true, "UTF-8");
                String from = props.from() == null || props.from().isBlank() ? username : props.from();
                if (from != null && !from.isBlank()) helper.setFrom(from);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(text, html);
                sender.send(mime);
            } catch (Exception e) {
                log.warn("메일 보내기 실패 to={} : {}", mask(to), e.getMessage());
            }
        });
    }

    /** 메일 본문 (메일 프로그램은 CSS 를 잘 안 받아서 인라인 스타일로) */
    private static String html(String nickname, String message, String button, String link, String validFor) {
        String safeLink = HtmlUtils.htmlEscape(link);
        return """
                <div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:24px;color:#1a1d24">
                  <div style="font-size:20px;font-weight:800;color:#0b7a4b;margin-bottom:16px">FC1878</div>
                  <p style="margin:0 0 8px">%s님, 안녕하세요.</p>
                  <p style="margin:0 0 20px;line-height:1.6">%s</p>
                  <a href="%s" style="display:inline-block;background:#0b7a4b;color:#fff;text-decoration:none;
                     padding:12px 20px;border-radius:8px;font-weight:700">%s</a>
                  <p style="margin:20px 0 0;font-size:13px;color:#667">이 링크는 %s 동안, 한 번만 쓸 수 있어요.<br>
                     버튼이 안 눌리면 아래 주소를 복사해 브라우저에 붙여 넣어 주세요.<br>
                     <span style="word-break:break-all">%s</span></p>
                </div>""".formatted(HtmlUtils.htmlEscape(nickname), HtmlUtils.htmlEscape(message), safeLink,
                HtmlUtils.htmlEscape(button), validFor, safeLink);
    }

    /** 로그에 이메일 전체가 남지 않게 (ab***@gmail.com) */
    static String mask(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        if (at < 0) return "***";
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }

    @PreDestroy
    void shutdown() {
        executor.close();
    }
}
