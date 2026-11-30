package Eojinn.FC1878.player;

import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.dto.FootballDtos.LeagueResponse;
import Eojinn.FC1878.football.dto.FootballDtos.TeamResponse;
import Eojinn.FC1878.football.repository.LeagueRepository;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * 대회별 득점 · 도움 순위.
 * football-data.org 무료 플랜의 "득점 순위(최대 100명)"를 저장해 둔 player_stat 으로 계산하므로,
 * 도움 순위는 득점 순위 100명 안에 든 선수 중에서 매겨짐 (골 없이 도움만 많은 선수는 빠질 수 있음).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderService {

    public enum Type { GOALS, ASSISTS }

    private static final int MAX_SIZE = 100;

    private final LeagueRepository leagueRepository;
    private final PlayerStatRepository statRepository;

    public LeadersResponse leaders(Long leagueId, Type type, Integer season, int size) {
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEAGUE_NOT_FOUND));
        Integer s = season != null ? season : statRepository.findLatestSeason(leagueId);
        if (s == null) return new LeadersResponse(LeagueResponse.from(league), type.name(), null, List.of());

        ToIntFunction<PlayerStat> goals = PlayerStat::getGoals;
        ToIntFunction<PlayerStat> assists = st -> st.getAssists() == null ? 0 : st.getAssists();
        ToIntFunction<PlayerStat> main = type == Type.GOALS ? goals : assists;
        ToIntFunction<PlayerStat> second = type == Type.GOALS ? assists : goals;
        // 같은 기록이면: 보조 기록 많은 순 → 경기 수 적은 순 → 이름
        Comparator<PlayerStat> order = Comparator.comparingInt(main).reversed()
                .thenComparing(Comparator.comparingInt(second).reversed())
                .thenComparingInt(st -> st.getPlayedMatches() == null ? Integer.MAX_VALUE : st.getPlayedMatches())
                .thenComparing(st -> st.getPlayer().getName(), Comparator.nullsLast(Comparator.naturalOrder()));

        List<PlayerStat> sorted = statRepository.findByLeagueAndSeason(leagueId, s).stream()
                .filter(st -> main.applyAsInt(st) > 0)
                .sorted(order)
                .limit(Math.max(1, Math.min(size, MAX_SIZE)))
                .toList();

        // 순위: 대표 기록(골 또는 도움)이 같으면 같은 순위 (1, 2, 2, 4 …)
        List<LeaderRow> rows = new ArrayList<>();
        int rank = 0;
        Integer prev = null;
        for (int i = 0; i < sorted.size(); i++) {
            PlayerStat st = sorted.get(i);
            int value = main.applyAsInt(st);
            if (prev == null || value != prev) rank = i + 1;
            prev = value;
            rows.add(toRow(rank, st));
        }
        return new LeadersResponse(LeagueResponse.from(league), type.name(), s, rows);
    }

    private LeaderRow toRow(int rank, PlayerStat st) {
        Player p = st.getPlayer();
        TeamResponse team = st.getTeam() != null ? TeamResponse.from(st.getTeam())
                : p.getTeamName() != null ? new TeamResponse(null, p.getTeamName(), p.getTeamLogoUrl(), null) : null;
        return new LeaderRow(rank, p.getId(), p.getName(), p.getKoreanName(), p.getRole(), p.getPosition(), p.getNationality(), team,
                st.getPlayedMatches(), st.getGoals(), st.getAssists(), st.getPenalties());
    }

    /** season: 2026 = 2026-27 시즌 (기록이 아직 없으면 null) */
    public record LeadersResponse(LeagueResponse league, String type, Integer season, List<LeaderRow> rows) {
    }

    /** role: GK · DF · MF · FW (모르면 null). team 의 id 가 null 이면 사이트에 팀 페이지가 없는 팀 */
    public record LeaderRow(int rank, Long playerId, String name, String koreanName, String role, String position, String nationality,
                            TeamResponse team, Integer played, int goals, Integer assists, Integer penalties) {
    }
}
