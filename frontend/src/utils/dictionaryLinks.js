import { DERBIES, TERMS } from '../data/dictionary';

/*
 * 챗봇 답변 속 축구 용어 · 더비 이름을 찾아 축구 사전 링크로 바꾸기 위한 목록.
 * "페널티킥 (PK)" · "옐로카드 · 레드카드" 처럼 한 칸에 여러 이름이 있으면 나눠서 각각 찾음.
 */

/** "오프사이드 (Offside)" 같은 이름을 찾을 이름들로 나눔 (두 글자 이상) */
function names(label) {
  return label.split(/[()·/]/).map((s) => s.trim()).filter((s) => s.length >= 2);
}

const ENTRIES = [
  ...TERMS.flatMap((t) => names(t.ko).map((name) => ({ name, id: t.id, to: `/dictionary#${t.id}`, title: t.desc }))),
  ...DERBIES.map((d) => ({ name: d.name, id: `derby:${d.id}`, to: `/dictionary?tab=derbies#${d.id}`, title: d.summary })),
].sort((a, b) => b.name.length - a.name.length); // 긴 이름 먼저 ("오프사이드 트랩"이 "오프사이드"보다 먼저)

/** 정규식 특수문자 앞에 \ 붙이기 */
const escape = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/** 영문 약어(VAR, xG …)는 단어 경계에서만, 한글은 그대로 */
const PATTERN = new RegExp(ENTRIES.map((e) => (/^[A-Za-z0-9 ]+$/.test(e.name)
  ? `(?<![A-Za-z0-9])${escape(e.name)}(?![A-Za-z0-9])` : escape(e.name))).join('|'), 'g');
const BY_NAME = new Map(ENTRIES.map((e) => [e.name, e]));

/**
 * 글을 [문자열 | { text, entry }] 조각으로 나눔.
 * seen: 이미 링크한 항목 id (한 답변에서 같은 용어는 처음 한 번만 링크)
 */
export function splitTerms(text, seen) {
  if (!ENTRIES.length) return [text];
  const out = [];
  let last = 0;
  for (const m of text.matchAll(PATTERN)) {
    const entry = BY_NAME.get(m[0]);
    if (!entry || seen.has(entry.id)) continue;
    seen.add(entry.id);
    if (m.index > last) out.push(text.slice(last, m.index));
    out.push({ text: m[0], entry });
    last = m.index + m[0].length;
  }
  if (last < text.length) out.push(text.slice(last));
  return out;
}
