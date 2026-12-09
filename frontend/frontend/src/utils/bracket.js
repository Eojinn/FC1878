/*
 * 토너먼트 대진표 만들기: 라운드별 경기 목록 → 맞대결(1 · 2차전 묶음) → 대진표 순서
 */

/** 대진표에서 따로 보여 줄 라운드 (트리 밖) */
export const THIRD_PLACE = '3·4위전';

/** 두 팀을 순서와 상관없이 구분하는 키 */
const pairKey = (f) => [f.home.id, f.away.id].sort((a, b) => a - b).join('-');

/** 한 경기에서 이 팀이 넣은 골 (경기 전이면 null) */
const goalsOf = (f, teamId) => (f.home.id === teamId ? f.homeScore : f.awayScore);

/**
 * 한 라운드의 경기들을 맞대결로 묶음 (챔스 토너먼트처럼 1 · 2차전이 있으면 합계).
 * @return [{ key, teams:[A,B], legs, agg:[a,b]|null, winnerId, status:'done'|'live'|'upcoming', kickoffAt }]
 */
export function toTies(fixtures = []) {
  const map = new Map();
  for (const f of [...fixtures].sort((a, b) => a.kickoffAt.localeCompare(b.kickoffAt))) {
    const k = pairKey(f);
    if (!map.has(k)) map.set(k, { key: k, teams: [f.home, f.away], legs: [] });
    map.get(k).legs.push(f);
  }
  return [...map.values()].map((t) => {
    const [a, b] = t.teams;
    const played = t.legs.filter((f) => f.status === 'FINISHED' || f.status === 'LIVE');
    const agg = played.length
      ? [played.reduce((n, f) => n + (goalsOf(f, a.id) ?? 0), 0), played.reduce((n, f) => n + (goalsOf(f, b.id) ?? 0), 0)]
      : null;
    const live = t.legs.some((f) => f.status === 'LIVE');
    const done = t.legs.every((f) => f.status === 'FINISHED');
    let winnerId = null;
    if (done && agg) {
      if (agg[0] !== agg[1]) winnerId = agg[0] > agg[1] ? a.id : b.id;
      else {
        // 합계가 같으면 마지막 경기 승부차기
        const last = t.legs[t.legs.length - 1];
        if (last.homePenalty != null && last.awayPenalty != null && last.homePenalty !== last.awayPenalty) {
          winnerId = last.homePenalty > last.awayPenalty ? last.home.id : last.away.id;
        }
      }
    }
    const last = t.legs[t.legs.length - 1];
    const pens = last.homePenalty != null
      ? { [last.home.id]: last.homePenalty, [last.away.id]: last.awayPenalty } : null;
    return { ...t, agg, winnerId, pens, status: live ? 'live' : done ? 'done' : 'upcoming', kickoffAt: t.legs[0].kickoffAt };
  });
}

/**
 * 대진표 만들기: 결승에서 거꾸로 따라가며, 다음 라운드에서 만나는 맞대결끼리 위아래로 붙게 정렬.
 * 앞 라운드 맞대결 수가 다음 라운드의 딱 두 배일 때만 선으로 이어 줌 (linked)
 * @return { columns: [{ round, ties, linked }], third: tie[] }
 */
export function buildBracket(knockout = []) {
  const third = toTies(knockout.find((r) => r.round === THIRD_PLACE)?.fixtures);
  const rounds = knockout.filter((r) => r.round !== THIRD_PLACE).map((r) => ({ round: r.round, ties: toTies(r.fixtures) }));
  // 오른쪽(결승)부터 왼쪽으로 정렬
  for (let i = rounds.length - 2; i >= 0; i -= 1) {
    const next = rounds[i + 1].ties;
    const cur = rounds[i].ties;
    const ordered = [];
    for (const t of next) {
      for (const team of t.teams) {
        const feeder = cur.find((c) => !ordered.includes(c) && c.teams.some((x) => x.id === team.id));
        if (feeder) ordered.push(feeder);
      }
    }
    rounds[i].ties = [...ordered, ...cur.filter((c) => !ordered.includes(c))];
  }
  const columns = rounds.map((r, i) => ({
    ...r,
    linked: i < rounds.length - 1 && r.ties.length === rounds[i + 1].ties.length * 2,
  }));
  return { columns, third };
}

/** 결승이 끝났으면 우승 팀 (아니면 null) */
export function championOf(columns) {
  const final = columns[columns.length - 1];
  if (!final || final.round !== '결승' || final.ties.length !== 1) return null;
  const t = final.ties[0];
  return t.teams.find((x) => x.id === t.winnerId) || null;
}

/**
 * 양쪽 대진표로 나누기: 각 라운드의 앞쪽 절반은 왼쪽, 뒤쪽 절반은 오른쪽.
 * (buildBracket 순서상 앞 절반끼리 · 뒤 절반끼리 만나므로 결승에서 양쪽이 만남)
 * 마지막 라운드가 한 경기(결승)면 가운데 열로 뺌
 * @return { left: column[], center: column|null, right: column[] } (right는 가운데 → 바깥 순서)
 */
export function splitBracket(columns) {
  const last = columns[columns.length - 1];
  const center = last && last.ties.length === 1 ? last : null;
  const sides = center ? columns.slice(0, -1) : columns;
  const half = (c) => Math.ceil(c.ties.length / 2);
  // 한쪽만 보면 경기 수가 절반이 되므로, 이어지는지(linked)는 원래 값 그대로
  const left = sides.map((c) => ({ ...c, ties: c.ties.slice(0, half(c)) }));
  const right = sides.map((c) => ({ ...c, ties: c.ties.slice(half(c)) })).filter((c) => c.ties.length).reverse();
  return { left, center, right };
}
