import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import FixtureBoard from '../components/FixtureBoard';
import FixtureGroups from '../components/FixtureGroups';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { useLeagues } from '../hooks/useLeagues';
import { kstToday } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/** 특정 팀의 앞으로 7일 경기 */
function TeamFixtures({ teamId }) {
  const { data, loading, error } = useAsync(async () => {
    const days = await Promise.all([0, 1, 2, 3, 4, 5, 6].map((o) => api.fixtures({ date: kstToday(o), teamId })));
    return days.flat();
  }, [teamId]);
  return (
    <StateBox loading={loading} error={error} empty={!data?.length} emptyText="7일 안에 예정된 경기가 없어요.">
      <FixtureGroups groups={data || []} />
    </StateBox>
  );
}

/** 경기일정 화면 (predictMode 면 승부예측 화면: 예정 경기만) */
export default function FixturesPage({ predictMode = false }) {
  const { leagues } = useLeagues();
  const [params] = useSearchParams();
  const teamId = params.get('team');
  usePageTitle(predictMode ? '승부예측' : teamId ? '팀 경기일정' : '경기일정');

  return (
    <div className="stack page-narrow">
      <div className="section-head">
        <h1 className="h1">{predictMode ? '승부예측' : teamId ? '팀 경기일정' : '경기일정'}</h1>
        {teamId && <Link to={`/teams/${teamId}`} className="btn btn--ghost btn--sm">팀 정보·선수단 보기</Link>}
        {predictMode && <Link to="/predict/me" className="btn btn--ghost btn--sm">내 예측 기록</Link>}
      </div>
      {predictMode && (
        <p className="muted">
          예측할 경기를 골라 결과를 맞혀 보세요. 승무패 적중 +10P, 정확한 스코어까지 맞히면 +20P 더,
          남들이 잘 안 고른 결과를 맞히거나 연속으로 맞히면 보너스가 있어요.
        </p>
      )}
      {teamId ? <TeamFixtures teamId={teamId} /> : (
        <FixtureBoard key={params.get('date') || 'today'} initialDate={params.get('date')} leagues={leagues} onlyScheduled={predictMode}
                      emptyText={predictMode ? '이 날짜에는 예측할 수 있는 경기가 없어요.' : undefined} />
      )}
    </div>
  );
}
