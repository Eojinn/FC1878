package Eojinn.FC1878.player;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static Eojinn.FC1878.support.TestEntities.player;
import static org.assertj.core.api.Assertions.assertThat;

/** 선수 사진: 위키미디어 주소 만들기, Wikidata 값 → 파일 이름, 생년월일이 맞는 한 사람일 때만 사진 고르기 */
class PlayerPhotoTest {

    private static final String SON_IMG = "http://commons.wikimedia.org/wiki/Special:FilePath/Son%20Heung-min%202018.jpg";

    @Test
    @DisplayName("Wikidata 사진 값에서 파일 이름 꺼내기 (%20 · _ → 공백, + 는 그대로)")
    void fileName() {
        assertThat(PlayerPhoto.fileName(SON_IMG)).isEqualTo("Son Heung-min 2018.jpg");
        assertThat(PlayerPhoto.fileName("http://commons.wikimedia.org/wiki/Special:FilePath/A_B+C.png")).isEqualTo("A B+C.png");
        assertThat(PlayerPhoto.fileName("")).isNull();
        assertThat(PlayerPhoto.fileName(null)).isNull();
    }

    @Test
    @DisplayName("파일 이름 → 줄인 이미지 주소 · 출처 페이지 (공백은 _ , 한글 · 특수문자는 인코딩)")
    void urls() {
        assertThat(PlayerPhoto.url("Son Heung-min 2018.jpg", 96))
                .isEqualTo("https://commons.wikimedia.org/wiki/Special:FilePath/Son_Heung-min_2018.jpg?width=96");
        assertThat(PlayerPhoto.page("Son Heung-min 2018.jpg"))
                .isEqualTo("https://commons.wikimedia.org/wiki/File:Son_Heung-min_2018.jpg");
        assertThat(PlayerPhoto.url("손흥민 (1).jpg", 96)).contains("%EC%86%90").contains("%281%29").doesNotContain(" ");
        assertThat(PlayerPhoto.url(null, 96)).isNull();
        assertThat(PlayerPhoto.page(null)).isNull();
    }

    @Test
    @DisplayName("고르기: 생년월일이 같은 한 사람이면 그 사진 (한 사람이 여러 장이면 첫 장)")
    void pickSamePerson() {
        Player son = withDob(player(1, "Son Heung-min", "Offence", "Korea Republic", null), "1992-07-08");
        List<Map<String, String>> candidates = List.of(
                row("Q1", SON_IMG, "1992-07-08T00:00:00Z"),
                row("Q1", "http://commons.wikimedia.org/wiki/Special:FilePath/Son2.jpg", "1992-07-08T00:00:00Z"),
                row("Q2", "http://commons.wikimedia.org/wiki/Special:FilePath/Other.jpg", "1990-01-01T00:00:00Z"));

        assertThat(PhotoPick.pick(candidates, son)).isEqualTo("Son Heung-min 2018.jpg");
    }

    @Test
    @DisplayName("안 고름: 생년월일을 모르거나, 맞는 사람이 없거나, 같은 날 태어난 동명이인이 둘")
    void pickNone() {
        Player noDob = player(2, "John Smith", "Defence", "England", null);
        Player p = withDob(player(3, "John Smith", "Defence", "England", null), "1995-05-05");
        List<Map<String, String>> others = List.of(row("Q1", SON_IMG, "1990-01-01T00:00:00Z"), row("Q2", SON_IMG, null));
        List<Map<String, String>> twins = List.of(row("Q1", SON_IMG, "1995-05-05T00:00:00Z"),
                row("Q2", "http://commons.wikimedia.org/wiki/Special:FilePath/B.jpg", "1995-05-05T00:00:00Z"));

        assertThat(PhotoPick.pick(others, noDob)).isNull();
        assertThat(PhotoPick.pick(others, p)).isNull();
        assertThat(PhotoPick.pick(twins, p)).isNull();
        assertThat(PhotoPick.pick(List.of(), p)).isNull();
    }

    @Test
    @DisplayName("사진 기록: 찾으면 저장, 못 찾으면 기존 사진은 그대로 두고 확인 시각만")
    void markPhoto() {
        Player p = player(4, "Son Heung-min", "Offence", "Korea Republic", null);
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 1, 12, 0);
        p.markPhoto("Son.jpg", t1);
        p.markPhoto(null, t1.plusDays(90));

        assertThat(p.getPhoto()).isEqualTo("Son.jpg");
        assertThat(p.getPhotoCheckedAt()).isEqualTo(t1.plusDays(90));
        assertThat(p.photoUrl(PlayerPhoto.SMALL)).endsWith("Son.jpg?width=" + PlayerPhoto.SMALL);
    }

    /** 선수에게 생년월일 넣기 */
    private static Player withDob(Player p, String dob) {
        org.springframework.test.util.ReflectionTestUtils.setField(p, "dateOfBirth", LocalDate.parse(dob));
        return p;
    }

    /** Wikidata 조회 결과 한 줄을 테스트용으로 만들기 (사람, 사진, 생년월일) */
    private static Map<String, String> row(String person, String img, String dob) {
        Map<String, String> m = new java.util.HashMap<>();
        m.put("p", person);
        m.put("img", img);
        if (dob != null) m.put("dob", dob);
        return m;
    }

    /** PlayerPhotoSyncService.pick 을 테스트에서 부르기 쉽게 */
    private static final class PhotoPick {
        /** 테스트에서 package-private 메서드를 부를 수 있게 이어 주는 도우미 */
        static String pick(List<Map<String, String>> candidates, Player p) {
            return PlayerPhotoSyncService.pick(candidates, p);
        }
    }
}