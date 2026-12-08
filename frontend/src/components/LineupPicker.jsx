import { useEffect, useRef, useState } from 'react';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { ROLE_LABEL, displayName } from '../utils/lineup';
import Emblem from './Emblem';
import PlayerAvatar from './PlayerAvatar';

/*
 * 팀빌더에서 자리를 눌렀을 때 선수 고르기: 이름 검색(한글 · 영문) / 그 포지션 인기 선수 / 직접 입력.
 * 다른 자리에 이미 있는 선수를 고르면 두 자리를 바꿈
 */
export default function LineupPicker({ role, slotNo, current, takenIds, onPick, onClear, onClose }) {
  const [q, setQ] = useState('');
  const [results, setResults] = useState([]);
  const [searching, setSearching] = useState(false);
  const [custom, setCustom] = useState('');
  const [msg, setMsg] = useState('');
  const popular = useAsync(() => api.lineupPopular(role, 15), [role]);
  const keyword = q.trim();
  const boxRef = useRef(null);

  // 휴대폰에서는 고르기 창이 피치 아래에 있어서, 열리면 그쪽으로 스크롤
  useEffect(() => {
    if (window.matchMedia?.('(max-width: 900px)').matches) boxRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }, []);

  // 입력이 멈추고 0.25초 뒤 검색 (우리 DB 선수단에 있는 선수만 고를 수 있음)
  useEffect(() => {
    if (!keyword) return undefined;
    let alive = true;
    const timer = setTimeout(async () => {
      setSearching(true);
      try {
        const res = await api.search(keyword, 15);
        if (alive) setResults((res.players ?? []).filter((p) => p.type === 'SQUAD' && /^\/players\/\d+$/.test(p.link ?? '')));
      } catch {
        if (alive) setResults([]);
      } finally {
        if (alive) setSearching(false);
      }
    }, 250);
    return () => { alive = false; clearTimeout(timer); };
  }, [keyword]);

  /** 검색 결과에서 선수를 고르면 선수 카드 정보를 받아 자리에 넣음 */
  const pickSearch = async (r) => {
    setMsg('');
    try {
      const [card] = await api.lineupPlayers([Number(r.link.split('/').pop())]);
      if (card) onPick(card); else setMsg('선수 정보를 불러오지 못했어요.');
    } catch (e) { setMsg(e.message); }
  };

  const list = keyword ? results : popular.data ?? [];

  return (
    <aside ref={boxRef} className="card lb-picker" aria-label={`${slotNo}번 자리 선수 고르기`}>
      <div className="lb-picker__head">
        <div>
          <strong>{ROLE_LABEL[role]} 자리</strong>
          {current && <span className="muted small"> · 지금: {displayName(current)}</span>}
        </div>
        <button type="button" className="link-btn" onClick={onClose} aria-label="닫기">닫기</button>
      </div>

      <div className="search lb-picker__search">
        <input autoFocus value={q} onChange={(e) => setQ(e.target.value)} placeholder="선수 이름 (한글 · 영문)"
               aria-label="선수 검색" />
      </div>

      <p className="muted small lb-picker__label">
        {keyword ? (searching ? '찾는 중…' : `검색 결과 ${results.length}명`) : `인기 ${ROLE_LABEL[role]}`}
      </p>
      <ul className="lb-picker__list">
        {!keyword && popular.loading && <li className="muted small">불러오는 중…</li>}
        {keyword && !searching && results.length === 0 && <li className="muted small">찾는 선수가 없어요. 아래에서 이름을 직접 넣을 수도 있어요.</li>}
        {list.map((p) => {
          const id = keyword ? Number(p.link.split('/').pop()) : p.id;
          const placed = takenIds.includes(id);
          return (
            <li key={id}>
              <button type="button" className={'lb-pick' + (placed ? ' is-placed' : '')}
                      onClick={() => (keyword ? pickSearch(p) : onPick(p))}>
                <PlayerAvatar src={p.photoUrl} focus={p.photoFocus} name={p.name} role={p.role} size={36} />
                <span className="lb-pick__text">
                  <strong>{keyword ? p.name : displayName(p)}</strong>
                  <span className="muted small">{keyword ? p.nameEn ?? p.detail : p.koreanName ? p.name : p.position}</span>
                </span>
                {p.teamName && (
                  <span className="lb-pick__team">
                    <Emblem src={p.teamLogoUrl} name={p.teamName} size={18} />
                    <span className="small">{p.teamName}</span>
                  </span>
                )}
                {placed && <span className="lb-pick__placed small">배치됨 · 자리 바꾸기</span>}
              </button>
            </li>
          );
        })}
      </ul>
      {msg && <p className="error-text small">{msg}</p>}

      <form className="lb-picker__custom" onSubmit={(e) => {
        e.preventDefault();
        const name = custom.trim().slice(0, 30);
        if (name) { onPick({ custom: true, name, role }); setCustom(''); }
      }}>
        <input value={custom} onChange={(e) => setCustom(e.target.value)} maxLength={30}
               placeholder="목록에 없으면 이름 직접 입력 (레전드 등)" aria-label="이름 직접 입력" />
        <button type="submit" className="btn btn--ghost btn--sm" disabled={!custom.trim()}>넣기</button>
      </form>
      {current && <button type="button" className="btn btn--ghost btn--sm lb-picker__clear" onClick={onClear}>이 자리 비우기</button>}
    </aside>
  );
}
