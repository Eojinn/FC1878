package Eojinn.FC1878.external.apifootball;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiFootballSyncRepository extends JpaRepository<ApiFootballSync, Long> {

    Optional<ApiFootballSync> findByLeagueIdAndSeason(Long leagueId, Integer season);
}
