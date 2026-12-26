import { useEffect, useState } from 'react';
import { Link, Navigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import Emblem from '../components/Emblem';
import StateBox from '../components/StateBox';
import { kickoffLabel, num } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/* 내 예측 기록: 요약(적중률 · 연속 적중 · 받은 포인트) + 경기별 예측 목록 */

const FILTERS = [
  { key: 'all', label: '전체' },
  { key: 'pending', label: '결과 대기' },
  { key: 'win', label: '적중' },
  { key: 'lose', label: '실패' },
];

/** 고른 것을 글자로 ("토트넘 승", "무승부") */
const PICK_LABEL = (p, f) => (p === 'HOME' ? `${f.home.name} 승` : p === 'AWAY' ? `${f.away.name} 승` : '무승부');

/** 내 예측 통계 요약 칸들 (적중률, 받은 포인트, 연속 적중 등) */
function Summary({ s }) {
  const cells = [
    { label: '적중률', value: `${s.hitRate}%`, sub: `${num(s.wins)}승 ${num(s.losses)}패`, main: true },
    { label: '받은 포인트', value: `${num(s.earned)}P`, sub: `예측 ${num(s.total)}경기` },
    { label: '연속 적중', value: `${s.currentStreak}연속`, sub: `최고 ${s.bestStreak}연속` },
    { label: '스코어 적중', value: `${num(s.exactHits)}번`, sub: `소수 의견 적중 ${num(s.upsetHits)}번` },
  ];
  return (
    <div className="mypred-summary">
      {cells.map((c) => (
        <div key={c.label} className={'card mypred-stat' + (c.main ? ' is-main' : '')}>
          <span className="muted small">{c.label}</span>
          <strong className="num">{c.value}</strong>
          <span className="muted small">{c.sub}</span>
        </div>
      ))}
    </div>
  );
}

/** 예측 결과 태그 (대기 / 실패 / 적중 + 보너스 내역) */
function ResultTag({ item, rules }) {
  if (item.result === 'PENDING') return <span className="mypred-tag is-pending">대기</span>;
  if (item.result === 'LOSE') return <span className="mypred-tag is-lose">실패</span>;
  const bonus = [];
  if (item.exactHit) bonus.push(`스코어 +${rules.exactBonus}`);
  if (item.upsetHit) bonus.push(`소수 의견 +${rules.upsetBonus}`);
  if (item.streakBonus > 0) bonus.push(`연속 +${item.streakBonus}`);
  return (
    <span className="mypred-win">
      <span className="mypred-tag is-win">+{item.earnedPoint}P</span>
      {bonus.length > 0 && <span className="muted small">{bonus.join(' · ')}</span>}
    </span>
  );
}

/** 내 예측 한 줄 (경기, 고른 것, 결과) */
function Row({ item, rules }) {
  const f = item.fixture;
  const done = f.homeScore != null && f.awayScore != null && f.status === 'FINISHED';
  return (
    <li className={`mypred-row is-${item.result.toLowerCase()}`}>
      <Link to={`/fixtures/${f.id}`} className="mypred-row__link">
        <span className="mypred-row__meta muted small">
          <Emblem src={f.league.logoUrl} name={f.league.name} size={16} light />
          {f.league.name} · {kickoffLabel(f.kickoffAt)}
        </span>
        <span className="mypred-row__match">
          <span className="mypred-row__team is-home"><span className="mypred-row__name">{f.home.name}</span><Emblem src={f.home.logoUrl} name={f.home.name} size={22} /></span>
          <strong className="num mypred-row__score">{done ? `${f.homeScore} : ${f.awayScore}` : 'vs'}</strong>
          <span className="mypred-row__team"><Emblem src={f.away.logoUrl} name={f.away.name} size={22} /><span className="mypred-row__name">{f.away.name}</span></span>
        </span>
        <span className="mypred-row__pick">
          <span className="muted small">내 예측</span>
          <strong>{PICK_LABEL(item.pick, f)}</strong>
          {item.homeScorePick != null && <span className="num small">{item.homeScorePick} : {item.awayScorePick}</span>}
        </span>
        <ResultTag item={item} rules={rules} />
      </Link>
    </li>
  );
}

/** 내 승부예측 화면 (통계, 필터, 목록, 더 보기) */
export default function MyPredictionsPage() {
  usePageTitle('내 예측 기록');
  const { user, loading: authLoading } = useAuth();
  const [params, setParams] = useSearchParams();
  const filter = FILTERS.some((x) => x.key === params.get('filter')) ? params.get('filter') : 'all';
  const [state, setState] = useState({ data: null, items: [], page: 0, loading: true, error: null });

  // 필터가 바뀌면 첫 페이지부터
  useEffect(() => {
    if (!user) return undefined;
    let alive = true;
    setState((s) => ({ ...s, loading: true, error: null }));
    api.myPredictions({ filter, page: 0, size: 20 }).then(
      (data) => alive && setState({ data, items: data.items, page: 0, loading: false, error: null }),
      (error) => alive && setState({ data: null, items: [], page: 0, loading: false, error }),
    );
    return () => { alive = false; };
  }, [filter, user]);

  /** 다음 페이지 불러와서 목록 뒤에 붙이기 */
  const more = async () => {
    const next = state.page + 1;
    setState((s) => ({ ...s, loadingMore: true }));
    try {
      const data = await api.myPredictions({ filter, page: next, size: 20 });
      setState((s) => ({ ...s, data, items: [...s.items, ...data.items], page: next, loadingMore: false }));
    } catch (error) {
      setState((s) => ({ ...s, loadingMore: false, error }));
    }
  };

  if (!authLoading && !user) return <Navigate to="/login" state={{ from: '/predict/me' }} replace />;
  if (!user) return null;
  const { data } = state;
  const rules = data?.rules ?? { exactBonus: 20, upsetBonus: 5 };

  return (
    <div className="stack page-narrow">
      <div className="section-head">
        <h1 className="h1">내 예측 기록</h1>
        <div className="row-gap">
          <Link to="/predict" className="btn btn--primary btn--sm">예측하러 가기</Link>
          <Link to="/ranking" className="btn btn--ghost btn--sm">랭킹</Link>
        </div>
      </div>

      {data && <Summary s={data.summary} />}

      <div className="chips">
        {FILTERS.map((x) => (
          <button key={x.key} type="button" className={'chip' + (filter === x.key ? ' is-active' : '')}
                  onClick={() => setParams(x.key === 'all' ? {} : { filter: x.key })}>
            {x.label}
            {data && x.key !== 'all' && (
              <span className="muted"> {x.key === 'pending' ? data.summary.pending : x.key === 'win' ? data.summary.wins : data.summary.losses}</span>
            )}
          </button>
        ))}
      </div>

      <section className="card mypred-list">
        <StateBox loading={state.loading} error={state.error} empty={!state.items.length}
                  emptyText={filter === 'all' ? '아직 예측한 경기가 없어요. 승부예측에서 첫 예측을 해 보세요!' : '해당하는 예측이 없어요.'}>
          <ul>
            {state.items.map((it) => <Row key={it.id} item={it} rules={rules} />)}
          </ul>
          {data?.hasMore && (
            <button type="button" className="btn btn--ghost btn--block" disabled={state.loadingMore} onClick={more}>
              {state.loadingMore ? '불러오는 중…' : '더 보기'}
            </button>
          )}
        </StateBox>
      </section>
    </div>
  );
}
