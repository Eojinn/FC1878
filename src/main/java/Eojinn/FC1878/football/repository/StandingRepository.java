package Eojinn.FC1878.football.repository;

import Eojinn.FC1878.football.domain.Standing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** 순위표 DB 조회 */
public interface StandingRepository extends JpaRepository<Standing, Long> {

    /** 리그 · 시즌 · 팀으로 순위표 한 줄 찾기 (동기화할 때) */
    Optional<Standing> findByLeagueIdAndSeasonAndTeamId(Long leagueId, Integer season, Long teamId);

    /** 한 팀의 리그 순위 (최근 시즌 먼저) */
    @Query("""
            select s from Standing s join fetch s.league
            where s.team.id = :teamId
            order by s.season desc, s.league.id
            """)
    List<Standing> findByTeam(@Param("teamId") Long teamId);

    /** 한 리그 · 시즌의 순위표 전체 (조 → 순위 순, 팀 함께. 조가 없는 리그는 순위 순) */
    @Query("""
            select s from Standing s join fetch s.team
            where s.league.id = :leagueId and s.season = :season
            order by s.groupName, s.rank
            """)
    List<Standing> findTable(@Param("leagueId") Long leagueId, @Param("season") Integer season);

    /** 이 리그 순위표가 있는 가장 최근 시즌 (없으면 null) */
    @Query("select max(s.season) from Standing s where s.league.id = :leagueId")
    Integer findLatestSeason(@Param("leagueId") Long leagueId);
}
