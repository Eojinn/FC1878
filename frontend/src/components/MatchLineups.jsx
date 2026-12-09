import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { formationRows, LINE_LABEL } from '../utils/matchLineup';
import Emblem from './Emblem';

/* 경기 상세의 라인업: 그라운드 위 선발 11명(포메이션대로) + 감독 · 교체 명단. 데이터: football-data.org (Deep Data 플랜) */

/** 그라운드 위 선수 한 명 (등번호 원 + 이름). 우리 DB 에 있는 선수면 선수 페이지로 */
function PitchPlayer({ p }) {
  const body = (
    <>
      <span className="lu-player__num num">{p.shirtNumber ?? ''}</span>
      <span className="lu-player__name">{p.name}</span>
    </>
  );
  return p.playerId
    ? <Link to={`/players/${p.playerId}`} className="lu-player" title={`${p.name} 선수 정보`}>{body}</Link>
    : <span className="lu-player" title={p.position || undefined}>{body}</span>;
}

/** 한 팀 진영: 골키퍼 줄부터 공격 줄까지 (원정 팀은 오른쪽에서 왼쪽으로) */
function Half({ team, side }) {
  const rows = formationRows(team.starters, team.formation);
  return (
    <div className={`lu-half is-${side}`}>
      {rows.map((row, i) => (
        <div key={`row-${i}`} className="lu-col">
          {row.map((p) => <PitchPlayer key={`${p.shirtNumber}-${p.name}`} p={p} />)}
        </div>
      ))}
    </div>
  );
}

/** 팀 이름 · 포메이션 · 감독 · 교체 명단 */
function TeamSheet({ info, team, side }) {
  return (
    <div className={`lu-sheet is-${side}`}>
      <div className="lu-sheet__head">
        <Emblem src={info.logoUrl} name={info.name} size={24} />
        <strong className="ellipsis">{info.name}</strong>
        {team.formation && <span className="lu-sheet__formation num">{team.formation}</span>}
      </div>
      {team.coach && <p className="lu-sheet__coach">감독 <strong>{team.coach}</strong></p>}
      {team.bench.length > 0 && (
        <>
          <h4 className="lu-sheet__title">교체 명단</h4>
          <ul className="lu-bench">
            {team.bench.map((p) => (
              <li key={`${p.shirtNumber}-${p.name}`}>
                <span className="lu-bench__num num">{p.shirtNumber ?? '-'}</span>
                {p.playerId ? <Link to={`/players/${p.playerId}`}>{p.name}</Link> : <span>{p.name}</span>}
                {p.line && <span className="lu-bench__pos">{LINE_LABEL[p.line]}</span>}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}

/** 경기 상세의 라인업 카드 (준비 중 / 발표 전 / 그라운드 + 명단) */
export default function MatchLineups({ fixture }) {
  const { data, loading, error } = useAsync(() => api.matchLineups(fixture.id), [fixture.id]);

  let body;
  if (loading) body = <p className="muted">라인업 불러오는 중…</p>;
  else if (error) body = <p className="muted">라인업을 불러오지 못했어요.</p>;
  else if (data?.preparing) {
    body = (
      <div className="lu-soon">
        <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" aria-hidden="true">
          <rect x="3" y="4" width="18" height="16" rx="2" /><path d="M12 4v16M3 9h3v6H3M21 9h-3v6h3" /><circle cx="12" cy="12" r="2.2" />
        </svg>
        <strong>라인업은 준비 중이에요</strong>
        <span>선발 명단과 포메이션을 곧 이곳에서 볼 수 있어요.</span>
      </div>
    );
  } else if (!data?.available) body = <p className="muted">{data?.message ?? '라인업 정보가 없어요.'}</p>;
  else {
    body = (
      <>
        <div className="lu-pitch" role="img" aria-label={`${fixture.home.name} ${data.home.formation ?? ''} 대 ${fixture.away.name} ${data.away.formation ?? ''} 선발 라인업`}>
          <Half team={data.home} side="home" />
          <Half team={data.away} side="away" />
        </div>
        <div className="lu-sheets">
          <TeamSheet info={fixture.home} team={data.home} side="home" />
          <TeamSheet info={fixture.away} team={data.away} side="away" />
        </div>
      </>
    );
  }

  return (
    <section className="card lu" aria-label="라인업">
      <h2 className="lu__title">
        라인업
        {data?.preparing && <span className="lu__badge">준비 중</span>}
      </h2>
      {body}
    </section>
  );
}
