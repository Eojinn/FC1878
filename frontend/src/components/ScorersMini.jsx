import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';
import KorBadge from './KorBadge';
import StateBox from './StateBox';
import { playerHref, rowClick } from '../utils/playerLink';

/* 홈 사이드바의 득점 순위 TOP 5. 순위 화면의 큰 표(LeadersTable)와 파일을 나눠서,
   지난 대회 기록(pastTournaments) 같은 큰 데이터가 홈 첫 화면 번들에 들어가지 않게 함 */

/** 홈 사이드바: 득점 순위 TOP 5 */
export default function ScorersMini({ league }) {
  const navigate = useNavigate();
  const { data, error, loading } = useAsync(
    () => (league ? api.leaders(league.id, 'goals', 5) : Promise.resolve(null)), [league?.id]);
  const rows = data?.rows ?? [];
  return (
    <section className="card side-card" aria-label="득점 순위">
      <div className="side-card__head">
        <h2 className="h3 titled titled--orange">{league ? `${league.name} 득점` : '득점 순위'}</h2>
        {league && <Link to={`/standings?league=${league.id}&type=stats&view=players`} className="more">전체</Link>}
      </div>
      <StateBox loading={loading} error={error} empty={!rows.length} emptyText="득점 기록이 아직 없어요.">
        <ol className="scorers-mini">
          {rows.map((r) => (
            <li key={r.playerId ?? r.name} className={'is-clickable' + (r.korean ? ' is-korean' : '')} onClick={rowClick(navigate, playerHref(r))}>
              <span className="rank-num">{r.rank}</span>
              <Emblem src={r.team?.logoUrl} name={r.team?.name ?? r.name} size={22} />
              <span className="scorers-mini__name">
                <span className="scorers-mini__line">
                  <Link to={playerHref(r)}>{r.name}</Link>
                  {r.korean && <KorBadge />}
                </span>
                {r.koreanName && <span className="muted small">{r.koreanName}</span>}
              </span>
              <strong className="num">{r.goals}</strong>
            </li>
          ))}
        </ol>
      </StateBox>
    </section>
  );
}
