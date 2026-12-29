package Eojinn.FC1878.ranking;

import Eojinn.FC1878.badge.BadgeTag;
import Eojinn.FC1878.global.common.TimeUtil;
import Eojinn.FC1878.member.Member;
import Eojinn.FC1878.member.MemberRepository;
import Eojinn.FC1878.prediction.PredictionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Redis Sorted Set 기반 포인트 랭킹.
 * - ALL: 누적 포인트 (ranking:points)
 * - WEEK: 이번 주(월~일, 한국 시간) 받은 포인트 (ranking:week:2026-11-30 ← 그 주 월요일)
 * - MONTH: 이번 달 받은 포인트 (ranking:month:2026-11)
 * 주간 · 월간 키는 100일 뒤 자동 삭제.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RankingService {

    /** 랭킹 기간: 전체 / 이번 주 / 이번 달 */
    public enum Period { ALL, WEEK, MONTH;
        /** "week", "month" 같은 문자열을 기간으로 (모르는 값이면 전체) */
        public static Period of(String s) {
            if (s == null) return ALL;
            return switch (s.toLowerCase()) {
                case "week" -> WEEK;
                case "month" -> MONTH;
                default -> ALL;
            };
        }
    }

    private static final String KEY = "ranking:points";
    private static final Duration PERIOD_TTL = Duration.ofDays(100);

    private final StringRedisTemplate redis;
    private final MemberRepository memberRepository;
    private final PredictionRepository predictionRepository;

    /** 랭킹 한 줄 (순위, 회원, 포인트) */
    public record RankingEntry(long rank, Long memberId, String nickname, BadgeTag badge, long point) {
    }

    /** 기간 시작 (이번 주 월요일 0시 / 이번 달 1일 0시, 한국 시간). ALL 은 null */
    public static LocalDateTime periodStart(Period period, LocalDateTime t) {
        LocalDate d = t.toLocalDate();
        return switch (period) {
            case WEEK -> d.with(DayOfWeek.MONDAY).atStartOfDay();
            case MONTH -> d.withDayOfMonth(1).atStartOfDay();
            case ALL -> null;
        };
    }

    /** 기간별 Redis 키 (예: ranking:week:2026-12-07, ranking:month:2026-12) */
    static String key(Period period, LocalDateTime t) {
        return switch (period) {
            case ALL -> KEY;
            case WEEK -> "ranking:week:" + periodStart(Period.WEEK, t).toLocalDate();
            case MONTH -> "ranking:month:" + t.toLocalDate().toString().substring(0, 7);
        };
    }

    /** 탈퇴 등으로 랭킹에서 빼기 */
    public void remove(Long memberId) {
        LocalDateTime now = TimeUtil.nowKst();
        for (Period p : Period.values()) redis.opsForZSet().remove(key(p, now), String.valueOf(memberId));
    }

    /** 포인트 반영: 누적 + 이번 주 + 이번 달 */
    public void addScore(Long memberId, int delta) {
        LocalDateTime now = TimeUtil.nowKst();
        String id = String.valueOf(memberId);
        redis.opsForZSet().incrementScore(KEY, id, delta);
        for (Period p : List.of(Period.WEEK, Period.MONTH)) {
            String k = key(p, now);
            redis.opsForZSet().incrementScore(k, id, delta);
            redis.expire(k, PERIOD_TTL);
        }
    }

    /** 기간별 랭킹 상위 size 명 (Redis 정렬 집합에서 점수 높은 순) */
    @Transactional(readOnly = true)
    public List<RankingEntry> top(Period period, int size) {
        Set<TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(key(period, TimeUtil.nowKst()), 0, size - 1);
        if (tuples == null || tuples.isEmpty()) return List.of();

        List<Long> ids = tuples.stream().map(t -> Long.valueOf(Objects.requireNonNull(t.getValue()))).toList();
        Map<Long, Member> members = memberRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Member::getId, Function.identity()));

        List<RankingEntry> result = new ArrayList<>();
        long rank = 1;
        for (TypedTuple<String> t : tuples) {
            Long id = Long.valueOf(Objects.requireNonNull(t.getValue()));
            Member m = members.get(id);
            long score = t.getScore() == null ? 0 : t.getScore().longValue();
            if (score <= 0) continue;
            result.add(new RankingEntry(rank++, id, m == null ? "(탈퇴회원)" : m.getNickname(), m == null ? null : BadgeTag.of(m.getBadge()), score));
        }
        return result;
    }

    /** 내 순위 (1위부터, 랭킹에 없으면 빈 값) */
    public Optional<Long> myRank(Long memberId, Period period) {
        Long r = redis.opsForZSet().reverseRank(key(period, TimeUtil.nowKst()), String.valueOf(memberId));
        return Optional.ofNullable(r).map(v -> v + 1);
    }

    /** 이 기간에 받은 내 포인트 (ALL 이면 누적) */
    public long myScore(Long memberId, Period period) {
        Double s = redis.opsForZSet().score(key(period, TimeUtil.nowKst()), String.valueOf(memberId));
        return s == null ? 0 : s.longValue();
    }

    /** 서버 시작 시 DB 로 Redis 랭킹 재구성 (Redis 가 비었을 때 대비) */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void rebuild() {
        try {
            LocalDateTime now = TimeUtil.nowKst();
            redis.delete(KEY);
            for (Member m : memberRepository.findByPointGreaterThan(0)) {
                redis.opsForZSet().add(KEY, String.valueOf(m.getId()), m.getPoint());
            }
            for (Period p : List.of(Period.WEEK, Period.MONTH)) {
                String k = key(p, now);
                redis.delete(k);
                for (Object[] row : predictionRepository.sumEarnedSince(periodStart(p, now))) {
                    redis.opsForZSet().add(k, String.valueOf(row[0]), ((Number) row[1]).doubleValue());
                }
                redis.expire(k, PERIOD_TTL);
            }
        } catch (Exception e) {
            log.warn("랭킹 재구성 실패 (Redis 연결 확인): {}", e.getMessage());
        }
    }
}
