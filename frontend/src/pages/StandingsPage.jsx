import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import Emblem from '../components/Emblem';
import FormDots from '../components/FormDots';
import LeadersTable from '../components/LeadersTable';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { useLeagues } from '../hooks/useLeagues';
import { zoneOf, zonesOf } from '../utils/zones';

const TABS = [
  { key: 'teams', label: '팀 순위' },
  { key: 'goals', label: '득점 순위' },
  { key: 'assists', label: '도움 순위' },
];

export default function StandingsPage() {
  const { leagues } = useLeagues();
  const [params, setParams] = useSearchParams();
  const leagueId = Number(params.get('league')) || leagues[0]?.id;
  const league = leagues.find((l) => l.id === leagueId);
  const type = TABS.some((t) => t.key === params.get('type')) ? params.get('type') : 'teams';
  const go = (next) => {
    const merged = { league: leagueId, type, ...next };
    setParams(Object.fromEntries(Object.entries(merged).filter(([k, v]) => v != null && !(k === 'type' && v === 'teams'))));
  };

  return (
    <div className="stack page-narrow">
      <h1 className="h1">순위</h1>
      <div className="tb-tabs standings-tabs" role="tablist" aria-label="순위 종류">
        {TABS.map((t) => (
          <button key={t.key} type="button" role="tab" aria-selected={type === t.key}
                  className={'tb-tab' + (type === t.key ? ' is-active' : '')} onClick={() => go({ type: t.key })}>
            {t.label}
          </button>
        ))}
      </div>
      <div className="chips">
        {leagues.map((l) => (
          <button key={l.id} type="button" className={'chip chip--emblem' + (l.id === leagueId ? ' is-active' : '')}
                  onClick={() => go({ league: l.id })}>
            <Emblem src={l.logoUrl} name={l.name} size={20} light />{l.name}
          </button>
        ))}
      </div>
      {type === 'teams' ? <TeamTable league={league} leagueId={leagueId} /> : <LeadersTable league={league} type={type} />}
    </div>
  );
}

function TeamTable({ league, leagueId }) {
  const { data, loading, error } = useAsync(
    () => (leagueId ? api.standings(leagueId) : Promise.resolve([])), [leagueId]);
  return (
      <section className="card table-wrap" aria-label={`${league?.name ?? ''} 순위표`}>
        <StateBox loading={loading} error={error} empty={!data?.length} emptyText="순위 정보가 아직 없어요.">
          <table className="table">
            <thead>
              <tr><th>#</th><th className="left">팀</th><th>경기</th><th>승</th><th>무</th><th>패</th><th>득실</th><th>승점</th><th title="왼쪽이 오래된 경기, 오른쪽이 가장 최근 경기">최근 5경기</th></tr>
            </thead>
            <tbody>
              {data?.map((s, i) => {
                const zone = zoneOf(league?.externalId, s.rank);
                const prev = i > 0 ? zoneOf(league?.externalId, data[i - 1].rank) : null;
                return (
                <tr key={s.team.id} className={i > 0 && (zone?.key ?? null) !== (prev?.key ?? null) ? 'zone-break' : undefined}>
                  <td className="rank-num zone-cell" title={zone?.label}>
                    {zone && <span className="zone-bar" style={{ background: zone.color }} aria-hidden="true" />}
                    {s.rank}
                  </td>
                  <td className="left"><Link to={`/teams/${s.team.id}`} className="team-cell team-cell--link"><Emblem src={s.team.logoUrl} name={s.team.name} size={24} />{s.team.name}</Link></td>
                  <td>{s.played}</td><td>{s.win}</td><td>{s.draw}</td><td>{s.lose}</td>
                  <td>{s.goalDiff > 0 ? `+${s.goalDiff}` : s.goalDiff}</td>
                  <td><strong className="num">{s.points}</strong></td>
                  <td><FormDots form={s.form} /></td>
                </tr>
                );
              })}
            </tbody>
          </table>
          {zonesOf(league?.externalId).length > 0 && (
            <div className="zone-legend">
              {zonesOf(league.externalId).map((z) => (
                <span key={z.key} className="zone-legend__item">
                  <span className="zone-legend__dot" style={{ background: z.color }} />
                  {z.label}
                  <span className="muted">{z.from === z.to ? `${z.from}위` : `${z.from}~${z.to}위`}</span>
                </span>
              ))}
              {league.externalId !== 2001 && (
                <p className="muted small zone-legend__note">유럽 대회 티켓은 컵 대회 우승팀과 리그별 추가 티켓에 따라 한두 자리 달라질 수 있어요.</p>
              )}
            </div>
          )}
        </StateBox>
      </section>
  );
}
