package Eojinn.FC1878.player;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 선수 기록 DB 조회 */
public interface PlayerStatRepository extends JpaRepository<PlayerStat, Long> {

    /** 선수 · 대회 · 시즌으로 기록 한 줄 찾기 */
    Optional<PlayerStat> findByPlayerIdAndLeagueIdAndSeason(Long playerId, Long leagueId, Integer season);

    /** 한 선수의 모든 기록 (최근 시즌, 골 많은 순) */
    @Query("select s from PlayerStat s join fetch s.league where s.player.id = :playerId order by s.season desc, s.goals desc")
    List<PlayerStat> findByPlayer(@Param("playerId") Long playerId);

    /** 여러 선수의 한 시즌 기록 */
    @Query("select s from PlayerStat s join fetch s.league where s.player.id in :playerIds and s.season = :season")
    List<PlayerStat> findByPlayersAndSeason(@Param("playerIds") Collection<Long> playerIds, @Param("season") Integer season);

    /** 선수별 출전 수 합계 (팀빌더에서 팀을 불러올 때 많이 뛴 선수부터) */
    @Query("select s.player.id as playerId, sum(coalesce(s.playedMatches, 0)) as played from PlayerStat s where s.player.id in :ids group by s.player.id")
    List<PlayedCount> sumPlayed(@Param("ids") Collection<Long> ids);

    /** 선수별 출전 수 합계 결과 한 줄 */
    interface PlayedCount {
        /** 선수 id */
        Long getPlayerId();
        /** 출전 수 합계 */
        Long getPlayed();
    }

    /** 이 대회에서 기록이 있는 가장 최근 시즌 (없으면 null) */
    @Query("select max(s.season) from PlayerStat s where s.league.id = :leagueId")
    Integer findLatestSeason(@Param("leagueId") Long leagueId);

    /** 득점 · 도움 순위용: 대회 · 시즌의 선수 기록 전부 (무료 플랜 기준 최대 100명) */
    @Query("select s from PlayerStat s join fetch s.player left join fetch s.team where s.league.id = :leagueId and s.season = :season")
    List<PlayerStat> findByLeagueAndSeason(@Param("leagueId") Long leagueId, @Param("season") Integer season);
}
