package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.apifootball.ApiFootballDtos.*;
import Eojinn.FC1878.player.PlayerDetailStat.DetailTotals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** API-Football 선수 기록 합치기 · 이름 맞추기 · 진행 상황 · 설정 테스트 (DB 없이) */
class ApiFootballSyncServiceTest {

    private static Statistics stat(int leagueId, String team, int apps, int minutes, String rating, int tackles,
                                   Integer red, Integer yellowRed, Integer saves) {
        return new Statistics(new TeamInfo(1, team, "logo-" + team), new LeagueInfo(leagueId, "League", 2026),
                new Games(apps, apps, minutes, "Defender", rating), new Shots(3, 1), new Goals(1, null, 2, saves),
                new Passes(500, 7), new Tackles(tackles, 2, 9), new Duels(60, 35), new Dribbles(5, 3),
                new Fouls(4, 6), new Cards(2, yellowRed, red), new Penalty(null));
    }

    private static PlayerEntry entry(List<Statistics> stats) {
        return new PlayerEntry(new PlayerInfo(7, "H. Son", "Heung-Min", "Son", "Korea Republic", "photo.png"), stats);
    }

    @Test
    @DisplayName("이 리그 기록만 더하고, 팀은 마지막 줄, 평점은 출전 경기로 가중 평균, 퇴장은 경고 누적 포함")
    void aggregate() {
        DetailTotals t = ApiFootballSyncService.aggregate(entry(List.of(
                stat(39, "Spurs", 10, 900, "7.0", 20, 0, 1, null),
                stat(2, "Spurs", 6, 540, "8.0", 99, 0, 0, null),      // 다른 대회(챔스): 빼야 함
                stat(39, "LAFC", 5, 400, "8.5", 10, 1, 0, null))), 39);

        assertThat(t).isNotNull();
        assertThat(t.name()).isEqualTo("Heung-Min Son");
        assertThat(t.teamName()).isEqualTo("LAFC");
        assertThat(t.appearances()).isEqualTo(15);
        assertThat(t.minutes()).isEqualTo(1300);
        assertThat(t.tackles()).isEqualTo(30);
        assertThat(t.redCards()).isEqualTo(2);
        assertThat(t.rating()).isEqualTo(7.5);   // (7.0×10 + 8.5×5) / 15
        assertThat(t.position()).isEqualTo("Defender");
        assertThat(t.saves()).isNull();
    }

    @Test
    @DisplayName("이 리그에서 출전이 없으면 저장하지 않음 (null)")
    void noAppearances() {
        assertThat(ApiFootballSyncService.aggregate(entry(List.of(stat(39, "Spurs", 0, 0, null, 0, 0, 0, null))), 39)).isNull();
        assertThat(ApiFootballSyncService.aggregate(entry(List.of(stat(2, "Spurs", 4, 360, "7", 1, 0, 0, null))), 39)).isNull();
        assertThat(ApiFootballSyncService.aggregate(entry(null), 39)).isNull();
    }

    @Test
    @DisplayName("평점 문자열: 숫자가 아니거나 범위 밖이면 null")
    void parseRating() {
        assertThat(ApiFootballSyncService.parseRating("7.233333")).isEqualTo(7.233333);
        assertThat(ApiFootballSyncService.parseRating(null)).isNull();
        assertThat(ApiFootballSyncService.parseRating("abc")).isNull();
        assertThat(ApiFootballSyncService.parseRating("0")).isNull();
    }

    @Test
    @DisplayName("이름 열쇠: 순서 · 하이픈 · 악센트 · 대소문자가 달라도 같고, 줄인 이름(H. Son)은 쓰지 않음")
    void nameKeys() {
        assertThat(ApiFootballSyncService.key("Son Heung-min")).isEqualTo(ApiFootballSyncService.key("Heung-Min Son"));
        assertThat(ApiFootballSyncService.key("Kylian Mbappé")).isEqualTo(ApiFootballSyncService.key("kylian mbappe"));
        assertThat(ApiFootballSyncService.key("  ")).isNull();

        List<String> keys = ApiFootballSyncService.nameKeys("Lionel Andrés", "Messi", "L. Messi");
        assertThat(keys).containsExactly("andres lionel messi", "lionel messi");
        assertThat(ApiFootballSyncService.nameKeys(null, null, "Pedri")).containsExactly("pedri");
    }

    @Test
    @DisplayName("errors: 빈 배열 · 빈 객체는 문제 없음, 내용이 있으면 한 줄 글")
    void errorText() {
        assertThat(ApiFootballClient.errorText(List.of())).isNull();
        assertThat(ApiFootballClient.errorText(Map.of())).isNull();
        assertThat(ApiFootballClient.errorText(Map.of("plan", "Free plans do not have access to this season.")))
                .isEqualTo("plan: Free plans do not have access to this season.");
    }

    @Test
    @DisplayName("진행 상황: 마지막 페이지를 받으면 끝낸 시각을 적고 처음으로, 오류면 처음부터")
    void syncProgress() {
        ApiFootballSync s = ApiFootballSync.start(null, 2026);
        LocalDateTime now = LocalDateTime.of(2026, 12, 18, 12, 0);
        assertThat(s.inProgress()).isFalse();

        s.pageDone(1, 4, now);
        assertThat(s.getNextPage()).isEqualTo(2);
        assertThat(s.progressPercent()).isEqualTo(25);
        assertThat(s.getCompletedAt()).isNull();

        s.pageDone(4, 4, now);
        assertThat(s.getNextPage()).isEqualTo(1);
        assertThat(s.getCompletedAt()).isEqualTo(now);
        assertThat(s.progressPercent()).isNull();

        s.pageDone(1, 4, now);
        s.failed("plan: no access");
        assertThat(s.getNextPage()).isEqualTo(1);
        assertThat(s.getLastError()).isEqualTo("plan: no access");
    }

    @Test
    @DisplayName("설정: 빈 값은 기본값, 키에 예시 문구가 있으면 시작할 때 오류")
    void properties() {
        ApiFootballProperties p = new ApiFootballProperties(true, null, " abc123 ", null, null, null, null, null, null);
        assertThat(p.baseUrl()).isEqualTo("https://v3.football.api-sports.io");
        assertThat(p.key()).isEqualTo("abc123");
        assertThat(p.dailyLimit()).isEqualTo(90);
        assertThat(p.leagues()).isEmpty();
        assertThat(p.active()).isTrue();
        assertThat(new ApiFootballProperties(false, null, "abc", null, null, null, null, null, null).active()).isFalse();
        assertThat(new ApiFootballProperties(true, null, "", null, null, null, null, null, null).active()).isFalse();
        assertThatThrownBy(() -> new ApiFootballProperties(true, null, "API-Football_키", null, null, null, null, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("받을 시즌: 대회별 지정 → 설정한 시즌 → 둘 다 없으면 이번 시즌")
    void seasonFor() {
        ApiFootballProperties p = new ApiFootballProperties(true, null, "abc", null, null, null, null, 2024, Map.of(2000, 2022));
        assertThat(p.seasonFor(2000, 2026)).isEqualTo(2022);
        assertThat(p.seasonFor(2021, 2026)).isEqualTo(2024);
        assertThat(new ApiFootballProperties(true, null, "abc", null, null, null, null, null, null).seasonFor(2021, 2026)).isEqualTo(2026);
    }
}
