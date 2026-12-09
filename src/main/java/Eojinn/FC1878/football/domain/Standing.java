package Eojinn.FC1878.football.domain;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 리그 순위표의 한 줄 (리그 · 시즌 · 팀마다 하나): 순위, 경기 수, 승무패, 득실, 승점, 최근 5경기 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_standing", columnNames = {"league_id", "season", "team_id"}))
public class Standing extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "league_id")
    private League league;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(nullable = false)
    private Integer season;

    @Column(name = "team_rank", nullable = false)
    private int rank;

    private int played;
    private int win;
    private int draw;
    private int lose;
    private int goalsFor;
    private int goalsAgainst;
    private int points;
    private String form;

    /** 조 이름 (월드컵 · 유로 조별리그면 "A" 같은 값, 일반 리그는 null) */
    @Column(name = "group_name", length = 20)
    private String groupName;

    /** 경기 수(played)가 마지막으로 바뀐 시각 = 순위표에 새 경기 결과가 들어간 시각 */
    private java.time.LocalDateTime playedChangedAt;

    /** 새 순위표 줄 만들기 (숫자는 update 로 채움) */
    public static Standing of(League league, Team team, Integer season) {
        Standing s = new Standing();
        s.league = league;
        s.team = team;
        s.season = season;
        return s;
    }

    /** 순위표 값 갱신. 경기 수가 바뀌면 그 시각을 기록 (실시간 순위표에서 끝난 경기가 반영됐는지 판단용) */
    public void update(int rank, int played, int win, int draw, int lose,
                       int goalsFor, int goalsAgainst, int points, String form) {
        if (this.played != played || this.playedChangedAt == null) {
            this.playedChangedAt = Eojinn.FC1878.global.common.TimeUtil.nowKst();
        }
        this.rank = rank;
        this.played = played;
        this.win = win;
        this.draw = draw;
        this.lose = lose;
        this.goalsFor = goalsFor;
        this.goalsAgainst = goalsAgainst;
        this.points = points;
        this.form = form;
    }

    /** 조 이름 바꾸기 (조가 없으면 null) */
    public void changeGroup(String groupName) {
        this.groupName = groupName;
    }

    /** 리그 최근 5경기 (직접 계산한 값으로 덮어씀) */
    public void changeForm(String form) {
        this.form = form;
    }

    /** 득실차 (득점 - 실점) */
    public int getGoalDiff() {
        return goalsFor - goalsAgainst;
    }
}
