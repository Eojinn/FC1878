/*
 * 팀빌더(베스트 11) 데이터 · 저장 · 공유 링크.
 * lineup = { title, formation, players: [11칸: 선수 카드 | { custom: true, name } | null] }
 * 공유 링크: /teambuilder?f=4-3-3&t=제목&p=12,34,,~이름,...  (숫자 = 선수 id, ~ = 직접 입력한 이름, 빈칸 = 빈 자리)
 */
import { FORMATIONS, formationSlots, PITCH_H } from './formations';

export const LINEUP_KEY = 'fc1878.teambuilder.v1';
export const LINEUP_SAVED_KEY = 'fc1878.teambuilder.saved.v1';
export const MAX_SAVED = 20;
export const ROLE_LABEL = { GK: '골키퍼', DF: '수비수', MF: '미드필더', FW: '공격수' };

/** 빈 라인업 (선수 11칸 모두 비움) */
export const emptyLineup = (formation = '4-3-3') => ({
  title: '나의 베스트 11', formation, players: Array(11).fill(null),
});

/** 세로 피치(위쪽이 공격)에서 자리 위치 (%) */
export function slotLayout(formation) {
  return formationSlots(formation).map((s) => ({
    role: s.role,
    top: 90 - ((s.x - 5) / (47 - 5)) * 74,   // 골키퍼 90% → 공격수 16%
    left: 9 + (s.y / PITCH_H) * 82,
  }));
}

/** 선수의 포지션 (직접 입력한 선수면 처음 넣은 자리의 포지션) */
const playerRole = (p, fallback) => (p && !p.custom && p.role) || p?.slotRole || fallback;

/** 포메이션을 바꿀 때: 같은 포지션끼리 먼저 맞추고 남은 선수는 빈 자리에 */
export function rearrange(players, from, to) {
  const oldRoles = formationSlots(from).map((s) => s.role);
  const pool = players.map((p, i) => (p ? { ...p, slotRole: playerRole(p, oldRoles[i]) } : null)).filter(Boolean);
  const slots = formationSlots(to);
  const out = Array(slots.length).fill(null);
  slots.forEach((s, i) => {
    const k = pool.findIndex((p) => p.slotRole === s.role);
    if (k >= 0) out[i] = pool.splice(k, 1)[0];
  });
  slots.forEach((s, i) => {
    if (!out[i] && pool.length && s.role !== 'GK') out[i] = pool.shift();
  });
  return out.map((p) => (p ? stripSlotRole(p) : null));
}

/** 정리용으로 붙였던 자리 포지션 표시를 다시 뗌 */
const stripSlotRole = ({ slotRole, ...p }) => (p.custom ? { ...p, role: slotRole } : p); 

/** 팀 선수단(포지션 순 · 많이 뛴 순) → 포메이션에 맞는 11명 */
export function pickFromSquad(squad, formation) {
  const pool = [...squad];
  const slots = formationSlots(formation);
  const out = slots.map((s) => {
    const k = pool.findIndex((p) => p.role === s.role);
    return k >= 0 ? pool.splice(k, 1)[0] : null;
  });
  // 그 포지션 선수가 모자라면 골키퍼가 아닌 남은 선수로 (골키퍼 자리는 비워 둠)
  return out.map((p, i) => {
    if (p || slots[i].role === 'GK') return p;
    const k = pool.findIndex((x) => x.role !== 'GK');
    return k >= 0 ? pool.splice(k, 1)[0] : null;
  });
}

// ===== 저장 (이 브라우저) =====

/** 이 브라우저 저장소에서 읽기 (없거나 깨졌으면 기본값) */
function read(key, fallback) {
  try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; }
}
/** 이 브라우저 저장소에 쓰기 */
function write(key, value) {
  try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* 저장 공간이 막힌 브라우저 */ }
}

/** 만들던 라인업 불러오기 (형식이 맞지 않으면 빈 라인업) */
export function loadLineup() {
  const v = read(LINEUP_KEY, null);
  if (!v || !FORMATIONS.includes(v.formation) || !Array.isArray(v.players)) return emptyLineup();
  return { ...v, players: Array.from({ length: 11 }, (_, i) => v.players[i] ?? null) };
}
/** 만들던 라인업 저장 (바뀔 때마다) */
export const storeLineup = (lineup) => write(LINEUP_KEY, lineup);

/** 저장 목록 불러오기 */
export const loadSaved = () => read(LINEUP_SAVED_KEY, []);
/** 저장 목록 쓰기 (최대 개수까지) */
export function storeSaved(list) {
  write(LINEUP_SAVED_KEY, list.slice(0, MAX_SAVED));
}

// ===== 공유 링크 =====

/** 라인업을 공유 링크로 (선수는 id, 직접 입력한 선수는 ~이름) */
export function encodeShare(lineup) {
  const p = lineup.players.map((x) => {
    if (!x) return '';
    if (x.custom) return `~${x.name}`;
    return String(x.id);
  }).join(',');
  const params = new URLSearchParams({ f: lineup.formation, t: lineup.title ?? '', p });
  return `${window.location.origin}/teambuilder?${params.toString()}`;
}

/** URL 의 f · t · p → { formation, title, slots: [{ id } | { custom, name } | null] } (형식이 이상하면 null) */
export function decodeShare(params) {
  const f = params.get('f');
  const raw = params.get('p');
  if (!f || !FORMATIONS.includes(f) || raw == null) return null;
  const parts = raw.split(',').slice(0, 11);
  const slots = Array.from({ length: 11 }, (_, i) => {
    const v = (parts[i] ?? '').trim();
    if (!v) return null;
    if (v.startsWith('~')) return { custom: true, name: v.slice(1, 31) };
    return /^\d{1,12}$/.test(v) ? { id: Number(v) } : null;
  });
  return { formation: f, title: (params.get('t') ?? '').slice(0, 40) || '공유받은 베스트 11', slots };
}

/** 화면에 보일 이름: 한글 이름이 있으면 그걸, 아니면 성(마지막 단어) 위주로 짧게 */
export function displayName(p) {
  if (!p) return '';
  if (p.custom) return p.name;
  if (p.koreanName) return p.koreanName;
  const words = (p.name ?? '').split(' ');
  return words.length > 1 && p.name.length > 14 ? words[words.length - 1] : p.name;
}
