/*
 * 전술판 브라우저 저장 (자동 저장된 판 + 지금 판이 서버의 어느 저장본인지).
 * 공유 보기에서 "내 전술판으로 가져오기"를 하면 여기에 써 넣고 전술판 화면으로 이동.
 */
export const STORAGE_KEY = 'fc1878.tacticboard.v1';
export const SAVED_KEY = 'fc1878.tacticboard.saved'; // { id, title, shareCode } — 서버에 저장한 판이면

export function loadSavedMeta() {
  try { return JSON.parse(localStorage.getItem(SAVED_KEY)) || null; } catch { return null; }
}

export function storeSavedMeta(meta) {
  try {
    if (meta) localStorage.setItem(SAVED_KEY, JSON.stringify(meta));
    else localStorage.removeItem(SAVED_KEY);
  } catch { /* 저장 공간이 막혀 있으면 무시 */ }
}

/** 판을 전술판 화면에 넣어 두기 (다음에 전술판을 열면 이 판으로 시작) */
export function putBoard(board, meta = null) {
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(board)); } catch { /* 무시 */ }
  storeSavedMeta(meta);
}

export const shareUrl = (code) => `${window.location.origin}/tactics/${code}`;

/** 클립보드 복사 (안 되는 환경이면 false) */
export async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    return false;
  }
}
