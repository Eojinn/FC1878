package Eojinn.FC1878.rating;

import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.member.MemberService;
import Eojinn.FC1878.player.Player;
import Eojinn.FC1878.player.PlayerRepository;
import Eojinn.FC1878.rating.RatingDtos.PlayerScore;
import Eojinn.FC1878.rating.RatingDtos.RatingRequest;
import Eojinn.FC1878.rating.RatingDtos.RatingsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

/** 팬 평점: 열려 있는 기간, 두 팀 선수만, 저장 · 삭제, 평균 · MOM 집계 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RatingServiceTest {

    @Mock MatchRatingRepository ratingRepository;
    @Mock FixtureRepository fixtureRepository;
    @Mock PlayerRepository playerRepository;
    @Mock MemberService memberService;

    RatingService service;
    League league;
    Team home;
    Team away;
    Team other;
    Player saka;
    Player son;
    Player stranger;

    @BeforeEach
    void setUp() {
        service = new RatingService(ratingRepository, fixtureRepository, playerRepository, memberService);
        league = league(1, 2021, "Premier League");
        home = team(1, "Arsenal");
        away = team(2, "Tottenham");
        other = team(3, "Chelsea");
        saka = player(11, "Bukayo Saka", "Right Winger", "England", home);
        son = player(22, "Heung-Min Son", "Left Winger", "Korea Republic", away);
        stranger = player(33, "Cole Palmer", "Attacking Midfield", "England", other);
        when(playerRepository.findAllById(anyCollection())).thenAnswer(inv -> {
            Collection<?> ids = inv.getArgument(0);
            return List.of(saka, son, stranger).stream().filter(p -> ids.contains(p.getId())).toList();
        });
        when(memberService.getMember(1L)).thenReturn(member(1, "fan"));
    }

    /** 이 상태로 며칠 전에 열린 테스트용 경기 */
    private Fixture fixture(FixtureStatus status, int daysAgo) {
        Fixture f = Eojinn.FC1878.support.TestEntities.fixture(10, league, home, away, status, 2, 1,
                TimeUtil.nowKst().minusDays(daysAgo));
        when(fixtureRepository.findById(10L)).thenReturn(Optional.of(f));
        return f;
    }

    /** 이 코드를 실행하면 이 ErrorCode 의 BusinessException 이 나는지 확인 */
    private static void expectError(Runnable r, ErrorCode code) {
        assertThatThrownBy(r::run).isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(code);
    }

    @Test
    @DisplayName("저장: 재미도 · MOM · 선수 점수, 선수 소속(홈 / 원정)도 함께 기록")
    void save() {
        fixture(FixtureStatus.FINISHED, 1);

        service.save(1L, 10L, new RatingRequest(4, 22L, List.of(new PlayerScore(11L, 8), new PlayerScore(22L, 9))));

        ArgumentCaptor<MatchRating> saved = ArgumentCaptor.forClass(MatchRating.class);
        verify(ratingRepository).saveAndFlush(saved.capture());
        MatchRating r = saved.getValue();
        assertThat(r.getFun()).isEqualTo(4);
        assertThat(r.getMomPlayer()).isSameAs(son);
        assertThat(r.getMomSide()).isEqualTo(Side.AWAY);
        assertThat(r.getRatings()).extracting(PlayerRating::getPlayerName, PlayerRating::getSide, PlayerRating::getScore)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Bukayo Saka", Side.HOME, 8),
                        org.assertj.core.groups.Tuple.tuple("Heung-Min Son", Side.AWAY, 9));
        assertThat(r.getRatings()).allSatisfy(pr -> assertThat(pr.getMatchRating()).isSameAs(r));
    }

    @Test
    @DisplayName("다시 저장하면 이전 선수 점수는 통째로 바뀜")
    void replace() {
        Fixture f = fixture(FixtureStatus.FINISHED, 1);
        MatchRating existing = MatchRating.of(member(1, "fan"), f);
        existing.replaceRatings(List.of(PlayerRating.of(f, saka, Side.HOME, 5)));
        when(ratingRepository.findByMemberIdAndFixtureId(1L, 10L)).thenReturn(Optional.of(existing));

        service.save(1L, 10L, new RatingRequest(null, null, List.of(new PlayerScore(22L, 7))));

        assertThat(existing.getRatings()).singleElement().extracting(PlayerRating::getPlayerName).isEqualTo("Heung-Min Son");
        assertThat(existing.getFun()).isNull();
        assertThat(existing.getMomPlayer()).isNull();
    }

    @Test
    @DisplayName("아무것도 안 매기고 저장하면 내 평점 삭제")
    void clear() {
        Fixture f = fixture(FixtureStatus.FINISHED, 1);
        MatchRating existing = MatchRating.of(member(1, "fan"), f);
        when(ratingRepository.findByMemberIdAndFixtureId(1L, 10L)).thenReturn(Optional.of(existing));

        service.save(1L, 10L, new RatingRequest(null, null, List.of()));

        verify(ratingRepository).delete(existing);
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("경기 전이거나 14일이 지나면 저장 거절")
    void closed() {
        fixture(FixtureStatus.SCHEDULED, 0);
        expectError(() -> service.save(1L, 10L, new RatingRequest(3, null, null)), ErrorCode.RATING_CLOSED);

        fixture(FixtureStatus.FINISHED, RatingService.OPEN_DAYS + 1);
        expectError(() -> service.save(1L, 10L, new RatingRequest(3, null, null)), ErrorCode.RATING_CLOSED);
    }

    @Test
    @DisplayName("두 팀 선수가 아니면 거절 (점수 · MOM 모두)")
    void notInMatch() {
        fixture(FixtureStatus.FINISHED, 1);
        expectError(() -> service.save(1L, 10L, new RatingRequest(null, null, List.of(new PlayerScore(33L, 7)))),
                ErrorCode.RATING_PLAYER_NOT_IN_MATCH);
        expectError(() -> service.save(1L, 10L, new RatingRequest(null, 33L, null)),
                ErrorCode.RATING_PLAYER_NOT_IN_MATCH);
        expectError(() -> service.save(1L, 10L, new RatingRequest(null, null, List.of(new PlayerScore(999L, 7)))),
                ErrorCode.RATING_PLAYER_NOT_IN_MATCH);
    }

    @Test
    @DisplayName("같은 선수를 두 번 보내면 거절")
    void duplicate() {
        fixture(FixtureStatus.FINISHED, 1);
        expectError(() -> service.save(1L, 10L, new RatingRequest(null, null,
                List.of(new PlayerScore(11L, 7), new PlayerScore(11L, 8)))), ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("집계: 팀별 평균은 높은 순(소수 첫째 자리), MOM 득표율, 재미도 평균")
    void summary() {
        fixture(FixtureStatus.FINISHED, 1);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(4L);
        when(ratingRepository.funSummary(10L)).thenReturn(List.<Object[]>of(new Object[]{4.25, 4L}));
        when(ratingRepository.momVotes(10L)).thenReturn(List.of(
                new Object[]{11L, "Bukayo Saka", Side.HOME, 3L},
                new Object[]{22L, "Heung-Min Son", Side.AWAY, 1L}));
        when(ratingRepository.playerAverages(10L)).thenReturn(List.of(
                new Object[]{null, "Old Player", "DF", Side.HOME, 6.0, 2L},
                new Object[]{11L, "Bukayo Saka", "FW", Side.HOME, 8.333, 3L},
                new Object[]{22L, "Heung-Min Son", "FW", Side.AWAY, 7.0, 4L}));

        RatingsResponse r = service.get(10L, null);

        assertThat(r.open()).isTrue();
        assertThat(r.participants()).isEqualTo(4);
        assertThat(r.funAverage()).isEqualTo(4.3);
        assertThat(r.home()).extracting(RatingDtos.PlayerAverage::name).containsExactly("Bukayo Saka", "Old Player");
        assertThat(r.home().get(0).average()).isEqualTo(8.3);
        assertThat(r.away()).singleElement().extracting(RatingDtos.PlayerAverage::count).isEqualTo(4L);
        assertThat(r.mom()).extracting(RatingDtos.MomVote::percent).containsExactly(75, 25);
        assertThat(r.mom().get(0).side()).isEqualTo("HOME");
        // 손님에게는 선수단 목록을 보내지 않음
        assertThat(r.homeSquad()).isEmpty();
        assertThat(r.mine()).isNull();
    }
}
