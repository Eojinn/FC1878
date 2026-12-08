package Eojinn.FC1878.prediction;

import Eojinn.FC1878.football.dto.FootballDtos.FixtureResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 승부예측 요청 · 응답 형식 모음 */
public final class PredictionDtos {
    /** 형식 모음이라 객체를 만들 일이 없어서 생성자를 막아 둠 */
    private PredictionDtos() {
    }

    /** homeScore · awayScore 는 선택 (정확한 스코어 예측). 보내면 둘 다, 그리고 pick 과 맞아야 함 */
    public record PredictRequest(@NotNull Pick pick,
                                 @Min(0) @Max(20) Integer homeScore,
                                 @Min(0) @Max(20) Integer awayScore) {
    }

    /** 포인트 규칙 (화면 안내용) */
    public record PointRules(int win, int exactBonus, int upsetBonus, int upsetPercent, int upsetMinTotal) {
    }

    /**
     * 경기 예측 카드: 홈 / 무 / 원정 비율 + 내 예측
     * my* 는 로그인했고 예측했을 때만 값이 있음. myResult: PENDING · WIN · LOSE
     */
    public record PredictionStatsResponse(Long fixtureId, long total,
                                          int homePercent, int drawPercent, int awayPercent,
                                          Pick myPick, Integer myHomeScore, Integer myAwayScore,
                                          PredictionResult myResult, Integer myEarned,
                                          boolean myExact, boolean myUpset, int myStreakBonus,
                                          PointRules rules) {
    }

    /* ===== 내 예측 기록 ===== */

    /** hitRate: 정산된 예측 중 적중 비율(%) */
    public record MySummary(long total, long pending, long wins, long losses, int hitRate,
                            long exactHits, long upsetHits, long earned, int currentStreak, int bestStreak) {
    }

    /** 내 예측 목록의 한 줄 (경기, 고른 것, 스코어 예측, 결과, 얻은 포인트와 보너스 내역) */
    public record MyPredictionItem(Long id, FixtureResponse fixture, Pick pick, Integer homeScorePick,
                                   Integer awayScorePick, PredictionResult result, int earnedPoint,
                                   boolean exactHit, boolean upsetHit, int streakBonus) {
    }

    /** 내 예측 화면 응답 (통계 요약, 목록, 페이지 정보, 포인트 규칙) */
    public record MyPredictionsResponse(MySummary summary, List<MyPredictionItem> items, int page, boolean hasMore,
                                        PointRules rules) {
    }
}
