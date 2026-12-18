package Eojinn.FC1878.external.apifootball;

import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 리그 · 시즌별 API-Football 선수 기록 동기화 진행 상황.
 * 하루 요청 수가 적어서 한 리그(보통 25~40페이지)를 여러 번에 나눠 받고, 다음에 받을 페이지를 기억해 둠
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

    @Column(nullable = false)
    private Integer nextPage;

    private Integer totalPages;

    private LocalDateTime completedAt;

    private String lastError;

    /** 처음 받는 리그 · 시즌 */
    public static ApiFootballSync start(League league, Integer season) {
        ApiFootballSync s = new ApiFootballSync();
        s.league = league;
        s.season = season;
        s.nextPage = 1;
        return s;
    }

    /** 이어 받는 중인지 (첫 페이지가 아님) */
    public boolean inProgress() {
        return nextPage > 1;
    }

    /** 한 페이지를 받음: 마지막 페이지면 끝낸 시각을 적고 처음부터 다시 받을 준비 */
    public void pageDone(int page, Integer total, LocalDateTime now) {
        this.totalPages = total;
        this.lastError = null;
        if (total == null || page >= total) {
            this.nextPage = 1;
            this.completedAt = now;
        } else {
            this.nextPage = page + 1;
        }
    }

    /** 오류 (플랜 제한 등): 처음부터 다시 받도록 되돌리고 오류를 기억 (화면 안내 · 하루 쉬기용) */
    public void failed(String error) {
        this.nextPage = 1;
        this.lastError = error == null ? null : (error.length() > 300 ? error.substring(0, 300) : error);
    }

    /** 몇 퍼센트 받았는지 (진행 중일 때만, 모르면 null) */
    public Integer progressPercent() {
        if (!inProgress() || totalPages == null || totalPages == 0) return null;
        return Math.min(99, (nextPage - 1) * 100 / totalPages);
    }
}
