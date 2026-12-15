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
 * 대회별 득점 · 도움 · 공격포인트 순위 (포지션별로도).
 * football-data.org 무료 플랜의 "득점 순위(최대 100명)"를 저장해 둔 player_stat 으로 계산하므로,
 * 도움 순위는 득점 순위 100명 안에 든 선수 중에서 매겨짐 (골 없이 도움만 많은 선수는 빠질 수 있음).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderService {

    /** 순위 종류: 득점 / 도움 / 공격포인트 (골 + 도움) */
    public enum Type { GOALS, ASSISTS, POINTS }

    /** 포지션 필터로 받는 값 (그 외 값은 전체) */
    private static final java.util.Set<String> ROLES = java.util.Set.of("GK", "DF", "MF", "FW");

    private static final int MAX_SIZE = 100;

    private final LeagueRepository leagueRepository;
    private final PlayerStatRepository statRepository;

    /** 리그 득점 · 도움 순위: 기록 순으로 정렬하고 같은 기록은 같은 순위, 한국 선수는 표 밖이어도 따로 모음 */
    public LeadersResponse leaders(Long leagueId, Type type, Integer season, int size) {
        return leaders(leagueId, type, season, size, null);
    }

    /**
     * role 을 주면 그 포지션(GK · DF · MF · FW) 선수만 모아서 순위를 다시 매김 (예: 수비수 득점 순위).
     * 그 외 값이나 null 이면 전체
     */
    public LeadersResponse leaders(Long leagueId, Type type, Integer season, int size, String role) {
        String roleFilter = role == null ? null : role.toUpperCase(java.util.Locale.ROOT);
        if (roleFilter != null && !ROLES.contains(roleFilter)) roleFilter = null;
        League league = leagueRepository.findById(leagueId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEAGUE_NOT_FOUND));
        Integer s = season != null ? season : statRepository.findLatestSeason(leagueId);
        if (s == null) return new LeadersResponse(LeagueResponse.from(league), type.name(), roleFilter, null, List.of(), List.of());

        ToIntFunction<PlayerStat> goals = PlayerStat::getGoals;
        ToIntFunction<PlayerStat> assists = st -> st.getAssists() == null ? 0 : st.getAssists();
        ToIntFunction<PlayerStat> points = st -> goals.applyAsInt(st) + assists.applyAsInt(st);
        ToIntFunction<PlayerStat> main = switch (type) {
            case GOALS -> goals;
            case ASSISTS -> assists;
            case POINTS -> points;
        };
        // 공격포인트가 같으면 골 많은 선수가 위
        ToIntFunction<PlayerStat> second = type == Type.GOALS ? assists : goals;
        // 같은 기록이면: 보조 기록 많은 순 → 경기 수 적은 순 → 이름
        Comparator<PlayerStat> order = Comparator.comparingInt(main).reversed()
                .thenComparing(Comparator.comparingInt(second).reversed())
                .thenComparingInt(st -> st.getPlayedMatches() == null ? Integer.MAX_VALUE : st.getPlayedMatches())
                .thenComparing(st -> st.getPlayer().getName(), Comparator.nullsLast(Comparator.naturalOrder()));

        String onlyRole = roleFilter;
        List<PlayerStat> sorted = statRepository.findByLeagueAndSeason(leagueId, s).stream()
                .filter(st -> main.applyAsInt(st) > 0)
                .filter(st -> onlyRole == null || onlyRole.equals(st.getPlayer().getRole()))
                .sorted(order)
                .toList();

        // 순위는 전체(최대 100명)로 매기고, 표에는 size 명만. 한국 선수는 표 밖이어도 따로 모아 줌
        // 순위: 대표 기록(골 또는 도움)이 같으면 같은 순위 (1, 2, 2, 4 …)
        int limit = Math.max(1, Math.min(size, MAX_SIZE));
        List<LeaderRow> rows = new ArrayList<>();
        List<LeaderRow> koreans = new ArrayList<>();
        int rank = 0;
        Integer prev = null;
        for (int i = 0; i < sorted.size(); i++) {
            PlayerStat st = sorted.get(i);
            int value = main.applyAsInt(st);
            if (prev == null || value != prev) rank = i + 1;
            prev = value;
            LeaderRow row = toRow(rank, st);
            if (i < limit) rows.add(row);
            if (row.korean()) koreans.add(row);
        }
        return new LeadersResponse(LeagueResponse.from(league), type.name(), onlyRole, s, rows, koreans);
    }

    /** football-data 국적 표기: "Korea Republic" · "South Korea" (북한 "Korea DPR" · "North Korea" 는 제외) */
    static boolean isKorean(String nationality) {
        if (nationality == null) return false;
        String n = nationality.toLowerCase(java.util.Locale.ROOT);
        return n.contains("korea") && !n.contains("dpr") && !n.contains("north");
    }

    /** 기록 한 줄을 응답으로 (팀은 DB 팀이 없으면 선수에게 저장된 팀 이름 사용) */
    private LeaderRow toRow(int rank, PlayerStat st) {
        Player p = st.getPlayer();
        TeamResponse team = st.getTeam() != null ? TeamResponse.from(st.getTeam())
                : p.getTeamName() != null ? new TeamResponse(null, p.getTeamName(), p.getTeamLogoUrl(), null) : null;
        return new LeaderRow(rank, p.getId(), p.getName(), p.getKoreanName(), p.getRole(), p.getPosition(), p.getNationality(),
                isKorean(p.getNationality()), team, st.getPlayedMatches(), st.getGoals(), st.getAssists(), st.getPenalties(),
                p.photoUrl(PlayerPhoto.SMALL), p.photoFocus());
    }

    /**
     * role: 포지션 필터 (GK · DF · MF · FW, 전체면 null)
     * season: 2026 = 2026-27 시즌 (기록이 아직 없으면 null)
     * koreans: 한국 선수 (표 밖 순위여도 포함, 전체 순위 기준)
     */
    public record LeadersResponse(LeagueResponse league, String type, String role, Integer season, List<LeaderRow> rows,
                                  List<LeaderRow> koreans) {
    }

    /** role: GK · DF · MF · FW (모르면 null). korean: 한국 선수. team 의 id 가 null 이면 사이트에 팀 페이지가 없는 팀 */
    public record LeaderRow(int rank, Long playerId, String name, String koreanName, String role, String position, String nationality,
                            boolean korean, TeamResponse team, Integer played, int goals, Integer assists, Integer penalties,
                            String photoUrl, PhotoFocus photoFocus) {
    }
}
