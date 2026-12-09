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
const UP = { key: 'up', label: '자동 승격', color: '#3E7BFA' };
const PLAYOFF_UP = { key: 'up-po', label: '승격 플레이오프', color: '#E3A33C' };
const LIBERTADORES = { key: 'lib', label: '리베르타도레스', color: '#3E7BFA' };
const LIBERTADORES_Q = { key: 'lib-q', label: '리베르타도레스 예선', color: '#86A8FF' };
const SUDAMERICANA = { key: 'sud', label: '수다메리카나', color: '#E3A33C' };
const NEXT_ROUND = { key: 'next', label: '다음 라운드 진출', color: '#3E7BFA' };
const THIRD = { key: 'third', label: '조 3위 (성적순으로 일부 진출)', color: '#E3A33C' };

/** 18팀 리그 중 유럽 대회 티켓이 적은 리그 (에레디비시 · 프리메이라리가) */
const MID_18 = [
  { from: 1, to: 1, ...UCL }, { from: 2, to: 2, ...UCL_Q }, { from: 3, to: 3, ...UEL }, { from: 4, to: 4, ...UECL },
  { from: 16, to: 16, ...PLAYOFF_DOWN }, { from: 17, to: 18, ...DOWN },
];

/** 조별리그 (월드컵 · 유로): 조 안의 순위 기준 */
const GROUPS = [{ from: 1, to: 2, ...NEXT_ROUND }, { from: 3, to: 3, ...THIRD }];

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
  // 챔피언십 (24팀): 1~2위 승격, 3~6위 플레이오프로 한 팀 더 승격, 22~24위 강등
  2016: [{ from: 1, to: 2, ...UP }, { from: 3, to: 6, ...PLAYOFF_UP }, { from: 22, to: 24, ...DOWN }],
  2003: MID_18, // 에레디비시
  2017: MID_18, // 프리메이라리가
  // 브라질 세리에 A (20팀)
  2013: [{ from: 1, to: 4, ...LIBERTADORES }, { from: 5, to: 6, ...LIBERTADORES_Q },
    { from: 7, to: 12, ...SUDAMERICANA }, { from: 17, to: 20, ...DOWN }],
  2000: GROUPS, // 월드컵
  2018: GROUPS, // 유로
};

/** 조별리그로 순위를 매기는 대회 (월드컵 · 유로) */
export const GROUP_TOURNAMENTS = [2000, 2018];

/** 범례 아래 안내 문구 (없으면 null) */
export function zoneNote(leagueExternalId) {
  if ([2021, 2014, 2019, 2002, 2015, 2003, 2017].includes(leagueExternalId)) {
    return '유럽 대회 티켓은 컵 대회 우승팀과 리그별 추가 티켓에 따라 한두 자리 달라질 수 있어요.';
  }
  if (leagueExternalId === 2013) return '남미 대회 티켓은 컵 대회 우승팀에 따라 한두 자리 달라질 수 있어요.';
  if (GROUP_TOURNAMENTS.includes(leagueExternalId)) return '조 순위 기준이에요. 조 3위는 다른 조 3위들과 성적을 비교해 일부만 올라가요.';
  return null;
}

/** 이 리그의 구역 목록 (범례용). 모르는 리그면 [] */
export function zonesOf(leagueExternalId) {
  return BY_LEAGUE[leagueExternalId] ?? [];
}

/** 순위 → 구역 (없으면 null) */
export function zoneOf(leagueExternalId, rank) {
  return zonesOf(leagueExternalId).find((z) => rank >= z.from && rank <= z.to) ?? null;
}
