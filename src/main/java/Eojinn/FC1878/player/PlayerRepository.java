package Eojinn.FC1878.player;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 선수 DB 조회 */
public interface PlayerRepository extends JpaRepository<Player, Long> {

    /** football-data.org 선수 id 로 찾기 */
    Optional<Player> findByExternalId(Integer externalId);

    /** 한 팀의 선수들 */
    List<Player> findByTeamId(Long teamId);

    /**
     * 팀빌더 "인기 선수": 그 포지션에서 골 + 도움이 많은 순 → 출전이 많은 순 → 사진 있는 선수 먼저.
     * (골키퍼 · 수비수는 기록이 거의 없어서 사진이 있는 유명 선수가 앞으로 옴)
     */
    @Query("""
            select p from Player p left join PlayerStat s on s.player = p
            where p.role = :role
            group by p
            order by coalesce(sum(s.goals), 0) + coalesce(sum(s.assists), 0) desc,
                     coalesce(sum(s.playedMatches), 0) desc,
                     case when p.photo is null then 1 else 0 end,
                     p.id
            """)
    List<Player> findPopular(@Param("role") String role, Pageable pageable);

    /** football-data.org 선수 id 목록으로 한꺼번에 찾기 */
    List<Player> findByExternalIdIn(java.util.Collection<Integer> externalIds);

    /**
     * 이름 검색 (대소문자·하이픈·띄어쓰기 무시, 단어 순서 무관, 한글 이름 포함)
     * compact: 공백·하이픈을 뺀 검색어 / t1~t3: 단어별 (없으면 null) / 예) "minjae kim" → "Kim Min-Jae" 도 찾음
     */
    @Query("""
            select p from Player p left join fetch p.team
            where lower(replace(replace(p.name, '-', ''), ' ', '')) like concat('%', :compact, '%')
               or (lower(replace(p.name, '-', '')) like concat('%', :t1, '%')
                   and (:t2 is null or lower(replace(p.name, '-', '')) like concat('%', :t2, '%'))
                   and (:t3 is null or lower(replace(p.name, '-', '')) like concat('%', :t3, '%')))
               or replace(p.koreanName, ' ', '') like concat('%', :compact, '%')
            order by case when lower(p.name) like concat(:t1, '%') or p.koreanName like concat(:compact, '%') then 0 else 1 end,
                     p.name
            """)
    List<Player> search(@Param("compact") String compact, @Param("t1") String t1, @Param("t2") String t2,
                        @Param("t3") String t3, Pageable pageable);

    /** 한글 이름을 아직 안 찾아봤거나, 못 찾은 지 오래된 선수 */
    @Query("""
            select p from Player p
            where p.koreanName is null and (p.koreanNameCheckedAt is null or p.koreanNameCheckedAt < :before)
            order by p.koreanNameCheckedAt asc nulls first, p.id
            """)
    List<Player> findNeedingKoreanName(@Param("before") LocalDateTime before, Pageable pageable);

    /**
     * 사진 · 등번호(Wikidata)를 찾을 선수:
     * 사진을 아직 안 찾아봤거나 못 찾은 지 missingBefore · 찾은 지 foundBefore 보다 오래됐거나,
     * 등번호를 아직 안 찾아봤거나(이적하면 다시 비워짐) 찾아본 지 missingBefore 보다 오래된 선수
     */
    @Query("""
            select p from Player p
            where p.photoCheckedAt is null
               or (p.photo is null and p.photoCheckedAt < :missingBefore)
               or p.photoCheckedAt < :foundBefore
               or p.shirtNumberCheckedAt is null
               or p.shirtNumberCheckedAt < :missingBefore
            order by p.photoCheckedAt asc nulls first, p.shirtNumberCheckedAt asc nulls first, p.id
            """)
    List<Player> findNeedingPhoto(@Param("missingBefore") LocalDateTime missingBefore,
                                  @Param("foundBefore") LocalDateTime foundBefore, Pageable pageable);

    /** 사진은 있는데 얼굴 위치를 아직 안 찾은 선수 (얼굴 인식을 넣기 전에 찾은 사진 등) */
    @Query("select p from Player p where p.photo is not null and p.photoRatio is null order by p.id")
    List<Player> findNeedingFace(Pageable pageable);

    /** 등번호가 없고, 아직 안 찾아봤거나 찾아본 지 오래된 선수 */
    @Query("""
            select p from Player p
            where p.shirtNumber is null and (p.shirtNumberCheckedAt is null or p.shirtNumberCheckedAt < :before)
            order by p.shirtNumberCheckedAt asc nulls first, p.id
            """)
    List<Player> findNeedingShirtNumber(@Param("before") LocalDateTime before, Pageable pageable);

    /** 이 시각 이후 한 번도 동기화되지 않은 선수 지우기 (더 이상 스쿼드에 없는 선수 정리). @return 지운 수 */
    @Modifying
    @Query("delete from Player p where p.syncedAt < :before")
    int deleteNotSyncedSince(@Param("before") LocalDateTime before);
}