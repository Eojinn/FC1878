import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { kstToday, num } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';
import MemberBadge from '../components/MemberBadge';

const PERIODS = [
  { key: 'all', label: '전체', title: '누적 포인트' },
  { key: 'week', label: '이번 주', title: '이번 주 받은 포인트' },
  { key: 'month', label: '이번 달', title: '이번 달 받은 포인트' },
];

/** 기간 안내: 이번 주 월요일 / 이번 달 1일부터 (한국 날짜 기준) */
function rangeLabel(period) {
  if (period === 'all') return '지금까지 모은 포인트';
  const today = kstToday();
  let start = today.slice(0, 8) + '01';
  if (period === 'week') {
    const dow = (new Date(today + 'T00:00:00Z').getUTCDay() + 6) % 7; // 월요일 = 0
    start = new Date(Date.parse(today + 'T00:00:00Z') - dow * 86400000).toISOString().slice(0, 10);
  }
  return `${start.slice(5, 7)}.${start.slice(8, 10)} ~ 오늘`;
}

/** 포인트 랭킹 화면 (전체 / 이번 주 / 이번 달, 내 순위) */
export default function RankingPage() {
  usePageTitle('포인트 랭킹');
  const { user } = useAuth();
  const [params, setParams] = useSearchParams();
  const period = PERIODS.some((p) => p.key === params.get('period')) ? params.get('period') : 'all';
  const meta = PERIODS.find((p) => p.key === period);
  const { data, loading, error } = useAsync(() => api.rankings(100, period), [period]);
  const { data: mine } = useAsync(() => (user ? api.myRank(period) : Promise.resolve(null)), [user?.id, period]);

  return (
    <div className="stack page-narrow">
      <div className="section-head">
        <h1 className="h1">포인트 랭킹</h1>
        {user && <Link to="/predict/me" className="btn btn--ghost btn--sm">내 예측 기록</Link>}
      </div>

      <div className="tb-tabs ranking-tabs" role="tablist" aria-label="랭킹 기간">
        {PERIODS.map((p) => (
          <button key={p.key} type="button" role="tab" aria-selected={period === p.key}
                  className={'tb-tab' + (period === p.key ? ' is-active' : '')}
                  onClick={() => setParams(p.key === 'all' ? {} : { period: p.key })}>
            {p.label}
          </button>
        ))}
      </div>

      {user && (
        <div className="card my-rank">
          <span>내 순위</span><strong className="num">{mine?.rank ?? '-'}위</strong>
          <span className="muted">{num(period === 'all' ? user.point : mine?.point ?? 0)}P</span>
          {user.currentStreak > 0 && <span className="streak-chip">🔥 {user.currentStreak}연속 적중 중</span>}
        </div>
      )}

      <section className="card side-card">
        <div className="side-card__head">
          <h2 className="h3">{meta.title}</h2>
          <span className="muted small">{rangeLabel(period)}</span>
        </div>
        <StateBox loading={loading} error={error} empty={!data?.length}
                  emptyText={period === 'all' ? '아직 랭킹이 없어요.' : `${meta.label} 적중한 사람이 아직 없어요. 첫 주인공이 되어 보세요!`}>
          <ol className="rank-list rank-list--full">
            {data?.map((u) => (
              <li key={u.memberId} className={user?.id === u.memberId ? 'is-me' : ''}>
                <span className={'rank-badge' + (u.rank <= 3 ? ` is-top is-r${u.rank}` : '')}>{u.rank}</span>
                <span className="grow">{u.nickname}<MemberBadge badge={u.badge} /></span>
                <strong className="num">{num(u.point)}P</strong>
              </li>
            ))}
          </ol>
        </StateBox>
      </section>
      <p className="muted small">주간 랭킹은 매주 월요일 0시, 월간 랭킹은 매달 1일 0시(한국 시간)에 새로 시작해요.</p>
    </div>
  );
}
