package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 리그 · 시즌별 API-Football 선수 기록 동기화 진행 상황.
 * 무료 플랜은 page 를 3까지만 받아서 리그 전체로는 60명밖에 못 받음 → 리그의 팀 목록을 먼저 받고(요청 1회),
 * 팀마다 선수 기록을 받음(팀당 보통 2페이지). 하루 요청 수가 적어서 여러 번에 나눠 받고 어디까지 받았는지 기억해 둠
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiFootballSync extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "league_id")
    private League league;

    @Column(nullable = false)
    private Integer season;

    /** 지금 받는 팀의 다음 페이지 (1페이지 = 20명) */
    @Column(nullable = false)
    private Integer nextPage;

    /** 지금 받는 팀의 전체 페이지 수 (마지막 응답 기준) */
    private Integer totalPages;

    /** 이번에 돌아가며 받을 팀 ID 목록 (쉼표로 구분, 아직 팀 목록을 안 받았거나 다 받았으면 null) */
    private String teamIds;

    /** 지금 받는 팀 순서 (team_ids 의 몇 번째인지, 0부터) */
    @Column(nullable = false)
    private Integer teamIndex;

    private LocalDateTime completedAt;

    private String lastError;

    /** 처음 받는 리그 · 시즌 */
    public static ApiFootballSync start(League league, Integer season) {
        ApiFootballSync s = new ApiFootballSync();
        s.league = league;
        s.season = season;
        s.nextPage = 1;
        s.teamIndex = 0;
        return s;
    }

    /** 이어 받는 중인지 (팀 목록을 받았고 아직 다 못 돌았음) */
    public boolean inProgress() {
        return teamIds != null;
    }

    /** 받을 팀 ID 목록 */
    public List<Integer> teamIdList() {
        if (teamIds == null || teamIds.isBlank()) return List.of();
        return Arrays.stream(teamIds.split(",")).map(String::trim).filter(x -> !x.isEmpty()).map(Integer::valueOf).toList();
    }

    /** 지금 받을 팀 ID (팀 목록이 없으면 null) */
    public Integer currentTeam() {
        List<Integer> ids = teamIdList();
        return teamIndex < ids.size() ? ids.get(teamIndex) : null;
    }

    /** 팀 목록을 받음: 첫 팀 1페이지부터. 팀이 하나도 없으면 다 받은 것으로 */
    public void teamsLoaded(List<Integer> ids, LocalDateTime now) {
        this.lastError = null;
        this.teamIndex = 0;
        this.nextPage = 1;
        this.totalPages = null;
        if (ids == null || ids.isEmpty()) {
            this.teamIds = null;
            this.completedAt = now;
            return;
        }
        String joined = ids.stream().map(String::valueOf).collect(Collectors.joining(","));
        this.teamIds = joined.length() > 2000 ? joined.substring(0, joined.lastIndexOf(',', 2000)) : joined;
    }

    /**
     * 지금 팀의 한 페이지를 받음. 그 팀의 마지막 페이지(전체 페이지와 maxPage 중 작은 쪽)면 다음 팀으로,
     * 마지막 팀까지 끝나면 끝낸 시각을 적고 팀 목록을 비움(다음에는 팀 목록부터 다시)
     */
    public void pageDone(int page, Integer total, int maxPage, LocalDateTime now) {
        this.lastError = null;
        this.totalPages = total;
        int lastPage = Math.max(1, Math.min(total == null ? 1 : total, maxPage));
        if (page < lastPage) {
            this.nextPage = page + 1;
            return;
        }
        this.nextPage = 1;
        this.teamIndex++;
        if (teamIndex >= teamIdList().size()) {
            this.teamIds = null;
            this.teamIndex = 0;
            this.totalPages = null;
            this.completedAt = now;
        }
    }

    /** 오류 (플랜 제한 · 연결 실패 등): 어디까지 받았는지는 그대로 두고 오류만 기억 (하루 쉬고 이어서) */
    public void failed(String error) {
        this.lastError = error == null ? null : (error.length() > 300 ? error.substring(0, 300) : error);
    }

    /** 몇 퍼센트 받았는지 (받는 중일 때만, 팀 기준) */
    public Integer progressPercent() {
        List<Integer> ids = teamIdList();
        if (!inProgress() || ids.isEmpty()) return null;
        return Math.min(99, teamIndex * 100 / ids.size());
    }
}
