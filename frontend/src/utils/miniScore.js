import { useSyncExternalStore } from 'react';

/*
 * 작은 스코어 창에 띄운 경기 목록 (브라우저에 저장 → 새로고침 · 다른 탭에서도 그대로).
 * { ids: [경기 id…], pos: { x, y } | null (끌어서 옮긴 위치), collapsed }
 */

const KEY = 'fc1878.miniScore';
/** 한 번에 띄울 수 있는 경기 수 */
export const MAX_PINNED = 3;
const DEFAULTS = { ids: [], pos: null, collapsed: false };
const listeners = new Set();
let cache = null;

/** 저장된 상태 읽기 (같은 내용이면 같은 객체를 돌려줘야 화면이 불필요하게 다시 그려지지 않음) */
function load() {
  if (cache) return cache;
  try {
    const v = JSON.parse(localStorage.getItem(KEY) || 'null');
    cache = v && Array.isArray(v.ids) ? { ...DEFAULTS, ...v } : DEFAULTS;
  } catch {
    cache = DEFAULTS;
  }
  return cache;
}

/** 상태 바꾸고 저장 · 알리기 */
function save(next) {
  cache = { ...load(), ...next };
  try { localStorage.setItem(KEY, JSON.stringify(cache)); } catch { /* 저장 못 해도 이번 화면에서는 동작 */ }
  listeners.forEach((l) => l());
}

function subscribe(l) {
  listeners.add(l);
  // 다른 탭에서 바꾸면 이 탭도 따라감
  const onStorage = (e) => { if (e.key === KEY) { cache = null; l(); } };
  window.addEventListener('storage', onStorage);
  return () => { listeners.delete(l); window.removeEventListener('storage', onStorage); };
}

/** 작은 스코어 창 상태 (바뀌면 다시 그림) */
export const useMiniScore = () => useSyncExternalStore(subscribe, load, () => DEFAULTS);

/** 경기 띄우기 (이미 있으면 그대로, 꽉 차면 가장 먼저 띄운 경기를 내림) */
export function pinFixture(id) {
  const { ids } = load();
  if (ids.includes(id)) return;
  save({ ids: [...ids, id].slice(-MAX_PINNED), collapsed: false });
}

/** 경기 내리기 */
export function unpinFixture(id) {
  save({ ids: load().ids.filter((x) => x !== id) });
}

/** 접기 / 펼치기 */
export const setCollapsed = (collapsed) => save({ collapsed });

/** 끌어서 옮긴 위치 저장 (null 이면 기본 위치) */
export const setPosition = (pos) => save({ pos });
