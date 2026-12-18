/*
 * 리그 · 대회 분류 (홈 왼쪽 메뉴 등). football-data.org 대회 ID 로 구분
 */

/**
 * 분류 순서와 각 분류에 들어가는 대회.
 * main: true 는 홈 왼쪽 메뉴에 보이는 분류, 나머지는 "전체 리그 보기" 화면(/leagues)에서만 보임
 */
export const LEAGUE_GROUPS = [
  { key: 'top5', title: '인기 리그', tone: 'purple', main: true, ids: [2021, 2014, 2019, 2002, 2015] }, // 유럽 5대 리그
  { key: 'cup', title: '주요 대회', tone: 'blue', main: true, ids: [2001, 2000, 2018] },               // 챔피언스리그 · 월드컵 · 유로
  { key: 'other', title: '그 밖의 1부 리그', tone: 'green', ids: [2003, 2017, 2013] },                  // 에레디비시 · 프리메이라리가 · 브라질
  { key: 'second', title: '2부 리그', tone: 'orange', ids: [2016] },                                    // 챔피언십
];

/**
 * 리그 목록을 분류별로 묶음 (분류 안에서는 위에 적은 순서, 비어 있는 분류는 뺌).
 * 분류에 없는 새 리그는 "그 밖의 1부 리그"에 넣음
 */
export function groupLeagues(leagues = []) {
  const known = new Set(LEAGUE_GROUPS.flatMap((g) => g.ids));
  return LEAGUE_GROUPS.map((g) => {
    const list = g.ids.map((id) => leagues.find((l) => l.externalId === id)).filter(Boolean);
    if (g.key === 'other') list.push(...leagues.filter((l) => !known.has(l.externalId)));
    return { ...g, leagues: list };
  }).filter((g) => g.leagues.length > 0);
}

/** 리그 한 줄 설명 (전체 리그 화면용) */
export const LEAGUE_INFO = {
  2021: '잉글랜드 1부',
  2014: '스페인 1부',
  2019: '이탈리아 1부',
  2002: '독일 1부',
  2015: '프랑스 1부',
  2001: '유럽 클럽 대항전',
  2000: '국가대표 · 4년마다',
  2018: '유럽 국가대표 · 4년마다',
  2003: '네덜란드 1부',
  2017: '포르투갈 1부',
  2013: '브라질 1부 · 1~12월 시즌',
  2016: '잉글랜드 2부',
};

/** 왼쪽 메뉴를 숨기는 화면: 넓게 쓰는 편집 화면 · 관리자 · 로그인 관련 */
const NO_MENU = ['/tacticboard', '/teambuilder', '/admin', '/login', '/signup', '/forgot-password',
  '/reset-password', '/verify-email', '/oauth/callback'];

/** 이 화면에서 왼쪽 리그 메뉴를 보여 줄지 (대진표처럼 화면을 넓게 쓰는 순위 화면도 숨김) */
export function showsLeagueMenu(location) {
  if (NO_MENU.some((p) => location.pathname === p || location.pathname.startsWith(`${p}/`))) return false;
  if (location.pathname === '/standings') {
    const q = new URLSearchParams(location.search);
    const teams = !q.get('type') || q.get('type') === 'teams';
    if (teams && q.get('stage') === 'knockout') return false;
  }
  return true;
}

/**
 * 국가대표 대회의 실제 대회 연도 (서버는 경기 · 순위가 없는 대회의 시즌을 설정값(올해 등)으로 돌려줘서 보정).
 * 월드컵은 2026 · 2030 …(4로 나눈 나머지 2), 유로는 2024 · 2028 …(4의 배수)인 해 중 season 이후 가장 가까운 해.
 * 다른 대회 · 시즌이 없으면 그대로
 */
export function tournamentYear(externalId, season) {
  if (!season) return season;
  const rest = externalId === 2000 ? 2 : externalId === 2018 ? 0 : null;
  if (rest == null) return season;
  return season + ((rest - (season % 4) + 4) % 4);
}

/** 한 해에 끝나는 국가대표 대회 (월드컵 · 유로) */
const ONE_YEAR_CUPS = [2000, 2018];

/** 시즌 표시 (2026 → "2026-27 시즌", 월드컵 · 유로는 실제 대회 연도로 "2026 대회") */
export function seasonText(season, externalId) {
  if (!season) return '';
  if (ONE_YEAR_CUPS.includes(externalId)) return `${tournamentYear(externalId, season)} 대회`;
  return `${season}-${String((season + 1) % 100).padStart(2, '0')} 시즌`;
}

/**
 * 통계가 순위 화면의 "통계" 탭으로 옮겨져서, 예전 통계 주소(/stats?…)를 순위 주소로 바꿈 (즐겨찾기 · 공유 링크용).
 * tab=players → 선수 기록(view=players, 기록 종류 type → record), 그 밖 → 팀 기록. league · role · year 는 그대로
 */
export function statsToStandingsUrl(search) {
  const q = new URLSearchParams(search);
  const out = new URLSearchParams();
  if (q.get('league')) out.set('league', q.get('league'));
  out.set('type', 'stats');
  if (q.get('tab') === 'players') {
    out.set('view', 'players');
    if (q.get('type') && q.get('type') !== 'goals') out.set('record', q.get('type'));
    if (q.get('role')) out.set('role', q.get('role'));
    if (q.get('year')) out.set('year', q.get('year'));
  }
  return `/standings?${out}`;
}
