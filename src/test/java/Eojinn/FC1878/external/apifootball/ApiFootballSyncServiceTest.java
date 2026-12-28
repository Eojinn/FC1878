package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.external.apifootball.ApiFootballDtos.*;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerDetailStat.DetailTotals;
import Eojinn.FC1878.support.TestEntities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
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

    // ---------- 스쿼드 · 등번호 ----------

    private static Player sitePlayer(long id, String name, String dob, Eojinn.FC1878.football.domain.Team team) {
        Player p = TestEntities.player(id, name, "Offence", "Egypt", team);
        if (dob != null) ReflectionTestUtils.setField(p, "dateOfBirth", LocalDate.parse(dob));
        return p;
    }

    @Test
    @DisplayName("팀 로고 주소 → API-Football 팀 ID (다른 주소면 null)")
    void teamIdFromLogo() {
        assertThat(ApiFootballSyncService.teamIdFromLogo("https://media.api-sports.io/football/teams/40.png")).isEqualTo(40);
        assertThat(ApiFootballSyncService.teamIdFromLogo("https://crests.football-data.org/64.png")).isNull();
        assertThat(ApiFootballSyncService.teamIdFromLogo(null)).isNull();
    }

    @Test
    @DisplayName("스쿼드 이름: 줄인 이름은 머리글자 + 성, 줄이지 않은 이름은 열쇠가 같거나 낱말이 모두 들어 있음")
    void squadNameMatches() {
        assertThat(ApiFootballSyncService.squadNameMatches("M. Salah", "Mohamed Salah")).isTrue();
        assertThat(ApiFootballSyncService.squadNameMatches("T. Alexander-Arnold", "Trent Alexander-Arnold")).isTrue();
        assertThat(ApiFootballSyncService.squadNameMatches("Alisson Becker", "Alisson Ramsés Becker")).isTrue();
        assertThat(ApiFootballSyncService.squadNameMatches("Son Heung-Min", "Heung-min Son")).isTrue();
        assertThat(ApiFootballSyncService.squadNameMatches("Rodri", "Rodri")).isTrue();
        assertThat(ApiFootballSyncService.squadNameMatches("D. Núñez", "Darwin Nunez")).isTrue();

        assertThat(ApiFootballSyncService.squadNameMatches("J. Salah", "Mohamed Salah")).isFalse();   // 머리글자 다름
        assertThat(ApiFootballSyncService.squadNameMatches("M. Salah", "Salah")).isFalse();           // 머리글자에 맞는 낱말 없음
        assertThat(ApiFootballSyncService.squadNameMatches("Becker", "Alisson Becker")).isFalse();    // 한 낱말만으로는 안 맞춤
    }

    @Test
    @DisplayName("나이: ±1까지, 생년월일이나 나이를 모르면 통과")
    void ageMatches() {
        LocalDate today = LocalDate.of(2026, 12, 28);
        assertThat(ApiFootballSyncService.ageMatches(LocalDate.of(1992, 6, 15), 34, today)).isTrue();
        assertThat(ApiFootballSyncService.ageMatches(LocalDate.of(1992, 6, 15), 33, today)).isTrue();
        assertThat(ApiFootballSyncService.ageMatches(LocalDate.of(1992, 6, 15), 25, today)).isFalse();
        assertThat(ApiFootballSyncService.ageMatches(null, 25, today)).isTrue();
        assertThat(ApiFootballSyncService.ageMatches(LocalDate.of(1992, 6, 15), null, today)).isTrue();
    }

    @Test
    @DisplayName("스쿼드 선수 맞추기: 이어진 API 선수 ID → 이름 + 나이, 같은 머리글자 · 성이 둘이면 안 맞춤")
    void matchSquadPlayer() {
        var team = TestEntities.team(1, "Liverpool FC");
        LocalDate today = LocalDate.of(2026, 12, 28);
        Player salah = sitePlayer(10, "Mohamed Salah", "1992-06-15", team);
        Player older = sitePlayer(11, "Jordan Henderson", "1990-06-17", team);
        Player younger = sitePlayer(12, "Jake Henderson", "2006-01-01", team);
        List<Player> squad = List.of(salah, older, younger);

        assertThat(ApiFootballSyncService.matchSquadPlayer(new SquadPlayer(306, "M. Salah", 34, 11, "Attacker"),
                Map.of(), squad, today)).isSameAs(salah);
        // 이름이 달라도 세부 기록으로 이어진 ID 가 있으면 그 선수
        assertThat(ApiFootballSyncService.matchSquadPlayer(new SquadPlayer(306, "Mo", 34, 11, "Attacker"),
                Map.of(306, 10L), squad, today)).isSameAs(salah);
        // J. Henderson 둘 → 나이로 가름
        assertThat(ApiFootballSyncService.matchSquadPlayer(new SquadPlayer(1, "J. Henderson", 20, 8, "Midfielder"),
                Map.of(), squad, today)).isSameAs(younger);
        // 나이를 모르면 둘이라 안 맞춤
        assertThat(ApiFootballSyncService.matchSquadPlayer(new SquadPlayer(1, "J. Henderson", null, 8, "Midfielder"),
                Map.of(), squad, today)).isNull();
    }

    @Test
    @DisplayName("사이트 팀 고르기: 이어진 선수들이 가장 많이 속한 팀")
    void majorityTeam() {
        var a = TestEntities.team(1, "A");
        var b = TestEntities.team(2, "B");
        assertThat(ApiFootballSyncService.majorityTeam(List.of(
                sitePlayer(1, "X One", null, a), sitePlayer(2, "X Two", null, a), sitePlayer(3, "X Three", null, b)))).isEqualTo(1L);
        assertThat(ApiFootballSyncService.majorityTeam(List.of())).isNull();
    }

    @Test
    @DisplayName("스쿼드 차례: 안 받았거나 30일 지남, 하루 안에 오류면 쉼, 플랜 제한이면 전체 쉼")
    void squadDue() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 28, 12, 0);
        assertThat(ApiFootballSyncService.squadDue(null, now)).isTrue();

        ApiFootballSquad s = ApiFootballSquad.of(40);
        s.done("Liverpool", 30, 25, now.minusDays(3));
        assertThat(ApiFootballSyncService.squadDue(s, now)).isFalse();
        s.done("Liverpool", 30, 25, now.minusDays(31));
        assertThat(ApiFootballSyncService.squadDue(s, now)).isTrue();

        s.failed("plan: Free plans do not have access to this endpoint.");
        ReflectionTestUtils.setField(s, "updatedAt", now.minusHours(2));
        assertThat(ApiFootballSyncService.squadDue(s, now)).isFalse();
        assertThat(ApiFootballSyncService.planBlocked(s, now)).isTrue();
        ReflectionTestUtils.setField(s, "updatedAt", now.minusHours(30));
        assertThat(ApiFootballSyncService.planBlocked(s, now)).isFalse();
        assertThat(ApiFootballSyncService.squadDue(s, now)).isTrue();
    }

    @Test
    @DisplayName("등번호 우선순위: football-data > API-Football > Wikidata, 이적하면 비움")
    void shirtNumberPriority() {
        var team = TestEntities.team(1, "Liverpool FC");
        LocalDateTime now = LocalDateTime.of(2026, 12, 28, 12, 0);
        Player p = sitePlayer(10, "Mohamed Salah", "1992-06-15", team);

        p.markShirtNumber(10, now);                       // Wikidata
        assertThat(p.getShirtNumber()).isEqualTo(10);
        assertThat(p.markApiShirtNumber(11)).isTrue();     // API-Football 이 덮어씀
        assertThat(p.getShirtNumber()).isEqualTo(11);
        p.markShirtNumber(10, now);                       // Wikidata 는 API-Football 번호를 못 덮어씀
        assertThat(p.getShirtNumber()).isEqualTo(11);
        assertThat(p.markApiShirtNumber(0)).isFalse();     // 범위 밖

        p.update("Mohamed Salah", "Offence", 7, "Egypt", null, team, null, null, now);   // football-data 번호
        assertThat(p.getShirtNumber()).isEqualTo(7);
        assertThat(p.markApiShirtNumber(11)).isFalse();
        assertThat(p.getShirtNumber()).isEqualTo(7);
    }
}
