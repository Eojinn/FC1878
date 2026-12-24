/*
 * 순위표 · 기록표에서 선수를 눌렀을 때 갈 곳.
 * 사이트 선수와 이어져 있으면(playerId) 선수 정보 화면, 아니면(지난 대회 기록 · 이름을 못 맞춘 세부 기록) 그 이름으로 선수 검색
 */

/** 선수 정보 화면 주소 (없으면 이름 검색 주소, 이름도 없으면 null) */
export function playerHref(row) {
  if (row?.playerId) return `/players/${row.playerId}`;
  return row?.name ? `/search?q=${encodeURIComponent(row.name)}` : null;
}

/** 선수 정보 화면으로 바로 가는지 (false 면 검색으로 찾아 들어감) */
export const hasPlayerPage = (row) => Boolean(row?.playerId);

/**
 * 표의 줄 · 카드 전체를 눌러도 이동하게 (안의 링크 · 버튼을 누른 경우와 글자를 드래그로 고른 경우는 그대로 둠).
 * 키보드는 줄 안의 선수 이름 링크로 이동
 */
export function rowClick(navigate, href) {
  return (e) => {
    if (!href || e.target.closest('a, button')) return;
    if (window.getSelection?.().toString()) return;
    if (e.ctrlKey || e.metaKey) window.open(href, '_blank', 'noopener');
    else navigate(href);
  };
}
