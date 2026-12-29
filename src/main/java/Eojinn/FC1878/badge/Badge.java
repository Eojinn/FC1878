package Eojinn.FC1878.badge;

/**
 * 뱃지 상점 목록 (이모지 + 이름 + 가격). 포인트로 사서 닉네임 옆에 하나 달 수 있음.
 * 가격 기준: 승무패 적중 1번 = 10P. 순서가 곧 상점에 보이는 순서 (DB 에는 이름(code)으로 저장하니 이름은 바꾸지 않기).
 * 등급(tier)은 화면에서 뱃지 색 · 효과를 정함: 일반 → 레어 → 에픽 → 레전더리(빛이 지나가는 효과)
 */
public enum Badge {
    ROOKIE("⚽", "루키", "이제 막 예측을 시작한 새내기", 30, Tier.COMMON),
    FIRE("🔥", "불꽃", "뜨겁게 응원하는 열정 팬", 100, Tier.COMMON),
    SNIPER("🎯", "저격수", "스코어까지 노리는 한 방", 200, Tier.RARE),
    GLOVES("🧤", "거미손", "실점은 없다, 철벽 수비", 200, Tier.RARE),
    TACTICIAN("🧠", "전술가", "전술판 위의 지휘자", 300, Tier.RARE),
    ORACLE("🔮", "예언자", "결과를 미리 아는 듯한 감", 500, Tier.EPIC),
    STAR("⭐", "스타", "커뮤니티의 눈에 띄는 별", 700, Tier.EPIC),
    KING("👑", "킹", "예측판의 왕", 1000, Tier.LEGENDARY),
    CHAMPION("🏆", "챔피언", "모두가 우러러보는 최고의 자리", 2000, Tier.LEGENDARY);

    /** 뱃지 등급 (화면의 색 · 효과) */
    public enum Tier { COMMON, RARE, EPIC, LEGENDARY }

    private final String emoji;
    private final String label;
    private final String description;
    private final int price;
    private final Tier tier;

    Badge(String emoji, String label, String description, int price, Tier tier) {
        this.emoji = emoji;
        this.label = label;
        this.description = description;
        this.price = price;
        this.tier = tier;
    }

    public String emoji() { return emoji; }
    public String label() { return label; }
    public String description() { return description; }
    public int price() { return price; }
    public Tier tier() { return tier; }

    /** 이름으로 찾기 (없으면 null) */
    public static Badge of(String code) {
        if (code == null) return null;
        for (Badge b : values()) if (b.name().equals(code)) return b;
        return null;
    }
}
