/*
 * FC1878 로고: 방패 모양 엠블럼(축구공 오각형 + 18) + 글자 로고(FC 흰색 · 1878 빨강).
 * 둥근 빨간 네모였던 예전 마크가 유튜브 로고처럼 보여서, 축구 구단 엠블럼 느낌의 방패로 바꿈.
 * 파비콘(public/favicon.svg)도 같은 모양.
 */

/** 방패 엠블럼 (size: 세로 높이 px) */
export function LogoMark({ size = 36 }) {
  return (
    <svg className="logo-mark" width={Math.round(size * 48 / 56)} height={size} viewBox="0 0 48 56" aria-hidden="true">
      {/* 방패 바깥 (빨강) */}
      <path d="M24 1.5 L45 7.5 V26 C45 40.5 35.6 49.6 24 54.5 C12.4 49.6 3 40.5 3 26 V7.5 Z" fill="#D7263D" />
      {/* 위쪽 어두운 띠: 방패를 위아래로 나눠 엠블럼 느낌 */}
      <path d="M24 1.5 L45 7.5 V19 H3 V7.5 Z" fill="#9E1528" />
      {/* 안쪽 흰 테두리 */}
      <path d="M24 5.8 L41 10.6 V26 C41 37.9 33.4 45.6 24 49.9 C14.6 45.6 7 37.9 7 26 V10.6 Z"
            fill="none" stroke="#FFFFFF" strokeOpacity=".9" strokeWidth="1.6" />
      {/* 축구공 가운데 오각형 */}
      <path d="M24 8.6 L28.4 11.8 L26.7 17 H21.3 L19.6 11.8 Z" fill="#FFFFFF" />
      {/* 18 (1878 의 앞 두 자리) */}
      <text x="24" y="39.5" textAnchor="middle" fontFamily="'Space Grotesk', 'Segoe UI', Arial, sans-serif"
            fontSize="17" fontWeight="700" fill="#FFFFFF" letterSpacing="-0.5">18</text>
    </svg>
  );
}

/** 글자 로고: FC(흰색) + 1878(빨강) */
export function LogoText({ className = '' }) {
  return (
    <span className={'logo__text ' + className}>
      FC<span className="logo__year">1878</span>
    </span>
  );
}
