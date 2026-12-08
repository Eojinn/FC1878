package Eojinn.FC1878.rating;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.player.Player;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 선수 한 명에게 매긴 점수 (1~10). 이름 · 포지션은 평점 매긴 때 기준으로 함께 저장 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlayerRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_rating_id")
    private MatchRating matchRating;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fixture_id")
    private Fixture fixture;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(nullable = false, length = 100)
    private String playerName;

    @Column(length = 2)
    private String playerRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(4)")
    private Side side;

    @Column(nullable = false)
    private Integer score;

    /** 선수 평점 한 개 만들기 (1~10점, 선수 이름도 저장해 둠) */
    public static PlayerRating of(Fixture fixture, Player player, Side side, int score) {
        PlayerRating r = new PlayerRating();
        r.fixture = fixture;
        r.player = player;
        r.playerName = player.getName();
        r.playerRole = player.getRole();
        r.side = side;
        r.score = score;
        return r;
    }

    void attach(MatchRating matchRating) {
        this.matchRating = matchRating;
    }
}
