package Eojinn.FC1878.football.domain;

import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.global.common.TimeUtil;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

/** 경기 (MySQL 에서 MATCH 는 예약어라 fixture 로 명명) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Fixture extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer externalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "league_id")
    private League league;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "home_team_id")
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "away_team_id")
    private Team awayTeam;

    @Column(nullable = false)
    private Integer season;

    private String round;

    /** KST 기준 킥오프 시각 */
    @Column(nullable = false)
    private LocalDateTime kickoffAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private FixtureStatus status;

    private Integer elapsed;
    private Integer homeScore;
    private Integer awayScore;
    private Integer homePenalty;
    private Integer awayPenalty;

    /** 승부예측 포인트 정산 완료 여부 */
    @Column(nullable = false)
    private boolean settled;

    /** 처음 FINISHED 가 된 시각 (실시간 순위표에서 순위표에 아직 안 들어간 경기 판단용) */
    private LocalDateTime finishedAt;

    /** 새 경기 만들기 (상태는 일단 예정) */
    public static Fixture of(Integer externalId, League league, Team home, Team away, Integer season) {
        Fixture f = new Fixture();
        f.externalId = externalId;
        f.league = league;
        f.homeTeam = home;
        f.awayTeam = away;
        f.season = season;
        f.status = FixtureStatus.SCHEDULED;
        return f;
    }

    /** @return 스코어/상태가 바뀌었으면 true (실시간 푸시 판단용) */
    public boolean updateState(String round, LocalDateTime kickoffAt, FixtureStatus status, Integer elapsed,
                               Integer homeScore, Integer awayScore, Integer homePenalty, Integer awayPenalty) {
        boolean changed = this.status != status
                || !Objects.equals(this.homeScore, homeScore)
                || !Objects.equals(this.awayScore, awayScore)
                || !Objects.equals(this.elapsed, elapsed);
        if (status == FixtureStatus.FINISHED && this.status != FixtureStatus.FINISHED) {
            this.finishedAt = TimeUtil.nowKst();
        }
        this.round = round;
        this.kickoffAt = kickoffAt;
        this.status = status;
        this.elapsed = elapsed;
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.homePenalty = homePenalty;
        this.awayPenalty = awayPenalty;
        return changed;
    }

    /** 아직 예측할 수 있는 경기인지 (예정 상태이고 킥오프 전) */
    public boolean isPredictable(LocalDateTime now) {
        return status == FixtureStatus.SCHEDULED && now.isBefore(kickoffAt);
    }

    /**
     * 끝난 시각 지우기: 시즌 일괄 저장 때 한참 전에 끝난 경기를 처음 알게 된 경우.
     * 이미 순위표에 들어간 경기라서 실시간 순위표가 다시 더하지 않게 함
     */
    public void forgetFinishedAt() {
        this.finishedAt = null;
    }

    /** 승부예측 포인트 정산을 마쳤다고 표시 */
    public void markSettled() {
        this.settled = true;
    }
}
