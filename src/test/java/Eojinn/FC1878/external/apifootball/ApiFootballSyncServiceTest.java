package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.apifootball.ApiFootballDtos.*;
import Eojinn.FC1878.player.PlayerDetailStat.DetailTotals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.test.util.ReflectionTestUtils;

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
    @DisplayName("선수 목록 → 이름 열쇠 목록: 순서 · 하이픈이 달라도 같은 열쇠, 같은 이름이 여럿이면 함께 (그때는 맞추지 않음)")
    void nameIndex() {
        var team = Eojinn.FC1878.support.TestEntities.team(1, "Spurs");
        var index = ApiFootballSyncService.index(List.of(
                Eojinn.FC1878.support.TestEntities.player(1, "Son Heung-min", "Left Winger", "Korea Republic", team),
                Eojinn.FC1878.support.TestEntities.player(2, "Danny Ward", "Goalkeeper", "Wales", team),
                Eojinn.FC1878.support.TestEntities.player(3, "Danny Ward", "Centre-Forward", "England", team)));
        assertThat(index.get(ApiFootballSyncService.key("Heung-Min Son"))).hasSize(1);
        assertThat(index.get(ApiFootballSyncService.key("Danny Ward"))).hasSize(2);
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
    @DisplayName("진행 상황: 팀 목록 → 팀마다 마지막 페이지(전체와 page 3 제한 중 작은 쪽)까지 → 다음 팀, 마지막 팀이면 끝낸 시각")
    void syncProgress() {
        ApiFootballSync s = ApiFootballSync.start(null, 2024);
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 12, 0);
        assertThat(s.inProgress()).isFalse();
        assertThat(s.currentTeam()).isNull();

        s.teamsLoaded(List.of(33, 40), now);
        assertThat(s.inProgress()).isTrue();
        assertThat(s.currentTeam()).isEqualTo(33);
        assertThat(s.progressPercent()).isZero();

        s.pageDone(1, 2, 3, now);                 // 33번 팀 1/2 페이지
        assertThat(s.getNextPage()).isEqualTo(2);
        assertThat(s.currentTeam()).isEqualTo(33);

        s.pageDone(2, 2, 3, now);                 // 33번 팀 끝 → 40번 팀
        assertThat(s.currentTeam()).isEqualTo(40);
        assertThat(s.getNextPage()).isEqualTo(1);
        assertThat(s.progressPercent()).isEqualTo(50);

        s.pageDone(1, 5, 1, now);                 // 전체 5페이지라도 최대 1페이지까지만 → 마지막 팀 끝
        assertThat(s.inProgress()).isFalse();
        assertThat(s.getCompletedAt()).isEqualTo(now);
        assertThat(s.progressPercent()).isNull();
    }

    @Test
    @DisplayName("오류가 나도 어디까지 받았는지는 그대로 (하루 쉬고 이어서), 팀이 없으면 바로 끝")
    void syncFailureKeepsPosition() {
        ApiFootballSync s = ApiFootballSync.start(null, 2024);
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 12, 0);
        s.teamsLoaded(List.of(1, 2, 3), now);
        s.pageDone(1, 1, 3, now);
        s.failed("plan: limit");
        assertThat(s.getLastError()).isEqualTo("plan: limit");
        assertThat(s.currentTeam()).isEqualTo(2);
        s.pageDone(1, 1, 3, now);
        assertThat(s.getLastError()).isNull();

        ApiFootballSync empty = ApiFootballSync.start(null, 2024);
        empty.teamsLoaded(List.of(), now);
        assertThat(empty.inProgress()).isFalse();
        assertThat(empty.getCompletedAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("연결 실패(요청이 안 닿음)만 unreachable, API-Football 이 보낸 오류 · HTTP 오류는 아님")
    void unreachable() {
        assertThat(new ApiFootballClient.PageResult(null, null, ApiFootballClient.UNREACHABLE).unreachable()).isTrue();
        assertThat(new ApiFootballClient.TeamsResult(List.of(), null, ApiFootballClient.UNREACHABLE).unreachable()).isTrue();
        assertThat(new ApiFootballClient.PageResult(null, 80, "plan: limit").unreachable()).isFalse();
        assertThat(new ApiFootballClient.PageResult(null, null, "HTTP 500").unreachable()).isFalse();
        assertThat(new ApiFootballClient.TeamsResult(List.of(1), 80, null).unreachable()).isFalse();
    }

    @Test
    @DisplayName("하루 건너뛰기: API-Football 이 보낸 오류는 24시간 쉼, 연결 실패는 바로 다시, 하루가 지나면 다시")
    void skipForError() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 27, 9, 0);
        ApiFootballSync s = ApiFootballSync.start(null, 2024);
        assertThat(ApiFootballSyncService.skipForError(s, now)).isFalse();     // 오류 없음

        s.failed("plan: Free plans are limited");
        ReflectionTestUtils.setField(s, "updatedAt", now.minusHours(10));
        assertThat(ApiFootballSyncService.skipForError(s, now)).isTrue();      // 하루 안에 난 진짜 오류
        ReflectionTestUtils.setField(s, "updatedAt", now.minusHours(25));
        assertThat(ApiFootballSyncService.skipForError(s, now)).isFalse();     // 하루 지남

        s.failed(ApiFootballClient.UNREACHABLE);                               // 예전 코드가 남긴 연결 실패
        ReflectionTestUtils.setField(s, "updatedAt", now.minusHours(1));
        assertThat(ApiFootballSyncService.skipForError(s, now)).isFalse();
    }

    @Test
    @DisplayName("설정: 빈 값은 기본값, 키에 예시 문구가 있으면 시작할 때 오류")
    void properties() {
        ApiFootballProperties p = new ApiFootballProperties(true, null, " abc123 ", null, null, null, null, null, null, null);
        assertThat(p.baseUrl()).isEqualTo("https://v3.football.api-sports.io");
        assertThat(p.key()).isEqualTo("abc123");
        assertThat(p.dailyLimit()).isEqualTo(90);
        assertThat(p.maxPages()).isEqualTo(3);
        assertThat(p.leagues()).isEmpty();
        assertThat(p.active()).isTrue();
        assertThat(new ApiFootballProperties(false, null, "abc", null, null, null, null, null, null, null).active()).isFalse();
        assertThat(new ApiFootballProperties(true, null, "", null, null, null, null, null, null, null).active()).isFalse();
        assertThatThrownBy(() -> new ApiFootballProperties(true, null, "API-Football_키", null, null, null, null, null, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("받을 시즌: 대회별 지정 → 설정한 시즌 → 둘 다 없으면 이번 시즌")
    void seasonFor() {
        ApiFootballProperties p = new ApiFootballProperties(true, null, "abc", null, null, null, null, 2024, Map.of(2000, 2022), null);
        assertThat(p.seasonFor(2000, 2026)).isEqualTo(2022);
        assertThat(p.seasonFor(2021, 2026)).isEqualTo(2024);
        assertThat(new ApiFootballProperties(true, null, "abc", null, null, null, null, null, null, null).seasonFor(2021, 2026)).isEqualTo(2026);
    }
}
