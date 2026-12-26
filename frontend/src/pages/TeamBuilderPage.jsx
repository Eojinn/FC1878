import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import LineupPicker from '../components/LineupPicker';
import PlayerAvatar from '../components/PlayerAvatar';
import TeamPicker from '../components/TeamPicker';
import { useAsync } from '../hooks/useAsync';
import { FORMATIONS } from '../utils/formations';
import {
  ROLE_LABEL, decodeShare, displayName, emptyLineup, encodeShare, loadLineup, loadSaved,
  pickFromSquad, rearrange, slotLayout, storeLineup, storeSaved,
} from '../utils/lineup';
import { renderLineupPng } from '../utils/lineupImage';
import { slotNumbers } from '../utils/positionNumber';
import { copyText } from '../utils/tacticStorage';
import { usePageTitle } from '../hooks/usePageTitle';

/*
 * 팀빌더 (/teambuilder): 포메이션을 고르고 자리마다 선수를 넣어 나만의 베스트 11 만들기.
 * 이 브라우저에 자동 저장 · 저장 목록, 공유 링크(선수 id 를 주소에), 이미지(PNG)로 저장. 로그인 필요 없음
 */

/** 팀빌더 화면 (베스트 11 만들기, 팀 불러오기, 저장 · 공유 링크 · 이미지 저장) */
export default function TeamBuilderPage() {
  usePageTitle('팀빌더');
  const [params, setParams] = useSearchParams();
  const [lineup, setLineup] = useState(loadLineup);
  const [selected, setSelected] = useState(null);
  const [notice, setNotice] = useState('');
  const [saved, setSaved] = useState(loadSaved);
  const [savedId, setSavedId] = useState(null);
  const [teamId, setTeamId] = useState(null);
  const [busy, setBusy] = useState(false);
  const { data: teams } = useAsync(() => api.teams().catch(() => []), []);

  const layout = slotLayout(lineup.formation);
  const numbers = slotNumbers(lineup.formation);
  const filled = lineup.players.filter(Boolean).length;
  const takenIds = lineup.players.filter((p) => p && !p.custom).map((p) => p.id);
  /** 자리에 보여 줄 번호: 실제 등번호가 있으면 그것, 없으면 포메이션 자리 번호 */
  const numberFor = (p, i) => (p && !p.custom && p.number != null ? p.number : numbers[i]);

  useEffect(() => { storeLineup(lineup); }, [lineup]);

  // 공유 링크(/teambuilder?f=…&p=…)로 열면 그 라인업을 불러오고 주소는 깔끔하게
  useEffect(() => {
    const shared = decodeShare(params);
    if (!shared) return undefined;
    let alive = true;
    const ids = shared.slots.filter((s) => s?.id).map((s) => s.id);
    (ids.length ? api.lineupPlayers(ids) : Promise.resolve([]))
      .then((cards) => {
        if (!alive) return;
        const byId = new Map(cards.map((c) => [c.id, c]));
        setLineup({
          title: shared.title,
          formation: shared.formation,
          players: shared.slots.map((s) => (s?.custom ? { custom: true, name: s.name } : s?.id ? byId.get(s.id) ?? null : null)),
        });
        setSavedId(null);
        setNotice('공유받은 라인업을 불러왔어요. 고치면 이 브라우저에 저장돼요.');
      })
      .catch(() => { if (alive) setNotice('공유 링크의 선수를 불러오지 못했어요.'); })
      .finally(() => setParams({}, { replace: true }));
    return () => { alive = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  /** 라인업 바꾸기 */
  const update = (fn) => setLineup((l) => fn(l));

  /** 포메이션 바꾸기 (같은 포지션끼리 새 자리로) */
  const changeFormation = (f) => update((l) => ({ ...l, formation: f, players: rearrange(l.players, l.formation, f) }));

  /** i 번 자리에 선수 넣기 (이미 다른 자리에 있던 선수면 두 자리를 맞바꿈) */
  const place = (i, card) => update((l) => {
    const players = [...l.players];
    const j = card.custom ? -1 : players.findIndex((p) => p && !p.custom && p.id === card.id);
    if (j >= 0 && j !== i) players[j] = players[i];   // 다른 자리에 있던 선수면 두 자리를 바꿈
    players[i] = card;
    return { ...l, players };
  });

  /** i 번 자리 비우기 */
  const clearSlot = (i) => update((l) => ({ ...l, players: l.players.map((p, k) => (k === i ? null : p)) }));

  /** 고른 팀 선수단으로 11명 채우기 */
  const loadTeam = async () => {
    if (!teamId) { setNotice('불러올 팀을 먼저 골라 주세요.'); return; }
    setBusy(true);
    try {
      const squad = await api.lineupTeam(teamId);
      if (!squad.length) { setNotice('이 팀은 아직 선수단 정보가 없어요.'); return; }
      const team = teams?.find((t) => String(t.id) === String(teamId));
      update((l) => ({ ...l, title: `${team?.name ?? squad[0].teamName} 베스트 11`, players: pickFromSquad(squad, l.formation) }));
      setSavedId(null);
      setNotice('많이 뛴 선수 위주로 채웠어요. 무료 데이터라 실제 최근 선발과는 다를 수 있어요.');
    } catch (e) {
      setNotice(e.message);
    } finally {
      setBusy(false);
    }
  };

  /** 새 라인업 (모두 비우기) */
  const reset = () => { setLineup(emptyLineup(lineup.formation)); setSavedId(null); setSelected(null); setNotice('새 라인업을 시작했어요.'); };

  /** 지금 라인업을 저장 목록에 저장 (열어 둔 것이면 덮어쓰기) */
  const save = () => {
    const entry = { id: savedId ?? Date.now(), title: lineup.title || '나의 베스트 11', formation: lineup.formation,
      players: lineup.players, savedAt: new Date().toISOString() };
    const next = [entry, ...saved.filter((s) => s.id !== entry.id)];
    storeSaved(next);
    setSaved(next.slice(0, 20));
    setSavedId(entry.id);
    setNotice(savedId ? '저장한 라인업을 고쳐 저장했어요.' : '이 브라우저에 저장했어요. 아래 "저장한 라인업"에서 다시 열 수 있어요.');
  };

  /** 저장한 라인업 열기 */
  const open = (s) => { setLineup({ title: s.title, formation: s.formation, players: s.players }); setSavedId(s.id); setSelected(null); setNotice(`"${s.title}"을 열었어요.`); };
  /** 저장한 라인업 지우기 */
  const remove = (s) => { const next = saved.filter((x) => x.id !== s.id); storeSaved(next); setSaved(next); if (savedId === s.id) setSavedId(null); };

  /** 공유 링크 복사 */
  const share = async () => {
    const ok = await copyText(encodeShare(lineup));
    setNotice(ok ? '공유 링크를 복사했어요. 받은 사람은 로그인 없이 이 라인업을 볼 수 있어요.' : encodeShare(lineup));
  };

  /** 라인업을 PNG 이미지로 내려받기 */
  const exportPng = async () => {
    setBusy(true);
    try {
      const blob = await renderLineupPng(lineup, numberFor);
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = `fc1878-best11-${new Date().toISOString().slice(0, 10)}.png`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(a.href), 1000);
      setNotice('이미지로 저장했어요.');
    } catch {
      setNotice('이미지를 만들지 못했어요.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="stack lb">
      <div className="section-head">
        <div>
          <h1 className="h1">팀빌더</h1>
          <p className="muted small">포메이션을 고르고 자리를 눌러 나만의 베스트 11을 만들어 보세요</p>
        </div>
        <span className="muted small">{filled} / 11명</span>
      </div>

      <div className="lb-layout">
        <section className="lb-board">
          <input className="lb-title" value={lineup.title} maxLength={40} aria-label="라인업 이름"
                 onChange={(e) => update((l) => ({ ...l, title: e.target.value }))} />
          <div className="lb-pitch" role="group" aria-label={`${lineup.formation} 라인업`}>
            <div className="lb-pitch__lines" aria-hidden="true">
              <span className="lb-pitch__half" /><span className="lb-pitch__circle" />
              <span className="lb-pitch__box lb-pitch__box--top" /><span className="lb-pitch__box lb-pitch__box--bottom" />
            </div>
            {layout.map((s, i) => {
              const p = lineup.players[i];
              const photo = p && !p.custom && p.photoUrl;
              const real = p && !p.custom && p.number != null;
              return (
                <button key={i} type="button" style={{ left: `${s.left}%`, top: `${s.top}%` }}
                        className={'lb-slot' + (selected === i ? ' is-selected' : '') + (p ? ' is-filled' : '')}
                        aria-label={p ? `${ROLE_LABEL[s.role]} ${displayName(p)}` : `${ROLE_LABEL[s.role]} 자리 비어 있음`}
                        onClick={() => setSelected(i)}>
                  <span className={'lb-slot__face lb-role--' + s.role}>
                    {photo
                      ? <PlayerAvatar src={p.photoUrl} focus={p.photoFocus} name={p.name} size={60} />
                      : <span className={'lb-slot__num num' + (p && !real ? ' is-position' : '')}>{p ? numberFor(p, i) : '+'}</span>}
                    {photo && <span className={'lb-slot__badge num lb-role--' + s.role + (real ? '' : ' is-position')}>{numberFor(p, i)}</span>}
                  </span>
                  <span className="lb-slot__name">{p ? displayName(p) : s.role}</span>
                  {p && !p.custom && p.teamName && <span className="lb-slot__team">{p.teamName}</span>}
                </button>
              );
            })}
          </div>
          {notice && <p className="muted small lb-notice" role="status">{notice}</p>}
        </section>

        <div className="lb-side">
          {selected != null ? (
            <LineupPicker key={`${lineup.formation}-${selected}`} role={layout[selected].role} slotNo={selected + 1}
                          current={lineup.players[selected]} takenIds={takenIds}
                          onPick={(card) => { place(selected, card); setSelected(null); }}
                          onClear={() => { clearSlot(selected); setSelected(null); }}
                          onClose={() => setSelected(null)} />
          ) : (
            <>
              <section className="card lb-panel">
                <h2 className="h3">포메이션</h2>
                <div className="chips">
                  {FORMATIONS.map((f) => (
                    <button key={f} type="button" className={'chip chip--sm' + (lineup.formation === f ? ' is-active' : '')}
                            onClick={() => changeFormation(f)}>{f}</button>
                  ))}
                </div>
                <h2 className="h3">팀 선수단으로 채우기</h2>
                <div className="lb-team">
                  <TeamPicker teams={teams ?? []} value={teamId} onChange={setTeamId} emptyLabel="팀 고르기" />
                  <button type="button" className="btn btn--ghost btn--sm" disabled={busy} onClick={loadTeam}>불러오기</button>
                </div>
                <div className="lb-actions">
                  <button type="button" className="btn btn--primary btn--sm" onClick={save}>{savedId ? '고쳐 저장' : '저장'}</button>
                  <button type="button" className="btn btn--ghost btn--sm" disabled={!filled} onClick={share}>공유 링크</button>
                  <button type="button" className="btn btn--ghost btn--sm" disabled={busy || !filled} onClick={exportPng}>이미지로 저장</button>
                  <button type="button" className="btn btn--ghost btn--sm" onClick={reset}>새로 만들기</button>
                </div>
                <p className="muted small">자리를 누르면 선수를 고를 수 있어요. 이미 넣은 선수를 다른 자리에 고르면 두 자리가 바뀌어요.</p>
              </section>

              <section className="card lb-panel">
                <h2 className="h3">저장한 라인업 <span className="muted small">{saved.length}</span></h2>
                {saved.length === 0 ? <p className="muted small">아직 없어요. 저장하면 이 브라우저에 남아요.</p> : (
                  <ul className="lb-saved">
                    {saved.map((s) => (
                      <li key={s.id} className={savedId === s.id ? 'is-current' : ''}>
                        <button type="button" className="lb-saved__open" onClick={() => open(s)}>
                          <strong>{s.title}</strong>
                          <span className="muted small">{s.formation} · {s.players.filter(Boolean).length}명</span>
                        </button>
                        <button type="button" className="link-btn" onClick={() => remove(s)} aria-label={`${s.title} 삭제`}>삭제</button>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
