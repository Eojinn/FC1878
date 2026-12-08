package Eojinn.FC1878.player;

import Eojinn.FC1878.football.domain.Team;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static Eojinn.FC1878.support.TestEntities.player;
import static Eojinn.FC1878.support.TestEntities.team;
import static org.assertj.core.api.Assertions.assertThat;

/** 실제 등번호 (Wikidata): 지금 팀의 끝나지 않은 기록만, 팀 이름 비교, 동명이인 · 번호 갈림 거절, 이적하면 비움 */
class ShirtNumberTest {

    /** 테스트용 손흥민 (생년월일 · 팀 이름 포함) */
    private static Player son(String teamName) {
        Player p = player(1, "Son Heung-min", "Offence", "Korea Republic", null);
        ReflectionTestUtils.setField(p, "dateOfBirth", LocalDate.parse("1992-07-08"));
        ReflectionTestUtils.setField(p, "teamName", teamName);
        return p;
    }

    /** Wikidata 등번호 조회 결과 한 줄을 테스트용으로 만들기 (사람, 생년월일, 번호, 팀) */
    private static Map<String, String> row(String person, String dob, String num, String team) {
        Map<String, String> m = new HashMap<>();
        m.put("p", person);
        if (dob != null) m.put("dob", dob + "T00:00:00Z");
        if (num != null) m.put("num", num);
        if (team != null) m.put("teamName", team);
        return m;
    }

    @Test
    @DisplayName("지금 팀과 이름이 같은 기록의 번호 (F.C. · 점 · 대소문자 무시), 대표팀 번호는 빠짐")
    void currentClub() {
        List<Map<String, String>> rows = List.of(
                row("Q1", "1992-07-08", "7", "Tottenham Hotspur F.C."),
                row("Q1", "1992-07-08", "7", "South Korea national football team"));

        assertThat(PlayerPhotoSyncService.pickNumber(rows, son("Tottenham Hotspur FC"))).isEqualTo(7);
    }

    @Test
    @DisplayName("안 넣음: 팀이 다름(이적 반영 전), 번호가 둘로 갈림, 동명이인, 생년월일 모름, 범위 밖 번호")
    void reject() {
        assertThat(PlayerPhotoSyncService.pickNumber(
                List.of(row("Q1", "1992-07-08", "7", "Los Angeles FC")), son("Tottenham Hotspur FC"))).isNull();
        assertThat(PlayerPhotoSyncService.pickNumber(List.of(
                row("Q1", "1992-07-08", "7", "Tottenham Hotspur F.C."),
                row("Q1", "1992-07-08", "10", "Tottenham Hotspur F.C.")), son("Tottenham Hotspur FC"))).isNull();
        assertThat(PlayerPhotoSyncService.pickNumber(List.of(
                row("Q1", "1992-07-08", "7", "Tottenham Hotspur F.C."),
                row("Q2", "1992-07-08", "9", "Tottenham Hotspur F.C.")), son("Tottenham Hotspur FC"))).isNull();
        assertThat(PlayerPhotoSyncService.pickNumber(
                List.of(row("Q1", "1992-07-08", "100", "Tottenham Hotspur F.C.")), son("Tottenham Hotspur FC"))).isNull();

        Player noDob = player(2, "Son Heung-min", "Offence", "Korea Republic", null);
        ReflectionTestUtils.setField(noDob, "teamName", "Tottenham Hotspur FC");
        assertThat(PlayerPhotoSyncService.pickNumber(
                List.of(row("Q1", "1992-07-08", "7", "Tottenham Hotspur F.C.")), noDob)).isNull();
    }

    @Test
    @DisplayName("팀 이름 정리: 꼬리(FC · CF · 1. · 04) · 악센트 · 기호 제거")
    void teamKey() {
        assertThat(PlayerPhotoSyncService.teamKey("Tottenham Hotspur F.C.")).isEqualTo("tottenham hotspur");
        assertThat(PlayerPhotoSyncService.teamKey("Real Madrid CF")).isEqualTo("real madrid");
        assertThat(PlayerPhotoSyncService.teamKey("1. FC Köln")).isEqualTo("koln");
        assertThat(PlayerPhotoSyncService.teamKey("Bayer 04 Leverkusen")).isEqualTo("bayer leverkusen");
        assertThat(PlayerPhotoSyncService.teamKey("Paris Saint-Germain FC")).isEqualTo("paris saint germain");
        assertThat(PlayerPhotoSyncService.teamKey(null)).isEmpty();
    }

    @Test
    @DisplayName("같은 팀 판단: 단어 단위로만 (roma ≠ romania), 대표팀 제외")
    void sameTeam() {
        assertThat(PlayerPhotoSyncService.sameTeam("roma", List.of("roma"))).isTrue();
        assertThat(PlayerPhotoSyncService.sameTeam("bayern munchen", List.of("bayern"))).isTrue();
        assertThat(PlayerPhotoSyncService.sameTeam("romania national team", List.of("roma"))).isFalse();
        assertThat(PlayerPhotoSyncService.sameTeam("manchester united", List.of("manchester city"))).isFalse();
        assertThat(PlayerPhotoSyncService.sameTeam("", List.of("roma"))).isFalse();
    }

    @Test
    @DisplayName("이적(스쿼드 동기화에서 팀이 바뀜)하면 예전 등번호를 비우고 다시 찾게, 같은 팀이면 그대로")
    void transferClearsNumber() {
        Team spurs = team(1, "Tottenham Hotspur FC");
        Team lafc = team(2, "Los Angeles FC");
        Player p = player(3, "Son Heung-min", "Offence", "Korea Republic", spurs);
        LocalDateTime now = LocalDateTime.of(2026, 12, 3, 15, 0);
        p.markShirtNumber(7, now);

        p.update("Son Heung-min", "Offence", null, "Korea Republic", null, spurs, null, null, now);
        assertThat(p.getShirtNumber()).isEqualTo(7);

        p.update("Son Heung-min", "Offence", null, "Korea Republic", null, lafc, null, null, now);
        assertThat(p.getShirtNumber()).isNull();
        assertThat(p.getShirtNumberCheckedAt()).isNull();

        p.update("Son Heung-min", "Offence", 7, "Korea Republic", null, lafc, null, null, now);   // API 가 주면 그 번호
        assertThat(p.getShirtNumber()).isEqualTo(7);
    }
}
