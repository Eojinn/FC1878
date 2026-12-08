package Eojinn.FC1878.prediction;

/** 승부예측 선택: 홈 승 / 무승부 / 원정 승 */
public enum Pick {
    HOME, DRAW, AWAY;

    /** 경기 점수로 결과 판단 (홈이 많으면 HOME, 적으면 AWAY, 같으면 DRAW) */
    public static Pick resultOf(int home, int away) {
        if (home > away) return HOME;
        if (home < away) return AWAY;
        return DRAW;
    }
}
