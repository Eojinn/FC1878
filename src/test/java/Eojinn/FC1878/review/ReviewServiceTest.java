package Eojinn.FC1878.review;

import Eojinn.FC1878.chat.ChatProperties;
import Eojinn.FC1878.chat.GeminiClient;
import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.League;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.rating.MatchRatingRepository;
import Eojinn.FC1878.rating.RatingDtos.MomVote;
import Eojinn.FC1878.rating.RatingDtos.PlayerAverage;
import Eojinn.FC1878.rating.RatingDtos.RatingsResponse;
import Eojinn.FC1878.rating.RatingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static Eojinn.FC1878.support.TestEntities.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/** AI 경기 리뷰: 상태 판단, 백그라운드 작성, Gemini 응답 읽기, 실패 처리 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewServiceTest {

    @Mock MatchReviewRepository reviewRepository;
    @Mock FixtureRepository fixtureRepository;
    @Mock StandingRepository standingRepository;
    @Mock MatchRatingRepository ratingRepository;
    @Mock RatingService ratingService;
    @Mock GeminiClient gemini;
    @Mock PlatformTransactionManager txManager; // TransactionTemplate 이 부르기만 함

    ReviewService service;

    @AfterEach
    void tearDown() {
        if (service != null) service.shutdown();
    }

    /** 테스트할 ReviewService 만들기 (apiKey 가 비어 있으면 AI 꺼짐) */
    private ReviewService service(String apiKey) {
        ChatProperties ai = new ChatProperties(null, apiKey, null, null, null, null, null);
        service = new ReviewService(reviewRepository, fixtureRepository, standingRepository, ratingRepository,
                ratingService, gemini, ai, JsonMapper.builder().build(), txManager, 3);
        return service;
    }

    /** 이 상태의 테스트용 경기 (아스널 vs 토트넘) */
    private Fixture fixture(FixtureStatus status) {
        League league = league(1, 2021, "Premier League");
        Team home = team(1, "Arsenal");
        Team away = team(2, "Tottenham");
        Fixture f = Eojinn.FC1878.support.TestEntities.fixture(10, league, home, away, status, 2, 1,
                TimeUtil.nowKst().minusDays(1));
        when(fixtureRepository.findById(10L)).thenReturn(Optional.of(f));
        when(fixtureRepository.getReferenceById(10L)).thenReturn(f);
        return f;
    }

    /** 이 글자로 답하는 Gemini 응답 흉내 */
    private static GeminiClient.Reply reply(String text) {
        Map<String, Object> body = Map.of("candidates", List.of(Map.of("content",
                Map.of("parts", List.of(Map.of("text", text))))));
        return new GeminiClient.Reply(body, "gemini-test");
    }

    /** 이 인원이 참여한 테스트용 팬 평점 결과 */
    private RatingsResponse ratings(long participants) {
        return new RatingsResponse(10L, true, null, null, participants, 4.2, participants,
                List.of(new MomVote(11L, "Bukayo Saka", "부카요 사카", "HOME", 2, 67)),
                List.of(new PlayerAverage(11L, "Bukayo Saka", "부카요 사카", "FW", 8.1, participants)),
                List.of(new PlayerAverage(22L, "Heung-Min Son", "손흥민", "FW", 6.9, participants)),
                null, List.of(), List.of());
    }

    @Test
    @DisplayName("경기 전이면 NOT_FINISHED")
    void notFinished() {
        fixture(FixtureStatus.SCHEDULED);
        assertThat(service("key").get(10L).status()).isEqualTo("NOT_FINISHED");
    }

    @Test
    @DisplayName("AI 키가 없고 리뷰도 없으면 DISABLED")
    void disabled() {
        fixture(FixtureStatus.FINISHED);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(10L);
        assertThat(service(null).get(10L).status()).isEqualTo("DISABLED");
        verifyNoInteractions(gemini);
    }

    @Test
    @DisplayName("평점이 3명 미만이면 NEED_RATINGS, 몇 명 더 필요한지 알 수 있음")
    void needRatings() {
        fixture(FixtureStatus.FINISHED);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(1L);
        ReviewResponse r = service("key").get(10L);
        assertThat(r.status()).isEqualTo("NEED_RATINGS");
        assertThat(r.participants()).isEqualTo(1);
        assertThat(r.minRatings()).isEqualTo(3);
        verifyNoInteractions(gemini);
    }

    @Test
    @DisplayName("리뷰가 있고 평점이 크게 늘지 않았으면 그대로 READY (다시 쓰지 않음)")
    void ready() {
        Fixture f = fixture(FixtureStatus.FINISHED);
        MatchReview review = MatchReview.of(f);
        review.rewrite("제목", "본문", "gemini-test", 3);
        when(reviewRepository.findByFixtureId(10L)).thenReturn(Optional.of(review));
        when(ratingRepository.countByFixtureId(10L)).thenReturn(5L); // 3 + max(5, 3) = 8 미만

        ReviewResponse r = service("key").get(10L);

        assertThat(r.status()).isEqualTo("READY");
        assertThat(r.title()).isEqualTo("제목");
        assertThat(r.refreshing()).isFalse();
        verifyNoInteractions(gemini);
    }

    @Test
    @DisplayName("평점이 충분하면 GENERATING 으로 답하고, 백그라운드에서 Gemini 리뷰(JSON)를 읽어 저장")
    void generate() {
        fixture(FixtureStatus.FINISHED);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(3L);
        when(ratingService.get(10L, null)).thenReturn(ratings(3));
        when(gemini.generate(any(), isNull())).thenReturn(reply("""
                ```json
                {"title": "아스널, 2-1 승리", "body": "첫 문단.\\n\\n둘째 문단."}
                ```"""));

        ReviewResponse r = service("key").get(10L);
        assertThat(r.status()).isEqualTo("GENERATING");

        ArgumentCaptor<MatchReview> saved = ArgumentCaptor.forClass(MatchReview.class);
        verify(reviewRepository, timeout(3000)).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo("아스널, 2-1 승리");
        assertThat(saved.getValue().getBody()).isEqualTo("첫 문단.\n\n둘째 문단.");
        assertThat(saved.getValue().getRatingCount()).isEqualTo(3);
        assertThat(saved.getValue().getModel()).isEqualTo("gemini-test");

        // Gemini 에 보낸 데이터에 스코어 · 팬 평점이 들어감
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> body = ArgumentCaptor.forClass(Map.class);
        verify(gemini).generate(body.capture(), isNull());
        String prompt = body.getValue().get("contents").toString();
        assertThat(prompt).contains("2 : 1", "팬 평점 참여: 3명", "부카요 사카", "손흥민 6.9점");
    }

    @Test
    @DisplayName("Gemini 가 JSON 이 아닌 글을 주면 글 전체를 본문으로")
    void plainText() {
        fixture(FixtureStatus.FINISHED);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(3L);
        when(ratingService.get(10L, null)).thenReturn(ratings(3));
        when(gemini.generate(any(), isNull())).thenReturn(reply("그냥 글로 쓴 리뷰"));

        service("key").get(10L);

        ArgumentCaptor<MatchReview> saved = ArgumentCaptor.forClass(MatchReview.class);
        verify(reviewRepository, timeout(3000)).save(saved.capture());
        assertThat(saved.getValue().getTitle()).isEqualTo("AI 경기 리뷰");
        assertThat(saved.getValue().getBody()).isEqualTo("그냥 글로 쓴 리뷰");
    }

    @Test
    @DisplayName("Gemini 가 실패하면 FAILED, 10분 동안은 다시 부르지 않음")
    void failed() throws InterruptedException {
        fixture(FixtureStatus.FINISHED);
        when(ratingRepository.countByFixtureId(10L)).thenReturn(3L);
        when(ratingService.get(10L, null)).thenReturn(ratings(3));
        when(gemini.generate(any(), isNull())).thenThrow(new GeminiClient.GeminiException(503));

        ReviewService s = service("key");
        assertThat(s.get(10L).status()).isEqualTo("GENERATING");

        String status = null;
        for (int i = 0; i < 30; i++) {
            Thread.sleep(100);
            status = s.get(10L).status();
            if (!"GENERATING".equals(status)) break;
        }
        assertThat(status).isEqualTo("FAILED");
        s.get(10L);
        verify(gemini, times(1)).generate(any(), isNull());
        assertThat(ReflectionTestUtils.getField(s, "failedAt")).asInstanceOf(
                org.assertj.core.api.InstanceOfAssertFactories.MAP).containsKey(10L);
    }
}
