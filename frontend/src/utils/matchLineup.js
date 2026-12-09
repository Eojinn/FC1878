/*
 * 경기 라인업을 그라운드에 놓기: 선발 11명 → 골키퍼 + 포메이션 줄 (예: "4-2-3-1" → 4 · 2 · 3 · 1명)
 */

const LINE_ORDER = { DF: 1, MF: 2, FW: 3 };

/**
 * 선발 명단을 줄로 나눔 (골키퍼 줄이 맨 앞, 그다음 수비 → 공격 순).
 * 포메이션 숫자 합이 필드 선수 수와 맞으면 그대로 나누고, 아니면 포지션(DF · MF · FW)별로 묶음
 * @return 선수 배열의 배열
 */
export function formationRows(starters = [], formation) {
  if (!starters.length) return [];
  const gk = starters.find((p) => p.line === 'GK') || starters[0];
  const rest = starters.filter((p) => p !== gk);
  // 포지션을 아는 선수만 수비 → 공격 순으로 (같은 줄 안에서는 받은 순서 그대로)
  const known = rest.every((p) => LINE_ORDER[p.line]);
  const ordered = known
    ? rest.map((p, i) => ({ p, i })).sort((a, b) => LINE_ORDER[a.p.line] - LINE_ORDER[b.p.line] || a.i - b.i).map((x) => x.p)
    : rest;

  const nums = (formation || '').split('-').map(Number).filter((n) => Number.isInteger(n) && n > 0);
  if (nums.length && nums.reduce((a, b) => a + b, 0) === ordered.length) {
    const rows = [];
    let at = 0;
    for (const n of nums) {
      rows.push(ordered.slice(at, at + n));
      at += n;
    }
    return [[gk], ...rows];
  }
  // 포메이션을 모르면 포지션별 (모르는 포지션은 미드필더 줄로)
  const by = { DF: [], MF: [], FW: [] };
  for (const p of rest) by[LINE_ORDER[p.line] ? p.line : 'MF'].push(p);
  return [[gk], by.DF, by.MF, by.FW].filter((r) => r.length);
}

/** 포지션 줄 → 짧은 한글 */
export const LINE_LABEL = { GK: '골키퍼', DF: '수비', MF: '미드필더', FW: '공격' };
