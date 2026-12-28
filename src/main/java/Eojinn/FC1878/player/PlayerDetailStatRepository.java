package Eojinn.FC1878.player;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerDetailStatRepository extends JpaRepository<PlayerDetailStat, Long> {

    Optional<PlayerDetailStat> findByLeagueIdAndSeasonAndApiPlayerId(Long leagueId, Integer season, Integer apiPlayerId);

    /** 리그 · 시즌의 세부 기록 전부 (사이트 선수도 같이 불러옴: 한글 이름 · 사진) */
    @Query("select s from PlayerDetailStat s left join fetch s.player where s.league.id = :leagueId and s.season = :season")
    List<PlayerDetailStat> findByLeagueAndSeason(@Param("leagueId") Long leagueId, @Param("season") Integer season);

    /** 세부 기록이 있는 가장 최근 시즌 (없으면 null) */
    @Query("select max(s.season) from PlayerDetailStat s where s.league.id = :leagueId")
    Integer latestSeason(@Param("leagueId") Long leagueId);

    /** 클럽 대회 세부 기록의 팀 로고 주소 (주소 속 API-Football 팀 ID 로 스쿼드 · 등번호를 받을 팀을 정함) */
    @Query("select distinct s.teamLogoUrl from PlayerDetailStat s where s.teamLogoUrl is not null and s.league.externalId not in :excluded")
    List<String> teamLogos(@Param("excluded") Collection<Integer> excluded);

    /** 사이트 선수와 이어진 세부 기록 전부 (API-Football 선수 ID → 사이트 선수) */
    @Query("select s from PlayerDetailStat s join fetch s.player")
    List<PlayerDetailStat> findMatched();
}
