package Eojinn.FC1878.football.repository;

import Eojinn.FC1878.football.domain.League;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** 리그 DB 조회 */
public interface LeagueRepository extends JpaRepository<League, Long> {
    /** football-data.org 대회 id 로 찾기 */
    Optional<League> findByExternalId(Integer externalId);
}
