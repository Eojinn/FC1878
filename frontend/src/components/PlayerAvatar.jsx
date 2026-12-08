import { useState } from 'react';

/*
 * 선수 사진 (위키미디어 공용). 사진이 없거나 못 불러오면 지금처럼 포지션 배지(GK · DF · MF · FW)만.
 * focus(서버가 찾은 얼굴 위치)가 있으면 얼굴이 동그라미를 채우게 확대, 없으면 위쪽 가운데 기준으로 자름.
 * faceScale: 얼굴 너비가 동그라미의 몇 배가 될지 (목록 0.5 = 얼굴 위주, 선수 페이지 0.36 = 머리 · 어깨까지)
 * role 을 주면 사진 오른쪽 아래에 작은 포지션 표시
 */
export default function PlayerAvatar({ src, name = '', role, size = 34, focus, faceScale = 0.5 }) {
  const [brokenSrc, setBrokenSrc] = useState(null);
  const ok = src && brokenSrc !== src;

  if (!ok) {
    return role ? <span className={'pos-badge pos-badge--' + role}>{role}</span> : null;
  }
  const style = focus ? focusStyle(focus, faceScale) : null;
  return (
    <span className="player-avatar" style={{ width: size, height: size }}>
      <span className="player-avatar__clip">
        <img src={src} alt={name ? `${name} 사진` : ''} loading="lazy" referrerPolicy="no-referrer"
             className={style ? 'is-focused' : ''} style={style ?? undefined}
             onError={() => setBrokenSrc(src)} />
      </span>
      {role && <span className={'player-avatar__role pos-badge--' + role}>{role}</span>}
    </span>
  );
}

/**
 * 얼굴 위치(사진에 대한 비율) → 동그라미 안에서 사진 크기 · 위치 (%).
 * 얼굴 가운데를 동그라미 가운데로, 머리카락이 보이게 얼굴 높이의 10%만큼 위를 중심으로.
 * 사진이 동그라미를 다 덮도록(빈 곳이 안 생기게) 크기와 위치를 제한
 */
function focusStyle({ x, y, w, ratio }, faceScale = 0.5) {
  if (!(w > 0) || !(ratio > 0)) return null;
  const width = Math.max(faceScale / w, 1, 1 / ratio);   // 사진 너비 / 동그라미
  const height = width * ratio;                           // 사진 높이 / 동그라미
  const cy = y - (w * 0.1) / ratio;                       // 얼굴 높이 ≈ 얼굴 너비 (사진 높이 비율로 환산)
  const left = clamp(0.5 - x * width, 1 - width, 0);
  const top = clamp(0.5 - cy * height, 1 - height, 0);
  /** 비율(0~1)을 CSS 퍼센트 글자로 */
  const pct = (v) => `${(v * 100).toFixed(2)}%`;
  return { width: pct(width), height: pct(height), left: pct(left), top: pct(top) };
}

/** 값을 min ~ max 사이로 맞춤 */
const clamp = (v, min, max) => Math.min(max, Math.max(min, v));
