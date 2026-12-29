/** 뱃지 등급 이름 (서버의 tier: common · rare · epic · legendary) */
export const TIER_LABEL = { common: '일반', rare: '레어', epic: '에픽', legendary: '레전더리' };

/**
 * 닉네임 옆 뱃지: 등급 색 그라데이션 타일 안의 이모지 (레전더리는 빛이 지나가는 효과).
 * 서버가 준 { code, emoji, name, tier } — 안 달았으면 아무것도 안 그림. size="lg" 는 상점 카드용 큰 타일
 */
export default function MemberBadge({ badge, size }) {
  if (!badge) return null;
  const tier = TIER_LABEL[badge.tier] ? badge.tier : 'common';
  return (
    <span className={`member-badge tier-${tier}${size === 'lg' ? ' member-badge--lg' : ''}`}
          data-code={badge.code} title={`${badge.name} · ${TIER_LABEL[tier]}`} role="img" aria-label={`뱃지 ${badge.name}`}>
      <span className="member-badge__emoji" aria-hidden="true">{badge.emoji}</span>
    </span>
  );
}
