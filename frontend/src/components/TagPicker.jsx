import { useEffect, useId, useRef, useState } from 'react';
import { api } from '../api/api';
import Emblem from './Emblem';

/*
 * 글쓰기 팀 · 선수 태그: 이름(한글 · 영문 · 별명)으로 검색해서 최대 5개.
 * 선수는 선수 페이지가 있는(사이트 선수단에 있는) 선수만 태그할 수 있음.
 * tags: [{ type: 'TEAM' | 'PLAYER', id, name }]
 */

export const MAX_TAGS = 5;

/** 검색 결과 → 태그 후보 (선수는 /players/{id} 링크가 있는 것만) */
function candidates(res) {
  const teams = (res?.teams ?? []).map((t) => ({ type: 'TEAM', id: t.id, name: t.name, sub: t.subName, logo: t.logoUrl }));
  const players = (res?.players ?? []).map((p) => {
    const m = /^\/players\/(\d+)/.exec(p.link || '');
    return m ? { type: 'PLAYER', id: Number(m[1]), name: p.name, sub: [p.nameEn, p.teamName].filter(Boolean).join(' · '), logo: p.teamLogoUrl } : null;
  }).filter(Boolean);
  return [...teams.slice(0, 5), ...players.slice(0, 6)];
}

/** 태그 하나 (팀 / 선수 표시, 지우기 버튼) */
export function TagChip({ tag, onRemove }) {
  return (
    <span className={'tag-chip tag-chip--' + tag.type.toLowerCase()}>
      <span className="tag-chip__kind">{tag.type === 'TEAM' ? '팀' : '선수'}</span>
      {tag.name}
      {onRemove && <button type="button" aria-label={`${tag.name} 태그 빼기`} onClick={onRemove}>✕</button>}
    </span>
  );
}

/** 글쓰기 팀 · 선수 태그 고르기 (한글 · 별명 검색, 최대 5개) */
export default function TagPicker({ tags, onChange }) {
  const [q, setQ] = useState('');
  const [results, setResults] = useState([]);
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState(0);
  const boxRef = useRef(null);
  const listId = useId();
  const keyword = q.trim();
  const full = tags.length >= MAX_TAGS;
  const tagsRef = useRef(tags);
  useEffect(() => { tagsRef.current = tags; }, [tags]);

  // 입력이 멈추고 0.2초 뒤 검색
  useEffect(() => {
    if (!keyword) { setResults([]); return undefined; }
    let alive = true;
    const t = setTimeout(() => {
      api.search(keyword, 8).then((r) => {
        if (!alive) return;
        const list = candidates(r);
        setResults(list);
        // 이미 단 태그는 건너뛰고 첫 후보를 선택 상태로
        setActive(Math.max(0, list.findIndex((c) => !tagsRef.current.some((t) => t.type === c.type && t.id === c.id))));
      })
        .catch(() => alive && setResults([]));
    }, 200);
    return () => { alive = false; clearTimeout(t); };
  }, [keyword]);

  useEffect(() => {
    const onDown = (e) => { if (!boxRef.current?.contains(e.target)) setOpen(false); };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, []);

  /** 이미 단 태그인지 */
  const has = (c) => tags.some((t) => t.type === c.type && t.id === c.id);
  /** 태그 달기 */
  const add = (c) => {
    if (!c || full || has(c)) return;
    onChange([...tags, { type: c.type, id: c.id, name: c.name }]);
    setQ(''); setResults([]); setOpen(false); // 달고 나면 목록 닫기 (아래 버튼을 가리지 않게)
  };

  /** 키보드로 검색 결과 고르기 (↑↓ 이동, Enter 달기, Esc 닫기) */
  const onKeyDown = (e) => {
    if (e.key === 'ArrowDown') { e.preventDefault(); setActive((a) => Math.min(a + 1, results.length - 1)); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); setActive((a) => Math.max(a - 1, 0)); }
    else if (e.key === 'Enter') { e.preventDefault(); add(results[active]); }
    else if (e.key === 'Escape') setOpen(false);
  };

  return (
    <div className="tag-picker" ref={boxRef}>
      <div className="tag-picker__head">
        <span>팀 · 선수 태그 <span className="muted small">{tags.length} / {MAX_TAGS} · 태그하면 팀 · 선수 페이지에도 글이 보여요</span></span>
      </div>
      {tags.length > 0 && (
        <div className="tag-picker__chips">
          {tags.map((t) => <TagChip key={`${t.type}-${t.id}`} tag={t} onRemove={() => onChange(tags.filter((x) => x !== t))} />)}
        </div>
      )}
      <div className="tag-picker__search">
        <input value={q} disabled={full} onChange={(e) => { setQ(e.target.value); setOpen(true); }} onFocus={() => setOpen(true)}
               onKeyDown={onKeyDown} placeholder={full ? `태그는 ${MAX_TAGS}개까지예요` : '팀이나 선수 이름 (예: 토트넘, 손흥민, Arsenal)'}
               role="combobox" aria-expanded={open && results.length > 0} aria-controls={listId} aria-autocomplete="list"
               aria-label="태그할 팀이나 선수 검색" />
        {open && keyword && (
          <ul className="tag-picker__list" id={listId} role="listbox">
            {results.map((c, i) => (
              <li key={`${c.type}-${c.id}`} role="option" aria-selected={i === active} aria-disabled={has(c)}
                  className={'tag-picker__item' + (i === active ? ' is-active' : '') + (has(c) ? ' is-added' : '')}
                  onMouseEnter={() => setActive(i)} onMouseDown={(e) => { e.preventDefault(); add(c); }}>
                <Emblem src={c.logo} name={c.name} size={22} />
                <span className="tag-picker__name">{c.name}{c.sub && <small className="muted"> {c.sub}</small>}</span>
                <span className="tag-chip__kind">{c.type === 'TEAM' ? '팀' : '선수'}</span>
                {has(c) && <span className="muted small">추가됨</span>}
              </li>
            ))}
            {results.length === 0 && <li className="tag-picker__empty muted small">"{keyword}" 팀 · 선수를 찾지 못했어요</li>}
          </ul>
        )}
      </div>
    </div>
  );
}
