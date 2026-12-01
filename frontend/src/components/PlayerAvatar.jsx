import { useState } from 'react';

/*
 * 선수 사진 (위키미디어 공용). 사진이 없거나 못 불러오면 지금처럼 포지션 배지(GK · DF · MF · FW)만.
 * role 을 주면 사진 오른쪽 아래에 작은 포지션 표시
 */
export default function PlayerAvatar({ src, name = '', role, size = 34 }) {
  const [brokenSrc, setBrokenSrc] = useState(null);
  const ok = src && brokenSrc !== src;

  if (!ok) {
    return role ? <span className={'pos-badge pos-badge--' + role}>{role}</span> : null;
  }
  return (
    <span className="player-avatar" style={{ width: size, height: size }}>
      <img src={src} alt={name ? `${name} 사진` : ''} loading="lazy" referrerPolicy="no-referrer"
           onError={() => setBrokenSrc(src)} />
      {role && <span className={'player-avatar__role pos-badge--' + role}>{role}</span>}
    </span>
  );
}
