/*
 * 순위표 구역 표시 (챔스권 · 유로파 · 컨퍼런스 · 강등권 …).
 * 리그는 football-data.org 대회 ID 로 구분. 2026-27 시즌 기준이고,
 * 실제 유럽 대회 티켓은 컵 대회 우승팀·리그별 추가 티켓에 따라 한두 자리 바뀔 수 있어요.
 */

const UCL = { key: 'ucl', label: '챔피언스리그', color: '#3E7BFA' };
const UCL_Q = { key: 'ucl-q', label: '챔피언스리그 예선', color: '#86A8FF' };
const UEL = { key: 'uel', label: '유로파리그', color: '#E3A33C' };
const UECL = { key: 'uecl', label: '컨퍼런스리그', color: '#2FA36B' };
const PLAYOFF_DOWN = { key: 'rel-po', label: '강등 플레이오프', color: '#E07A8A' };
const DOWN = { key: 'rel', label: '강등', color: '#D7263D' };

/** 20팀 리그 (프리미어리그 · 라리가 · 세리에 A) */
const TOP4_20 = [
  { from: 1, to: 4, ...UCL }, { from: 5, to: 5, ...UEL }, { from: 6, to: 6, ...UECL }, { from: 18, to: 20, ...DOWN },
];

const BY_LEAGUE = {
  2021: TOP4_20, // 프리미어리그
  2014: TOP4_20, // 라리가
  2019: TOP4_20, // 세리에 A
  // 분데스리가 (18팀): 16위는 2부 3위와 승강 플레이오프
  2002: [{ from: 1, to: 4, ...UCL }, { from: 5, to: 5, ...UEL }, { from: 6, to: 6, ...UECL },
    { from: 16, to: 16, ...PLAYOFF_DOWN }, { from: 17, to: 18, ...DOWN }],
  // 리그 1 (18팀): 4위는 챔스 예선, 16위는 승강 플레이오프
  2015: [{ from: 1, to: 3, ...UCL }, { from: 4, to: 4, ...UCL_Q }, { from: 5, to: 5, ...UEL }, { from: 6, to: 6, ...UECL },
    { from: 16, to: 16, ...PLAYOFF_DOWN }, { from: 17, to: 18, ...DOWN }],
  // 챔피언스리그 리그 페이즈 (36팀): 1~8위 16강 직행, 9~24위 플레이오프, 25위부터 탈락
  2001: [{ from: 1, to: 8, key: 'r16', label: '16강 직행', color: '#3E7BFA' },
    { from: 9, to: 24, key: 'ko-po', label: '16강 플레이오프', color: '#E3A33C' },
    { from: 25, to: 36, key: 'out', label: '탈락', color: '#6B5A5F' }],
};

/** 이 리그의 구역 목록 (범례용). 모르는 리그면 [] */
export function zonesOf(leagueExternalId) {
  return BY_LEAGUE[leagueExternalId] ?? [];
}

/** 순위 → 구역 (없으면 null) */
export function zoneOf(leagueExternalId, rank) {
  return zonesOf(leagueExternalId).find((z) => rank >= z.from && rank <= z.to) ?? null;
}
