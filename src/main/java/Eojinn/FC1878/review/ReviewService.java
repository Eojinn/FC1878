package Eojinn.FC1878.review;

import Eojinn.FC1878.chat.ChatProperties;
import Eojinn.FC1878.chat.GeminiClient;
import Eojinn.FC1878.football.domain.Fixture;
import Eojinn.FC1878.football.domain.FixtureStatus;
import Eojinn.FC1878.football.domain.Team;
import Eojinn.FC1878.football.repository.FixtureRepository;
import Eojinn.FC1878.football.repository.StandingRepository;
import Eojinn.FC1878.football.service.TeamKoreanNames;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.global.error.BusinessException;
import Eojinn.FC1878.global.error.ErrorCode;
import Eojinn.FC1878.rating.MatchRatingRepository;
import Eojinn.FC1878.rating.RatingDtos.MomVote;
import Eojinn.FC1878.rating.RatingDtos.PlayerAverage;
import Eojinn.FC1878.rating.RatingDtos.RatingsResponse;
import Eojinn.FC1878.rating.RatingService;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 경기 리뷰: 끝난 경기의 결과 · 순위 · 팬 평점(MOM · 재미도 · 선수 평균)을 Gemini 에 주고 짧은 리뷰를 받아 저장.
 * - 팬 평점 참여자가 app.ai.review-min-ratings 명(기본 3) 이상이면 처음 씀
 * - 참여자가 많이 늘면(두 배 또는 +5 중 큰 쪽) 30분 이상 지난 뒤 다시 씀 (평점 마감 다음 날까지)
 * - 쓰는 건 백그라운드에서: 조회 요청은 바로 "쓰는 중"으로 답하고 화면이 몇 초 뒤 다시 물어봄
 * - 데이터에 없는 경기 내용(득점자 · 장면 등)은 지어내지 않도록 지시
 */
@Slf4j
@Service
public class ReviewService {

    private static final Duration REWRITE_AFTER = Duration.ofMinutes(30);
    private static final Duration RETRY_AFTER_FAIL = Duration.ofMinutes(10);
    private static final Pattern ROUND = Pattern.compile("Regular Season - (\\d+)");

    private static final String SYSTEM = """
            너는 한국 축구 커뮤니티 FC1878 의 경기 리뷰 기자야. 아래 데이터만 보고 짧은 경기 리뷰를 한국어 기사체(~했다)로 써.

            반드시 지킬 것:
            - 데이터에 있는 사실만 쓴다. 득점자, 골 장면, 교체, 전술, 부상, 감독 발언처럼 데이터에 없는 경기 내용은 절대 지어내지 않는다.
            - 선수 이야기는 팬 평점으로만 한다. 예: "팬들은 사카에게 평균 8.1점을 주며 가장 높게 평가했다".
            - 평점에 참여한 인원이 적으면 "참여한 팬 N명 기준"처럼 표본이 작다는 걸 자연스럽게 밝힌다.
            - 스코어 · 순위 · 최근 흐름으로 결과의 의미를 한두 문장 덧붙여도 되지만, 데이터 밖의 사실(득점 순위, 다음 경기 상대 등)은 쓰지 않는다.
            - 제목은 25자 안팎, 본문은 3~5문장(한두 문단, 350자 이내). 이모지 · 해시태그 · 마크다운은 쓰지 않는다.
            - 출력은 JSON 하나만: {"title": "제목", "body": "본문 (문단은 \\n\\n 으로 구분)"}
            """;

    private final MatchReviewRepository reviewRepository;
    private final FixtureRepository fixtureRepository;
    private final StandingRepository standingRepository;
    private final MatchRatingRepository ratingRepository;
    private final RatingService ratingService;
    private final GeminiClient gemini;
    private final ChatProperties ai;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate tx;
    private final TransactionTemplate readTx;
    private final int minRatings;

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Set<Long> running = ConcurrentHashMap.newKeySet();
    private final Map<Long, Instant> failedAt = new ConcurrentHashMap<>();

    /** AI 리뷰에 필요한 것들과 설정값(최소 평점 인원, 다시 쓰는 기준 등) 준비 */
    public ReviewService(MatchReviewRepository reviewRepository, FixtureRepository fixtureRepository,
                         StandingRepository standingRepository, MatchRatingRepository ratingRepository,
                         RatingService ratingService, GeminiClient gemini, ChatProperties ai, ObjectMapper objectMapper,
                         PlatformTransactionManager txManager,
                         @Value("${app.ai.review-min-ratings:3}") int minRatings) {
        this.reviewRepository = reviewRepository;
        this.fixtureRepository = fixtureRepository;
        this.standingRepository = standingRepository;
        this.ratingRepository = ratingRepository;
        this.ratingService = ratingService;
        this.gemini = gemini;
        this.ai = ai;
        this.objectMapper = objectMapper;
        this.tx = new TransactionTemplate(txManager);
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
        this.minRatings = Math.max(1, minRatings);
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    /** 지금 상태 (필요하면 백그라운드에서 리뷰 쓰기를 시작) */
    public ReviewResponse get(Long fixtureId) {
        State s = readTx.execute(t -> state(fixtureId));
        if (s == null || !s.finished()) return ReviewResponse.simple("NOT_FINISHED", 0, minRatings);

        boolean hasReview = s.title() != null;
        if (!ai.configured()) {
            return hasReview ? ready(s, false) : ReviewResponse.simple("DISABLED", s.participants(), minRatings);
        }
        Instant fail = failedAt.get(fixtureId);
        boolean recentFail = fail != null && fail.isAfter(Instant.now().minus(RETRY_AFTER_FAIL));
        boolean want = hasReview ? shouldRewrite(s) : s.participants() >= minRatings;

        boolean writing = running.contains(fixtureId);
        if (want && !recentFail && !writing) writing = start(fixtureId);

        if (hasReview) return ready(s, writing);
        if (s.participants() < minRatings) return ReviewResponse.simple("NEED_RATINGS", s.participants(), minRatings);
        if (writing) return ReviewResponse.simple("GENERATING", s.participants(), minRatings);
        return ReviewResponse.simple(recentFail ? "FAILED" : "NEED_RATINGS", s.participants(), minRatings);
    }

    /** 리뷰를 판단하는 데 필요한 경기 · 리뷰 상태 한 묶음 */
    private record State(boolean finished, LocalDate kickoff, long participants,
                         String title, String body, int ratingCount, LocalDateTime writtenAt) {
    }

    /** 경기 상태(끝났는지), 평점 인원, 저장된 리뷰를 한 번에 읽음 */
    private State state(Long fixtureId) {
        Fixture f = fixtureRepository.findById(fixtureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FIXTURE_NOT_FOUND));
        long participants = ratingRepository.countByFixtureId(fixtureId);
        Optional<MatchReview> r = reviewRepository.findByFixtureId(fixtureId);
        return new State(f.getStatus() == FixtureStatus.FINISHED, f.getKickoffAt().toLocalDate(), participants,
                r.map(MatchReview::getTitle).orElse(null), r.map(MatchReview::getBody).orElse(null),
                r.map(MatchReview::getRatingCount).orElse(0), r.map(MatchReview::getUpdatedAt).orElse(null));
    }

    /** 리뷰가 있을 때의 응답 (refreshing: 새로 쓰는 중) */
    private ReviewResponse ready(State s, boolean refreshing) {
        return new ReviewResponse("READY", s.title(), s.body(), s.ratingCount(), s.writtenAt(), s.participants(),
                minRatings, refreshing);
    }

    /** 평점 참여자가 많이 늘었고, 쓴 지 30분이 지났고, 평점 마감 다음 날 전이면 다시 씀 */
    private boolean shouldRewrite(State s) {
        if (s.participants() < s.ratingCount() + Math.max(5, s.ratingCount())) return false;
        // updatedAt 은 서버 시계 기준으로 저장되므로 같은 기준(LocalDateTime.now())으로 비교
        if (s.writtenAt() != null && s.writtenAt().isAfter(LocalDateTime.now().minus(REWRITE_AFTER))) return false;
        return !TimeUtil.nowKst().toLocalDate().isAfter(s.kickoff().plusDays(RatingService.OPEN_DAYS + 1));
    }

    /** 리뷰 쓰기를 백그라운드에서 시작 (같은 경기를 이미 쓰는 중이면 그대로). @return 시작했거나 이미 쓰는 중이면 true */
    private boolean start(Long fixtureId) {
        if (!running.add(fixtureId)) return true;
        executor.submit(() -> {
            try {
                write(fixtureId);
                failedAt.remove(fixtureId);
            } catch (Exception e) {
                failedAt.put(fixtureId, Instant.now());
                log.warn("AI 경기 리뷰 작성 실패 fixture={}: {}", fixtureId, e.getMessage());
            } finally {
                running.remove(fixtureId);
            }
        });
        return true;
    }

    /** 데이터 모으기 → Gemini → 저장 (Gemini 를 기다리는 동안 DB 트랜잭션은 열어 두지 않음) */
    private void write(Long fixtureId) {
        RatingsResponse ratings = ratingService.get(fixtureId, null);
        String data = readTx.execute(t -> describe(fixtureId, ratings));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM))));
        body.put("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", data)))));
        body.put("generationConfig", Map.of("temperature", 0.7, "responseMimeType", "application/json"));
        GeminiClient.Reply reply = gemini.generate(body, null);

        String[] tb = parse(text(reply.body()));
        tx.executeWithoutResult(t -> {
            Fixture f = fixtureRepository.getReferenceById(fixtureId);
            MatchReview review = reviewRepository.findByFixtureId(fixtureId).orElseGet(() -> MatchReview.of(f));
            review.rewrite(tb[0], tb[1], reply.model(), (int) ratings.participants());
            reviewRepository.save(review);
        });
        log.info("AI 경기 리뷰 작성 fixture={} (팬 평점 {}명, 모델 {})", fixtureId, ratings.participants(), reply.model());
    }

    /** Gemini 에 줄 경기 데이터 (한국어 메모) */
    private String describe(Long fixtureId, RatingsResponse r) {
        Fixture f = fixtureRepository.findById(fixtureId).orElseThrow();
        Team home = f.getHomeTeam();
        Team away = f.getAwayTeam();
        String homeName = korean(home);
        String awayName = korean(away);

        StringBuilder sb = new StringBuilder();
        sb.append("대회: ").append(f.getLeague().getDisplayName());
        if (f.getRound() != null) {
            Matcher m = ROUND.matcher(f.getRound());
            sb.append(" ").append(m.matches() ? m.group(1) + "라운드" : f.getRound());
        }
        sb.append(", 경기일 ").append(f.getKickoffAt().toLocalDate()).append("\n");
        sb.append("홈: ").append(teamLine(f, home, homeName)).append("\n");
        sb.append("원정: ").append(teamLine(f, away, awayName)).append("\n");
        sb.append("결과: ").append(homeName).append(" ").append(f.getHomeScore()).append(" : ")
                .append(f.getAwayScore()).append(" ").append(awayName);
        if (f.getHomePenalty() != null) {
            sb.append(" (승부차기 ").append(f.getHomePenalty()).append(" : ").append(f.getAwayPenalty()).append(")");
        }
        sb.append("\n\n팬 평점 참여: ").append(r.participants()).append("명\n");
        if (r.funAverage() != null) {
            sb.append("경기 재미도: 5점 만점에 ").append(r.funAverage()).append("점 (").append(r.funCount()).append("명)\n");
        }
        if (!r.mom().isEmpty()) {
            sb.append("팬 선정 MOM 투표: ");
            StringJoiner j = new StringJoiner(", ");
            for (MomVote v : r.mom().subList(0, Math.min(3, r.mom().size()))) {
                j.add(player(v.koreanName(), v.name()) + "(" + ("AWAY".equals(v.side()) ? awayName : homeName) + ") "
                        + v.percent() + "% · " + v.votes() + "표");
            }
            sb.append(j).append("\n");
        }
        sb.append(playerLines(homeName, r.home()));
        sb.append(playerLines(awayName, r.away()));
        return sb.toString();
    }

    /** AI 에게 줄 팀 한 줄 (이름, 순위 · 승점, 최근 5경기) */
    private String teamLine(Fixture f, Team t, String name) {
        StringBuilder sb = new StringBuilder(name);
        if (!name.equals(t.getDisplayName())) sb.append(" (").append(t.getDisplayName()).append(")");
        standingRepository.findByLeagueIdAndSeasonAndTeamId(f.getLeague().getId(), f.getSeason(), t.getId())
                .ifPresent(s -> sb.append(", 현재 리그 ").append(s.getRank()).append("위 · 승점 ").append(s.getPoints()));
        if (t.getRecentForm() != null && !t.getRecentForm().isBlank()) {
            sb.append(", 최근 5경기(왼쪽이 오래된 경기) ").append(t.getRecentForm()
                    .replace('W', '승').replace('D', '무').replace('L', '패'));
        }
        return sb.toString();
    }

    /** 팀별 선수 평점: 높은 4명 + (많으면) 낮은 2명 */
    private String playerLines(String team, List<PlayerAverage> rows) {
        if (rows.isEmpty()) return team + " 선수 평점: 없음\n";
        List<PlayerAverage> pick = new ArrayList<>(rows.subList(0, Math.min(4, rows.size())));
        if (rows.size() > 6) pick.addAll(rows.subList(rows.size() - 2, rows.size()));
        StringJoiner j = new StringJoiner(", ");
        for (PlayerAverage p : pick) {
            j.add(player(p.koreanName(), p.name()) + " " + p.average() + "점(" + p.count() + "명)");
        }
        return team + " 선수 평점(10점 만점, 높은 순" + (rows.size() > 6 ? ", 마지막 둘은 최저" : "") + "): " + j + "\n";
    }

    /** 선수 이름 (한글 이름 우선) */
    private static String player(String korean, String name) {
        return korean != null && !korean.isBlank() ? korean : name;
    }

    /** 팀 한글 이름 (사전에 없으면 표시 이름) */
    private static String korean(Team t) {
        String k = TeamKoreanNames.primaryKorean(t.getSearchNames());
        return k != null ? k : t.getDisplayName();
    }

    /** Gemini 응답에서 글자 부분만 꺼냄 (없으면 오류) */
    @SuppressWarnings("unchecked")
    private static String text(Map<String, Object> res) {
        if (res == null || !(res.get("candidates") instanceof List<?> cands) || cands.isEmpty()) {
            throw new IllegalStateException("Gemini 응답에 내용이 없어요");
        }
        Object c = ((Map<String, Object>) cands.get(0)).get("content");
        if (!(c instanceof Map<?, ?> content) || !(content.get("parts") instanceof List<?> parts)) {
            throw new IllegalStateException("Gemini 응답에 내용이 없어요");
        }
        StringBuilder sb = new StringBuilder();
        for (Object p : parts) {
            Map<String, Object> part = (Map<String, Object>) p;
            if (part.get("text") instanceof String s && !Boolean.TRUE.equals(part.get("thought"))) sb.append(s);
        }
        return sb.toString().strip();
    }

    /** {"title","body"} JSON 읽기. JSON 이 아니면 글 전체를 본문으로 */
    @SuppressWarnings("unchecked")
    private String[] parse(String text) {
        String t = text.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").strip();
        String title = null;
        String body = null;
        try {
            Map<String, Object> m = objectMapper.readValue(t, Map.class);
            title = m.get("title") instanceof String s ? s.strip() : null;
            body = m.get("body") instanceof String s ? s.strip() : null;
        } catch (RuntimeException e) {
            body = t;
        }
        if (body == null || body.isBlank()) throw new IllegalStateException("리뷰 본문이 비어 있어요");
        if (title == null || title.isBlank()) title = "AI 경기 리뷰";
        return new String[]{cut(title, 200), cut(body, 3000)};
    }

    /** 최대 길이로 자르기 */
    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
