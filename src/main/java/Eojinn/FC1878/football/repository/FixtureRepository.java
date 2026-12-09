package Eojinn.FC1878.football.repository;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 경기 DB 조회 */
public interface FixtureRepository extends JpaRepository<Fixture, Long> {

    /** football-data.org 경기 id 로 찾기 (동기화할 때) */
    Optional<Fixture> findByExternalId(Integer externalId);

    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where f.kickoffAt >= :from and f.kickoffAt < :to
              and (:leagueId is null or f.league.id = :leagueId)
              and (:teamId is null or f.homeTeam.id = :teamId or f.awayTeam.id = :teamId)
            order by f.league.id, f.kickoffAt
            """)
    List<Fixture> search(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                         @Param("leagueId") Long leagueId, @Param("teamId") Long teamId);

    /** 경기 상세 (리그 · 두 팀 함께) */
    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where f.id = :id
            """)
    Optional<Fixture> findDetail(@Param("id") Long id);

    /** 이 상태이면서 아직 포인트 정산을 안 한 경기들 (끝난 경기 정산용) */
    List<Fixture> findByStatusAndSettledFalse(FixtureStatus status);

    /** 한 팀의 경기 (상태별). 최근 결과는 kickoffAt 내림차순 Pageable 로, 다음 경기는 오름차순으로 */
    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where (f.homeTeam.id = :teamId or f.awayTeam.id = :teamId) and f.status in :statuses
            """)
    List<Fixture> findByTeam(@Param("teamId") Long teamId,
                             @Param("statuses") java.util.Collection<FixtureStatus> statuses,
                             org.springframework.data.domain.Pageable pageable);

    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where f.status = :status and f.kickoffAt > :now
            order by f.kickoffAt
            """)
    List<Fixture> findUpcoming(@Param("status") FixtureStatus status, @Param("now") LocalDateTime now,
                               org.springframework.data.domain.Pageable pageable);

    /** 실시간 순위표 후보: 진행 중인 경기 + 최근에 끝난 경기 */
    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where f.league.id = :leagueId and f.season = :season
              and (f.status = Eojinn.FC1878.football.domain.FixtureStatus.LIVE
                   or (f.status = Eojinn.FC1878.football.domain.FixtureStatus.FINISHED and f.finishedAt >= :finishedSince))
            order by f.kickoffAt, f.id
            """)
    List<Fixture> findLiveTableCandidates(@Param("leagueId") Long leagueId, @Param("season") Integer season,
                                          @Param("finishedSince") LocalDateTime finishedSince);

    /** 한 리그 · 시즌의 경기 전부 (킥오프 순, 리그 · 두 팀 함께) — 조별리그 / 토너먼트 화면용 */
    @Query("""
            select f from Fixture f
              join fetch f.league join fetch f.homeTeam join fetch f.awayTeam
            where f.league.id = :leagueId and f.season = :season
            order by f.kickoffAt, f.id
            """)
    List<Fixture> findSeason(@Param("leagueId") Long leagueId, @Param("season") Integer season);
}
