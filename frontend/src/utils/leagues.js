/*
 * 리그 · 대회 분류 (홈 왼쪽 메뉴 등). football-data.org 대회 ID 로 구분
 */

/** 분류 순서와 각 분류에 들어가는 대회 */
export const LEAGUE_GROUPS = [
  { key: 'top5', title: '인기 리그', tone: 'purple', ids: [2021, 2014, 2019, 2002, 2015] }, // 유럽 5대 리그
  { key: 'other', title: '그 밖의 1부 리그', tone: 'green', ids: [2003, 2017, 2013] },       // 에레디비시 · 프리메이라리가 · 브라질
  { key: 'second', title: '2부 리그', tone: 'orange', ids: [2016] },                          // 챔피언십
  { key: 'cup', title: '대회', tone: 'blue', ids: [2001, 2000, 2018] },                       // 챔피언스리그 · 월드컵 · 유로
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
