/*
 * 팀빌더 "이미지로 저장": 세로 피치 위에 11명을 그린 PNG (1080 × 1350, SNS 세로 비율).
 * 선수 사진은 우리 서버(/api/lineup/photo/{id})를 거쳐 받아서 캔버스 저장이 막히지 않게 함.
 * 사진이 없으면 포지션 색 동그라미에 등번호
 */
import { displayName, slotLayout } from './lineup';

const W = 1080;
const H = 1350;
const HEAD = 150;
const PAD = 40;
const R = 62;
const ROLE_COLOR = { GK: '#C9A227', DF: '#3B6FD8', MF: '#2E9E5B', FW: '#D2354A' };

/** 이미지 불러오기 (실패하면 null, 사진 없이 그림) */
function loadImage(src) {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

/** 캔버스에 경기장 그리기 (잔디 줄무늬와 라인) */
function drawPitch(ctx, x, y, w, h) {
  const stripes = 10;
  for (let i = 0; i < stripes; i++) {
    ctx.fillStyle = i % 2 ? '#2D7A3F' : '#33864A';
    ctx.fillRect(x, y + (h / stripes) * i, w, h / stripes + 1);
  }
  ctx.strokeStyle = 'rgba(255,255,255,.75)';
  ctx.lineWidth = 4;
  ctx.strokeRect(x + 12, y + 12, w - 24, h - 24);
  ctx.beginPath(); ctx.moveTo(x + 12, y + h / 2); ctx.lineTo(x + w - 12, y + h / 2); ctx.stroke();
  ctx.beginPath(); ctx.arc(x + w / 2, y + h / 2, 92, 0, Math.PI * 2); ctx.stroke();
  const boxW = w * 0.56;
  const boxH = h * 0.14;
  ctx.strokeRect(x + (w - boxW) / 2, y + 12, boxW, boxH);
  ctx.strokeRect(x + (w - boxW) / 2, y + h - 12 - boxH, boxW, boxH);
  const small = w * 0.26;
  ctx.strokeRect(x + (w - small) / 2, y + 12, small, boxH * 0.42);
  ctx.strokeRect(x + (w - small) / 2, y + h - 12 - boxH * 0.42, small, boxH * 0.42);
}

/** 사진을 동그라미에 맞춰 그리기 (얼굴 위치가 있으면 얼굴 중심, 없으면 위쪽 가운데 기준) */
function drawPhoto(ctx, img, focus, cx, cy) {
  const D = R * 2;
  ctx.save();
  ctx.beginPath(); ctx.arc(cx, cy, R, 0, Math.PI * 2); ctx.clip();
  ctx.fillStyle = '#1b1416'; ctx.fillRect(cx - R, cy - R, D, D);
  if (focus && focus.w > 0 && focus.ratio > 0) {
    const k = Math.max(0.5 / focus.w, 1, 1 / focus.ratio);
    const hk = k * focus.ratio;
    const fy = focus.y - (focus.w * 0.1) / focus.ratio;
    const left = Math.min(0, Math.max(1 - k, 0.5 - focus.x * k));
    const top = Math.min(0, Math.max(1 - hk, 0.5 - fy * hk));
    ctx.drawImage(img, cx - R + left * D, cy - R + top * D, k * D, hk * D);
  } else {
    const s = Math.max(D / img.width, D / img.height);
    const dw = img.width * s;
    const dh = img.height * s;
    ctx.drawImage(img, cx - R + (D - dw) / 2, cy - R + (D - dh) * 0.18, dw, dh);
  }
  ctx.restore();
}

/** 캔버스에 가운데 정렬 글자 쓰기 (max 보다 길면 줄임) */
function text(ctx, str, x, y, { size = 26, weight = 800, color = '#fff', max } = {}) {
  ctx.font = `${weight} ${size}px Pretendard, "Noto Sans KR", "Apple SD Gothic Neo", sans-serif`;
  ctx.fillStyle = color;
  ctx.textAlign = 'center';
  ctx.shadowColor = 'rgba(0,0,0,.6)'; ctx.shadowBlur = 6;
  let s = str ?? '';
  if (max) while (s.length > 1 && ctx.measureText(s).width > max) s = s.slice(0, -1);
  ctx.fillText(s === str ? s : `${s}…`, x, y);
  ctx.shadowBlur = 0;
}

/** 라인업을 SNS용 세로 이미지(1080×1350 PNG)로 그려 Blob 으로 돌려줌 */
export async function renderLineupPng(lineup, numberFor) {
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#140B0D';
  ctx.fillRect(0, 0, W, H);
  ctx.textBaseline = 'alphabetic';
  text(ctx, lineup.title || '나의 베스트 11', W / 2, 78, { size: 46 });
  text(ctx, `${lineup.formation}  ·  FC1878 팀빌더`, W / 2, 122, { size: 24, weight: 600, color: '#C9B7BB' });

  const px = PAD;
  const py = HEAD;
  const pw = W - PAD * 2;
  const ph = H - HEAD - PAD;
  drawPitch(ctx, px, py, pw, ph);

  const layout = slotLayout(lineup.formation);
  const photos = await Promise.all(lineup.players.map((p) => (
    p && !p.custom && p.photoUrl ? loadImage(`/api/lineup/photo/${p.id}`) : Promise.resolve(null))));

  layout.forEach((slot, i) => {
    const p = lineup.players[i];
    const cx = px + (slot.left / 100) * pw;
    // 이름 두 줄이 아래 줄에 걸리지 않게 위아래를 조금 좁혀서 (골키퍼 90% → 약 81%)
    const cy = py + (0.05 + (slot.top / 100) * 0.85) * ph - 20;
    if (photos[i]) {
      drawPhoto(ctx, photos[i], p.photoFocus, cx, cy);
    } else {
      ctx.beginPath(); ctx.arc(cx, cy, R, 0, Math.PI * 2);
      ctx.fillStyle = p ? ROLE_COLOR[p.role ?? slot.role] ?? '#555' : 'rgba(255,255,255,.12)';
      ctx.fill();
      ctx.textBaseline = 'middle';
      text(ctx, p ? String(numberFor(p, i) ?? '') : '+', cx, cy + 2, { size: p ? 48 : 54, weight: 800, color: p ? '#fff' : 'rgba(255,255,255,.5)' });
      ctx.textBaseline = 'alphabetic';
    }
    ctx.beginPath(); ctx.arc(cx, cy, R, 0, Math.PI * 2);
    ctx.lineWidth = 5; ctx.strokeStyle = '#fff'; ctx.stroke();
    if (p && photos[i] && numberFor(p, i) != null) {
      ctx.beginPath(); ctx.arc(cx + R * 0.74, cy + R * 0.74, 22, 0, Math.PI * 2);
      ctx.fillStyle = ROLE_COLOR[p.role ?? slot.role] ?? '#555'; ctx.fill();
      ctx.lineWidth = 3; ctx.strokeStyle = '#fff'; ctx.stroke();
      ctx.textBaseline = 'middle';
      text(ctx, String(numberFor(p, i)), cx + R * 0.74, cy + R * 0.74 + 1, { size: 22 });
      ctx.textBaseline = 'alphabetic';
    }
    if (p) {
      text(ctx, displayName(p), cx, cy + R + 36, { size: 28, max: 200 });
      if (!p.custom && p.teamName) text(ctx, p.teamName, cx, cy + R + 64, { size: 19, weight: 600, color: '#E6DADC', max: 200 });
    }
  });

  return new Promise((resolve) => canvas.toBlob(resolve, 'image/png'));
}
