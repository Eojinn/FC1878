import { useMemo, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';

/*
 * 경기 상세의 팬 평점: 선수 평점(1~10) · MOM 투표 · 경기 재미도(별 1~5)
 * 무료 데이터에는 출전 명단이 없어서 두 팀 선수단에서 직접 골라 매김.
 */

const ROLE_LABEL = { GK: '골키퍼', DF: '수비수', MF: '미드필더', FW: '공격수' };
const DEFAULT_SCORE = 6;

/** 점수 색: 8 이상 초록, 6 미만 빨강 */
const tone = (v) => (v >= 8 ? 'is-good' : v < 6 ? 'is-bad' : 'is-mid');

/** 별점 (onChange 가 있으면 눌러서 고를 수 있고, 없으면 보기만) */
function Stars({ value, onChange, size = 'md', label = '경기 재미도' }) {
  const [hover, setHover] = useState(0);
  const shown = hover || value || 0;
  if (!onChange) {
    return (
      <span className={`stars stars--${size}`} aria-label={`${label} 5점 만점에 ${value ?? 0}점`}>
        {[1, 2, 3, 4, 5].map((n) => (
          <span key={n} className={'star' + (n <= Math.round(value ?? 0) ? ' is-on' : '')}>★</span>
        ))}
      </span>
    );
  }
  return (
    <span className={`stars stars--${size} stars--input`} role="radiogroup" aria-label={label} onMouseLeave={() => setHover(0)}>
      {[1, 2, 3, 4, 5].map((n) => (
        <button key={n} type="button" role="radio" aria-checked={value === n} aria-label={`${n}점`}
                className={'star' + (n <= shown ? ' is-on' : '')}
                onMouseEnter={() => setHover(n)} onClick={() => onChange(value === n ? null : n)}>★</button>
      ))}
    </span>
  );
}

/** 팀별 평균 평점 목록 */
function TeamAverages({ team, rows }) {
  const [all, setAll] = useState(false);
  const list = all ? rows : rows.slice(0, 8);
  return (
    <div className="fr-team">
      <h3 className="fr-team__head"><Emblem src={team.logoUrl} name={team.name} size={22} />{team.name}</h3>
      {rows.length === 0 ? <p className="muted small">아직 평점을 받은 선수가 없어요.</p> : (
        <ol className="fr-avg">
          {list.map((p, i) => (
            <li key={p.playerId ?? p.name} className={i === 0 ? 'is-best' : ''}>
              {p.role && <span className={'pos-badge pos-badge--' + p.role}>{p.role}</span>}
              <span className="fr-avg__name">
                {p.playerId ? <Link to={`/players/${p.playerId}`}>{p.name}</Link> : p.name}
                {p.koreanName && <span className="muted small">{p.koreanName}</span>}
              </span>
              <span className="muted small">{p.count}명</span>
              <strong className={'fr-score num ' + tone(p.average)}>{p.average.toFixed(1)}</strong>
            </li>
          ))}
        </ol>
      )}
      {rows.length > 8 && (
        <button type="button" className="btn btn--ghost btn--sm" onClick={() => setAll((v) => !v)}>
          {all ? '접기' : `${rows.length - 8}명 더 보기`}
        </button>
      )}
    </div>
  );
}

/** 내 평점 편집: 팀 하나 */
function TeamEditor({ team, squad, mine, popular, mom, onScore, onAdd, onRemove, onMom }) {
  const rated = squad.filter((p) => mine[p.playerId] != null);
  const rest = squad.filter((p) => mine[p.playerId] == null);
  // 다른 팬들이 많이 매긴 선수 바로 추가
  const quick = popular.filter((p) => p.playerId && mine[p.playerId] == null && squad.some((s) => s.playerId === p.playerId)).slice(0, 6);
  const byRole = ['GK', 'DF', 'MF', 'FW'].map((r) => [r, rest.filter((p) => (p.role || 'MF') === r)]).filter(([, l]) => l.length);

  return (
    <div className="fr-edit-team">
      <h4 className="fr-team__head"><Emblem src={team.logoUrl} name={team.name} size={20} />{team.name}</h4>
      {squad.length === 0 && <p className="muted small">이 팀 선수단 정보가 아직 없어요.</p>}
      {rated.length > 0 && (
        <ul className="fr-rows">
          {rated.map((p) => {
            const v = mine[p.playerId];
            return (
              <li key={p.playerId} className="fr-row">
                <span className="fr-row__who">
                  {p.role && <span className={'pos-badge pos-badge--' + p.role}>{p.role}</span>}
                  <span className="fr-row__name">{p.koreanName || p.name}</span>
                </span>
                <input type="range" min="1" max="10" step="1" value={v} aria-label={`${p.name} 평점`}
                       className={'fr-range ' + tone(v)} onChange={(e) => onScore(p.playerId, Number(e.target.value))} />
                <strong className={'fr-score num ' + tone(v)}>{v}</strong>
                <button type="button" className={'fr-mom-btn' + (mom === p.playerId ? ' is-on' : '')}
                        aria-pressed={mom === p.playerId} title="이 선수를 MOM으로 뽑기"
                        onClick={() => onMom(mom === p.playerId ? null : p.playerId)}>MOM</button>
                <button type="button" className="fr-x" aria-label={`${p.name} 빼기`} onClick={() => onRemove(p.playerId)}>✕</button>
              </li>
            );
          })}
        </ul>
      )}
      {quick.length > 0 && (
        <div className="fr-quick">
          <span className="muted small">많이 평가된 선수</span>
          {quick.map((p) => (
            <button key={p.playerId} type="button" className="chip chip--sm" onClick={() => onAdd(p.playerId)}>+ {p.koreanName || p.name}</button>
          ))}
        </div>
      )}
      {rest.length > 0 && (
        <select className="fr-add" value="" aria-label={`${team.name} 선수 추가`}
                onChange={(e) => e.target.value && onAdd(Number(e.target.value))}>
          <option value="">+ 평점 매길 선수 추가</option>
          {byRole.map(([role, list]) => (
            <optgroup key={role} label={ROLE_LABEL[role]}>
              {list.map((p) => <option key={p.playerId} value={p.playerId}>{p.name}{p.koreanName ? ` (${p.koreanName})` : ''}</option>)}
            </optgroup>
          ))}
        </select>
      )}
    </div>
  );
}

/** 내 평점 입력 창 (재미도, MOM, 선수별 평점) */
function Editor({ fixture, data, onSaved, onClose }) {
  const init = data.mine;
  const [fun, setFun] = useState(init?.fun ?? null);
  const [mom, setMom] = useState(init?.momPlayerId ?? null);
  const [scores, setScores] = useState(() => Object.fromEntries((init?.ratings ?? []).map((r) => [r.playerId, r.score])));
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  /** 평점을 매길 선수 추가 (기본 점수로) */
  const add = (id) => setScores((s) => ({ ...s, [id]: DEFAULT_SCORE }));
  /** 선수 평점 빼기 (MOM 이었으면 MOM 도 해제) */
  const remove = (id) => {
    setScores((s) => { const n = { ...s }; delete n[id]; return n; });
    if (mom === id) setMom(null);
  };
  const count = Object.keys(scores).length;
  const empty = fun == null && mom == null && count === 0;

  /** 평점 저장 (clear 면 내 평점 전부 지우기) */
  const save = async (clear = false) => {
    setSending(true); setError('');
    try {
      const body = clear ? { fun: null, momPlayerId: null, ratings: [] }
        : { fun, momPlayerId: mom, ratings: Object.entries(scores).map(([playerId, score]) => ({ playerId: Number(playerId), score })) };
      onSaved(await api.saveRatings(fixture.id, body), clear ? '내 평점을 지웠어요.' : '평점을 저장했어요. 고마워요!');
    } catch (e) {
      setError(e.message);
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="fr-editor">
      <div className="fr-editor__fun">
        <span>경기 재미도</span>
        <Stars value={fun} onChange={setFun} size="lg" />
        <span className="muted small">{fun ? `${fun}점` : '별을 눌러 매겨 주세요'}</span>
      </div>
      <p className="muted small">
        출전 명단 정보가 없어서 선수단에서 직접 골라 매겨요. 뛴 선수만 골라 주세요. 막대를 움직여 1~10점, <strong>MOM</strong> 버튼으로 오늘의 선수를 뽑아요.
      </p>
      <div className="fr-cols">
        <TeamEditor team={fixture.home} squad={data.homeSquad} mine={scores} popular={data.home} mom={mom}
                    onScore={(id, v) => setScores((s) => ({ ...s, [id]: v }))} onAdd={add} onRemove={remove} onMom={setMom} />
        <TeamEditor team={fixture.away} squad={data.awaySquad} mine={scores} popular={data.away} mom={mom}
                    onScore={(id, v) => setScores((s) => ({ ...s, [id]: v }))} onAdd={add} onRemove={remove} onMom={setMom} />
      </div>
      {error && <p className="error-text">{error}</p>}
      <div className="fr-editor__actions">
        <span className="muted small">선수 {count}명{mom ? ' · MOM 선택함' : ''}</span>
        {init && <button type="button" className="btn btn--danger-ghost btn--sm" disabled={sending} onClick={() => save(true)}>내 평점 지우기</button>}
        <button type="button" className="btn btn--ghost btn--sm" disabled={sending} onClick={onClose}>취소</button>
        <button type="button" className="btn btn--primary btn--sm" disabled={sending || empty} onClick={() => save(false)}>
          {sending ? '저장 중…' : '평점 저장'}
        </button>
      </div>
    </div>
  );
}

/** 경기 상세의 팬 평점 영역 (결과 보기 + 내 평점 입력) */
export default function FanRatings({ fixture, onSaved }) {
  const { user } = useAuth();
  const location = useLocation();
  const { data, loading, error, setData } = useAsync(() => api.ratings(fixture.id), [fixture.id, user?.id]);
  const [editing, setEditing] = useState(false);
  const [notice, setNotice] = useState('');

  const momTop = data?.mom?.[0];
  const momTeam = useMemo(() => (momTop?.side === 'AWAY' ? fixture.away : fixture.home), [momTop, fixture]);

  if (loading) return <section className="card fan-ratings"><h2 className="fr-title">팬 평점</h2><p className="muted">불러오는 중…</p></section>;
  if (error || !data) return null;

  const closes = data.closesOn ? `${data.closesOn.slice(5, 7)}.${data.closesOn.slice(8, 10)}까지` : '';

  return (
    <section className="card fan-ratings" id="fan-ratings" aria-labelledby="fr-title">
      <div className="fr-head">
        <h2 id="fr-title" className="fr-title">팬 평점</h2>
        <span className="muted small">참여 {data.participants}명{data.open && closes ? ` · ${closes} 매길 수 있어요` : ''}</span>
      </div>

      {data.participants === 0 && !editing && (
        <p className="muted">{data.open ? '아직 평점을 남긴 팬이 없어요. 첫 평점을 남겨 보세요!' : data.closedReason}</p>
      )}

      {data.participants > 0 && (
        <>
          <div className="fr-summary">
            <div className="fr-box">
              <span className="fr-box__label">경기 재미도</span>
              <div className="fr-fun">
                <strong className="num">{data.funAverage != null ? data.funAverage.toFixed(1) : '-'}</strong>
                <Stars value={data.funAverage} size="md" />
              </div>
              <span className="muted small">{data.funCount}명 참여</span>
            </div>
            <div className="fr-box fr-box--mom">
              <span className="fr-box__label">팬 선정 MOM</span>
              {momTop ? (
                <>
                  <div className="fr-mom">
                    <Emblem src={momTeam.logoUrl} name={momTeam.name} size={36} />
                    <div>
                      {momTop.playerId ? <Link to={`/players/${momTop.playerId}`} className="fr-mom__name">{momTop.name}</Link>
                        : <strong className="fr-mom__name">{momTop.name}</strong>}
                      <span className="muted small">{[momTop.koreanName, momTeam.name].filter(Boolean).join(' · ')}</span>
                    </div>
                    <strong className="num fr-mom__pct">{momTop.percent}%</strong>
                  </div>
                  {data.mom.slice(1, 3).map((m) => (
                    <div key={m.playerId ?? m.name} className="fr-mom-sub">
                      <span>{m.koreanName || m.name}</span>
                      <span className="fr-mom-sub__bar"><span style={{ width: `${m.percent}%` }} /></span>
                      <span className="muted small num">{m.percent}%</span>
                    </div>
                  ))}
                </>
              ) : <p className="muted small">아직 MOM 투표가 없어요.</p>}
            </div>
          </div>
          <div className="fr-cols">
            <TeamAverages team={fixture.home} rows={data.home} />
            <TeamAverages team={fixture.away} rows={data.away} />
          </div>
        </>
      )}

      {editing ? (
        <Editor fixture={fixture} data={data} onClose={() => setEditing(false)}
                onSaved={(next, msg) => { setData(next); setEditing(false); setNotice(msg); onSaved?.(); }} />
      ) : data.open && (
        <div className="fr-cta">
          {user ? (
            <button type="button" className="btn btn--primary" onClick={() => { setNotice(''); setEditing(true); }}>
              {data.mine ? '내 평점 수정하기' : '선수 평점 매기기'}
            </button>
          ) : (
            <Link to="/login" state={{ from: location.pathname }} className="btn btn--primary">로그인하고 평점 매기기</Link>
          )}
          {data.mine && <span className="muted small">내 평점: 선수 {data.mine.ratings.length}명{data.mine.fun ? ` · 재미도 ${data.mine.fun}점` : ''}{data.mine.momPlayerId ? ' · MOM 투표함' : ''}</span>}
        </div>
      )}
      {!data.open && data.participants > 0 && <p className="muted small">{data.closedReason}</p>}
      {notice && <p className="muted small" role="status">{notice}</p>}
    </section>
  );
}
