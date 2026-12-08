package Eojinn.FC1878.rating;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.global.common.BaseTimeEntity;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.player.Player;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** 회원 한 명이 경기 하나에 남긴 팬 평점 (재미도 · MOM · 선수별 점수) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_match_rating", columnNames = {"member_id", "fixture_id"}))
public class MatchRating extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fixture_id")
    private Fixture fixture;

    /** 경기 재미도 1~5 (안 매기면 null) */
    private Integer fun;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mom_player_id")
    private Player momPlayer;

    @Column(length = 100)
    private String momPlayerName;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(4)")
    private Side momSide;

    @OneToMany(mappedBy = "matchRating", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlayerRating> ratings = new ArrayList<>();

    /** 한 회원의 경기 평점 묶음 만들기 (재미도 · MOM · 선수 평점) */
    public static MatchRating of(Member member, Fixture fixture) {
        MatchRating r = new MatchRating();
        r.member = member;
        r.fixture = fixture;
        return r;
    }

    /** 재미도(별 1~5) 바꾸기 (null 이면 지움) */
    public void changeFun(Integer fun) {
        this.fun = fun;
    }

    /** MOM 투표 바꾸기 (null 이면 지움) */
    public void changeMom(Player player, Side side) {
        this.momPlayer = player;
        this.momPlayerName = player == null ? null : player.getName();
        this.momSide = player == null ? null : side;
    }

    /** 선수 점수를 통째로 바꾸기 */
    public void replaceRatings(List<PlayerRating> next) {
        this.ratings.clear();
        for (PlayerRating pr : next) {
            pr.attach(this);
            this.ratings.add(pr);
        }
    }
}
