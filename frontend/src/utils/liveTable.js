/**
 * 실시간 순위표 계산
 * - standings: 저장된 순위표 (끝난 경기까지)
 * - matches: [{ fixture, homePending, awayPending }] 진행 중이거나, 끝났지만 순위표에 아직 안 들어간 경기
 * 현재 스코어대로 끝난다고 보고 승점 → 득실차 → 다득점 순으로 다시 정렬 (같으면 원래 순위)
 */

export const LIVE_STATUSES = ['LIVE', 'FINISHED'];

/** 득점 · 실점으로 승(W) / 무(D) / 패(L) */
function resultOf(gf, ga) {
  if (gf > ga) return 'W';
  if (gf < ga) return 'L';
  return 'D';
}

/** 한 팀 입장에서 본 경기 정보 */
function sideOf(fixture, home) {
  const gf = (home ? fixture.homeScore : fixture.awayScore) ?? 0;
  const ga = (home ? fixture.awayScore : fixture.homeScore) ?? 0;
  return {
    fixtureId: fixture.id,
    status: fixture.status,
    elapsed: fixture.elapsed,
    home,
    opponent: home ? fixture.away : fixture.home,
    gf,
    ga,
    result: resultOf(gf, ga),
  };
}

/** 저장된 순위표에 진행 중 · 반영 전 경기를 더해서 예상 순위표를 만듦 */
export function applyLive(standings = [], matches = []) {
  const extra = new Map(); // teamId → [경기]
  for (const m of matches) {
    const f = m.fixture;
    if (!f || !LIVE_STATUSES.includes(f.status)) continue;
    if (m.homePending) extra.set(f.home.id, [...(extra.get(f.home.id) || []), sideOf(f, true)]);
    if (m.awayPending) extra.set(f.away.id, [...(extra.get(f.away.id) || []), sideOf(f, false)]);
  }

  const rows = standings.map((s) => {
    const games = extra.get(s.team.id) || [];
    const add = { played: 0, win: 0, draw: 0, lose: 0, goalsFor: 0, goalsAgainst: 0, points: 0 };
    for (const g of games) {
      add.played += 1;
      add.goalsFor += g.gf;
      add.goalsAgainst += g.ga;
      if (g.result === 'W') { add.win += 1; add.points += 3; }
      else if (g.result === 'D') { add.draw += 1; add.points += 1; }
      else add.lose += 1;
    }
    const goalsFor = s.goalsFor + add.goalsFor;
    const goalsAgainst = s.goalsAgainst + add.goalsAgainst;
    return {
      ...s,
      played: s.played + add.played,
      win: s.win + add.win,
      draw: s.draw + add.draw,
      lose: s.lose + add.lose,
      goalsFor,
      goalsAgainst,
      goalDiff: goalsFor - goalsAgainst,
      points: s.points + add.points,
      baseRank: s.rank,
      addedPoints: add.points,
      games,
    };
  });

  if (!rows.some((r) => r.games.length)) return rows; // 바뀐 게 없으면 원래 순위 그대로

  // 조가 있는 대회(월드컵 · 유로)는 조 안에서만 순위를 다시 매김
  rows.sort((a, b) => (a.group ?? '').localeCompare(b.group ?? '')
    || b.points - a.points || b.goalDiff - a.goalDiff || b.goalsFor - a.goalsFor || a.baseRank - b.baseRank);
  let rank = 0;
  return rows.map((r, i) => {
    rank = i > 0 && rows[i - 1].group === r.group ? rank + 1 : 1;
    return { ...r, rank };
  });
}

/** 실시간 스코어(/topic/live)로 받은 경기 한 건을 목록에 반영 */
export function mergeLiveFixture(matches = [], fixture, leagueId) {
  if (!fixture || fixture.league?.id !== leagueId) return matches;
  const i = matches.findIndex((m) => m.fixture.id === fixture.id);
  if (!LIVE_STATUSES.includes(fixture.status)) {
    return i < 0 ? matches : matches.filter((_, j) => j !== i); // 연기 · 취소 등
  }
  if (i >= 0) return matches.map((m, j) => (j === i ? { ...m, fixture } : m));
  // 새로 시작한 경기 (방금 끝난 경기도 순위표는 아직이니 더함)
  return [...matches, { fixture, homePending: true, awayPending: true }];
}

/** 순위표에 반영 중인 경기 수 */
export function countLive(matches = []) {
  return matches.filter((m) => m.fixture?.status === 'LIVE').length;
}
