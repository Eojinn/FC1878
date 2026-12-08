package Eojinn.FC1878.review;

import java.time.LocalDateTime;

/**
 * AI 경기 리뷰 상태
 * - status: NOT_FINISHED(경기 전 · 중) · DISABLED(AI 키 없음) · NEED_RATINGS(평점이 더 필요) ·
 *           GENERATING(쓰는 중, 몇 초 뒤 다시 요청) · READY(리뷰 있음) · FAILED(AI 가 바빠서 실패, 잠시 뒤 다시)
 * - refreshing: 리뷰가 있는데 평점이 많이 늘어서 새로 쓰는 중
 */
public record ReviewResponse(String status, String title, String body, int ratingCount, LocalDateTime writtenAt,
                             long participants, int minRatings, boolean refreshing) {

    /** 리뷰 내용 없이 상태만 담은 응답 */
    static ReviewResponse simple(String status, long participants, int minRatings) {
        return new ReviewResponse(status, null, null, 0, null, participants, minRatings, false);
    }
}
