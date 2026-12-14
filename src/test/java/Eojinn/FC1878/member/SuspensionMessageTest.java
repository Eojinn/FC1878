package Eojinn.FC1878.member;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static Eojinn.FC1878.support.TestEntities.member;
import static org.assertj.core.api.Assertions.assertThat;

/** 이용 정지 안내 문구: 기한 · 영구 · 사유 */
class SuspensionMessageTest {

    @Test
    @DisplayName("기간 정지는 끝나는 시각, 영구 정지는 '영구 정지', 사유가 있으면 함께")
    void message() {
        Member m = member(2, "user");
        m.suspend(LocalDateTime.of(2026, 12, 21, 16, 5), "욕설 반복");
        assertThat(SuspensionGuard.message(m)).isEqualTo("이용이 정지된 계정이에요. (2026-12-21 16:05 까지 · 사유: 욕설 반복)");

        m.suspend(Member.PERMANENT, null);
        assertThat(SuspensionGuard.message(m)).isEqualTo("이용이 정지된 계정이에요. (영구 정지)");
    }
}
