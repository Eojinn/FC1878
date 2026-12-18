package Eojinn.FC1878.player;

import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 선수 세부 기록 (리그 · 시즌별, API-Football 에서 받음): 태클 · 가로채기 · 블록 · 경합 · 드리블 · 키패스 · 선방 · 평점 …
 * 사이트 선수(player)와는 이름으로 맞춰 보고, 찾으면 player 를 채움 (한글 이름 · 사진 · 선수 페이지 링크)
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlayerDetailStat extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "league_id")
    private League league;

    @Column(nullable = false)
    private Integer season;

    @Column(nullable = false)
    private Integer apiPlayerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(nullable = false)
    private String name;

    private String nationality;
    private String photoUrl;
    private String position;

    /** GK · DF · MF · FW */
    @Column(nullable = false)
    private String role;

    private String teamName;
    private String teamLogoUrl;

    private Integer appearances;
    private Integer lineups;
    private Integer minutes;
    private Double rating;
    private Integer shotsTotal;
    private Integer shotsOn;
    private Integer goals;
    private Integer assists;
    private Integer keyPasses;
    private Integer passes;
    private Integer tackles;
    private Integer blocks;
    private Integer interceptions;
    private Integer duels;
    private Integer duelsWon;
    private Integer dribbles;
    private Integer dribblesSuccess;
    private Integer foulsDrawn;
    private Integer foulsCommitted;
    private Integer yellowCards;
    private Integer redCards;
    private Integer saves;
    private Integer conceded;
    private Integer penaltiesSaved;

    /** 처음 보는 선수의 리그 · 시즌 기록 한 줄 */
    public static PlayerDetailStat create(League league, Integer season, Integer apiPlayerId) {
        PlayerDetailStat s = new PlayerDetailStat();
        s.league = league;
        s.season = season;
        s.apiPlayerId = apiPlayerId;
        return s;
    }

    /** 받은 기록으로 덮어씀 (player 는 이름으로 찾았을 때만, 못 찾으면 예전에 찾아 둔 값 유지) */
    public void update(DetailTotals t, Player matched) {
        if (matched != null) this.player = matched;
        this.name = t.name();
        this.nationality = t.nationality();
        this.photoUrl = t.photoUrl();
        this.position = t.position();
        this.role = PlayerRole.of(t.position());
        this.teamName = t.teamName();
        this.teamLogoUrl = t.teamLogoUrl();
        this.appearances = t.appearances();
        this.lineups = t.lineups();
        this.minutes = t.minutes();
        this.rating = t.rating();
        this.shotsTotal = t.shotsTotal();
        this.shotsOn = t.shotsOn();
        this.goals = t.goals();
        this.assists = t.assists();
        this.keyPasses = t.keyPasses();
        this.passes = t.passes();
        this.tackles = t.tackles();
        this.blocks = t.blocks();
        this.interceptions = t.interceptions();
        this.duels = t.duels();
        this.duelsWon = t.duelsWon();
        this.dribbles = t.dribbles();
        this.dribblesSuccess = t.dribblesSuccess();
        this.foulsDrawn = t.foulsDrawn();
        this.foulsCommitted = t.foulsCommitted();
        this.yellowCards = t.yellowCards();
        this.redCards = t.redCards();
        this.saves = t.saves();
        this.conceded = t.conceded();
        this.penaltiesSaved = t.penaltiesSaved();
    }

    /** 한 선수의 리그 · 시즌 합계 (시즌 중 같은 리그 안에서 이적하면 팀별 기록을 더한 값) */
    public record DetailTotals(String name, String nationality, String photoUrl, String position,
                               String teamName, String teamLogoUrl,
                               Integer appearances, Integer lineups, Integer minutes, Double rating,
                               Integer shotsTotal, Integer shotsOn, Integer goals, Integer assists,
                               Integer keyPasses, Integer passes, Integer tackles, Integer blocks, Integer interceptions,
                               Integer duels, Integer duelsWon, Integer dribbles, Integer dribblesSuccess,
                               Integer foulsDrawn, Integer foulsCommitted, Integer yellowCards, Integer redCards,
                               Integer saves, Integer conceded, Integer penaltiesSaved) {
    }
}
