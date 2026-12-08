package Eojinn.FC1878.admin;

import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.member.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 첫 관리자 만들기: 서버를 켤 때 app.admin.emails(환경변수 ADMIN_EMAILS, 쉼표로 여러 개)의 회원을 관리자로.
 * 그 이메일로 먼저 가입해 둬야 함. 목록에서 빼도 관리자 권한은 그대로 (뺏으려면 관리자 화면에서)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final MemberRepository memberRepository;

    @Value("${app.admin.emails:}")
    private String emails;

    /** 서버가 켜질 때 ADMIN_EMAILS 에 적힌 이메일의 회원을 관리자로 만듦 */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<String> targets = parse(emails);
        if (targets.isEmpty()) return;
        List<Member> found = memberRepository.findByEmailIn(targets);
        for (Member m : found) {
            if (m.isWithdrawn() || m.getRole() == Role.ADMIN) continue;
            m.changeRole(Role.ADMIN);
            log.info("관리자로 지정: {} (id={})", m.getNickname(), m.getId());
        }
        long missing = targets.size() - found.size();
        if (missing > 0) log.info("ADMIN_EMAILS 중 {}개는 아직 가입한 회원이 없어요 (가입 후 서버를 다시 켜면 관리자로 지정)", missing);
    }

    /** "a@x.com, b@y.com" 같은 문자열을 정리된 이메일 목록으로 나눔 */
    static List<String> parse(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }
}
