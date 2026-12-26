import { Link } from 'react-router-dom';
import Emblem from '../components/Emblem';
import StateBox from '../components/StateBox';
import { TOURNAMENT_LEAGUES } from '../components/TournamentView';
import { useLeagues } from '../hooks/useLeagues';
import { groupLeagues, LEAGUE_INFO } from '../utils/leagues';
import { usePageTitle } from '../hooks/usePageTitle';

/** 리그 카드 한 장: 엠블럼 · 이름 · 설명, 순위 · 통계 · (대회면) 토너먼트 바로가기 */
function LeagueCard({ league }) {
  const base = `/standings?league=${league.id}`;
  return (
    <li className="league-card">
      <Link to={base} className="league-card__main">
        <Emblem src={league.logoUrl} name={league.name} size={44} light />
        <span className="league-card__text">
          <strong className="ellipsis">{league.name}</strong>
          <span className="muted small">{LEAGUE_INFO[league.externalId] || league.country}</span>
        </span>
      </Link>
      <div className="league-card__links">
        <Link to={base} className="chip chip--sm">순위</Link>
        <Link to={`${base}&type=stats`} className="chip chip--sm">통계</Link>
        {TOURNAMENT_LEAGUES.includes(league.externalId) && (
          <Link to={`${base}&stage=knockout`} className="chip chip--sm">토너먼트</Link>
        )}
      </div>
    </li>
  );
}

/** 전체 리그 화면 (/leagues): 인기 리그 · 주요 대회 · 그 밖의 1부 리그 · 2부 리그를 분류별 카드로 */
export default function LeaguesPage() {
  usePageTitle('전체 리그');
  const { leagues, loading, error } = useLeagues();
  const groups = groupLeagues(leagues);
  return (
    <div className="stack-lg page-narrow">
      <div className="stack">
        <h1 className="h1">전체 리그</h1>
        <p className="muted">FC1878 에서 볼 수 있는 리그와 대회예요. 누르면 순위표로 가요.</p>
      </div>
      <StateBox loading={loading} error={error} empty={!leagues.length} emptyText="리그 데이터가 아직 없어요.">
        {groups.map((g) => (
          <section key={g.key} className="stack" aria-labelledby={`all-${g.key}`}>
            <h2 id={`all-${g.key}`} className={`h2 titled titled--${g.tone}`}>
              {g.title} <span className="muted small">{g.leagues.length}</span>
            </h2>
            <ul className="league-cards">
              {g.leagues.map((l) => <LeagueCard key={l.id} league={l} />)}
            </ul>
          </section>
        ))}
      </StateBox>
    </div>
  );
}
