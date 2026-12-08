package Eojinn.FC1878.support;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.player.Player;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

/**
 * 단위 테스트용 엔티티 만들기 (DB 없이). id 는 DB 가 채우는 값이라 리플렉션으로 넣음.
 */
public final class TestEntities {

    /** 도구 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private TestEntities() {
    }

    /** 엔티티에 id 를 직접 넣기 (DB 없이 테스트하려고) */
    public static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    /** 테스트용 리그 */
    public static League league(long id, int externalId, String name) {
        return withId(League.of(externalId, name, "England", null), id);
    }

    /** 테스트용 팀 */
    public static Team team(long id, String name) {
        return withId(Team.of((int) id, name, null), id);
    }

    /** 테스트용 경기 (상태 · 점수 · 킥오프 시각 지정) */
    public static Fixture fixture(long id, League league, Team home, Team away, FixtureStatus status,
                                  Integer homeScore, Integer awayScore, LocalDateTime kickoffAt) {
        Fixture f = withId(Fixture.of((int) id, league, home, away, 2026), id);
        f.updateState("Regular Season - 13", kickoffAt, status, null, homeScore, awayScore, null, null);
        return f;
    }

    /** 테스트용 회원 */
    public static Member member(long id, String nickname) {
        return withId(Member.create(nickname + "@test.com", "encoded", nickname), id);
    }

    /** 테스트용 선수 */
    public static Player player(long id, String name, String position, String nationality, Team team) {
        Player p = withId(Player.create((int) id), id);
        p.update(name, position, null, nationality, null, team, team == null ? null : team.getName(), null, LocalDateTime.now());
        return p;
    }
}
