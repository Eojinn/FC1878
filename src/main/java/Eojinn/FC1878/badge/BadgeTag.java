package Eojinn.FC1878.badge;

/** 닉네임 옆에 보여 줄 뱃지 (글 · 댓글 · 랭킹 응답에 함께 내려감, 안 달았으면 null). tier: common · rare · epic · legendary */
public record BadgeTag(String code, String emoji, String name, String tier) {

    public static BadgeTag of(Badge b) {
        return b == null ? null : new BadgeTag(b.name(), b.emoji(), b.label(), b.tier().name().toLowerCase());
    }
}
