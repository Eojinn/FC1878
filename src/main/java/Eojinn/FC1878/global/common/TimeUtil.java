package Eojinn.FC1878.global.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** 한국 시간(KST) 관련 공통 도구. 서버가 어느 나라에 있든 시간은 항상 한국 시간 기준으로 다룸 */
public final class TimeUtil {
    public static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 도구 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private TimeUtil() {
    }

    /** 지금 한국 시각 */
    public static LocalDateTime nowKst() {
        return LocalDateTime.now(KST);
    }
}
