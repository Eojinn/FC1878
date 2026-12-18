package Eojinn.FC1878.external.apifootball;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * API-Football 하루 요청 수 세기 (Redis, 날짜는 API-Football 기준인 UTC 자정에 바뀜).
 * 서버를 다시 켜도 그날 쓴 수가 남아 있어서 무료 한도(하루 100회)를 넘기지 않음
 */
@Component
@RequiredArgsConstructor
public class ApiFootballBudget {

    /** 응답 헤더로 받은 "오늘 남은 요청 수"가 이만큼 이하면 멈춤 (직접 테스트할 몫) */
    static final int RESERVE = 5;

    private final StringRedisTemplate redis;
    private final ApiFootballProperties props;
    /** 마지막 응답 헤더의 남은 요청 수 (모르면 null) */
    private volatile Integer lastRemaining;
    private volatile LocalDate lastRemainingDay;

    private static String key(LocalDate day) {
        return "apifootball:requests:" + day;
    }

    private static LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }

    /** 오늘 쓴 요청 수 */
    public int usedToday() {
        String v = redis.opsForValue().get(key(today()));
        return v == null ? 0 : Integer.parseInt(v);
    }

    /** 오늘 더 요청해도 되는지 (설정한 하루 한도, 응답 헤더의 남은 수 둘 다 확인) */
    public boolean available() {
        if (usedToday() >= props.dailyLimit()) return false;
        Integer remaining = today().equals(lastRemainingDay) ? lastRemaining : null;
        return remaining == null || remaining > RESERVE;
    }

    /** 요청 1회 썼음 (remaining: 응답 헤더의 오늘 남은 수, 모르면 null) */
    public void spent(Integer remaining) {
        String k = key(today());
        redis.opsForValue().increment(k);
        redis.expire(k, Duration.ofDays(2));
        if (remaining != null) {
            lastRemaining = remaining;
            lastRemainingDay = today();
        }
    }
}
