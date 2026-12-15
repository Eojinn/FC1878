import { Fragment, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import Emblem from '../components/Emblem';
import FormDots from '../components/FormDots';
import LeadersTable from '../components/LeadersTable';
import StateBox from '../components/StateBox';
import ChampionsHistory from '../components/ChampionsHistory';
import { GroupMatches, HISTORY_LEAGUES, KnockoutBracket, PastGroupGate, StageTabs, TOURNAMENT_LEAGUES, YearPicker } from '../components/TournamentView';
import { pastYears } from '../utils/pastTournaments';
import { useAsync } from '../hooks/useAsync';
import { useLiveScores } from '../hooks/useLiveScores';
import { useLeagues } from '../hooks/useLeagues';
import { applyLive, countLive, mergeLiveFixture } from '../utils/liveTable';
import { GROUP_TOURNAMENTS, zoneNote, zoneOf, zonesOf } from '../utils/zones';
import { groupLeagues } from '../utils/leagues';

/* 탭 아이콘 (선 아이콘, 글자색을 따라감) */
const svg = (children) => (
  <svg className="standings-tab__icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
       strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{children}</svg>
);
const TABS = [
  // 순위표: 줄 세 개 + 막대
  { key: 'teams', label: '팀 순위', icon: svg(<><path d="M8 6h12M8 12h12M8 18h12" /><path d="M4 6h.01M4 12h.01M4 18h.01" /></>) },
  // 공
  { key: 'goals', label: '득점 순위', icon: svg(<><circle cx="12" cy="12" r="9" /><path d="m12 7 4 3-1.5 4.5h-5L8 10z" /></>) },
  // 패스: 화살표
  { key: 'assists', label: '도움 순위', icon: svg(<><path d="M4 17c4-8 10-10 16-10" /><path d="m16 3 4 4-4 4" /></>) },
];

/** 순위 화면 (팀 순위 · 득점 순위 · 도움 순위 탭, 리그 고르기) */
export default function StandingsPage() {
  const { leagues } = useLeagues();
  const [params, setParams] = useSearchParams();
  const leagueId = Number(params.get('league')) || leagues[0]?.id;
  // 리그 / 대회 두 줄 (홈 왼쪽 메뉴와 같은 분류: 주요 대회 = 대회, 나머지 = 리그)
  const pickerRows = useMemo(() => {
    const groups = groupLeagues(leagues);
    return [
      { key: 'league', label: '리그', leagues: groups.filter((g) => g.key !== 'cup').flatMap((g) => g.leagues) },
      { key: 'cup', label: '대회', leagues: groups.find((g) => g.key === 'cup')?.leagues || [] },
    ].filter((r) => r.leagues.length > 0);
  }, [leagues]);
  const league = leagues.find((l) => l.id === leagueId);
  const type = TABS.some((t) => t.key === params.get('type')) ? params.get('type') : 'teams';
  // 월드컵 · 유로 · 챔스: 조별리그(리그 페이즈) / 토너먼트
  const isTournament = TOURNAMENT_LEAGUES.includes(league?.externalId);
  const stage = ['knockout', 'history'].includes(params.get('stage')) ? params.get('stage') : 'group';
  // 지난 대회 연도 (월드컵 2022 · 2018, 유로 2024). 없으면 이번 대회
  const yearParam = Number(params.get('year'));
  // 득점 · 도움 순위는 기록을 넣어 둔 대회만 (월드컵 2022 · 2018)
  const yearOptions = pastYears(league?.externalId, { leaders: type !== 'teams' });
  const year = isTournament && yearOptions.some((y) => y.year === yearParam) ? yearParam : null;
  /** 탭 · 리그 · 단계를 주소에 반영 (기본값은 주소에서 빼고, 리그를 바꾸면 단계는 처음으로) */
  const go = (next) => {
    const merged = { league: leagueId, type, stage: 'league' in next ? null : stage, year: 'league' in next ? null : year, ...next };
    setParams(Object.fromEntries(Object.entries(merged).filter(([k, v]) => v != null
      && !(k === 'type' && v === 'teams') && !(k === 'stage' && v === 'group'))));
  };

  return (
    // 대진표는 열이 많아서 넓게
    <div className={'stack page-narrow' + (type === 'teams' && isTournament && stage === 'knockout' ? ' is-wide' : '')}>
      <h1 className="h1">순위</h1>
      {/* 리그(정규 시즌)와 대회(챔스 · 월드컵 · 유로)를 줄로 나눠 고르기 */}
      <div className="league-picker">
        {pickerRows.map((row) => (
          <div key={row.key} className="league-picker__row" role="group" aria-label={row.label}>
            <span className={`league-picker__label is-${row.key}`}>{row.label}</span>
            <div className="chips">
              {row.leagues.map((l) => (
                <button key={l.id} type="button" className={'chip chip--emblem' + (l.id === leagueId ? ' is-active' : '')}
                        aria-pressed={l.id === leagueId} onClick={() => go({ league: l.id })}>
                  <Emblem src={l.logoUrl} name={l.name} size={20} light />{l.name}
                </button>
              ))}
            </div>
          </div>
        ))}
      </div>
      {/* 순위 종류: 팀 · 득점 · 도움 — 리그를 고른 다음 순위표 바로 위에 (카드 모양 + 빨간 선택 표시).
          대회는 그 아래에 조별리그 · 토너먼트 단계와 연도 고르기가 이어짐 */}
      <div className="standings-tabs" role="tablist" aria-label="순위 종류">
        {TABS.map((t) => (
          <button key={t.key} type="button" role="tab" aria-selected={type === t.key}
                  className={'standings-tab' + (type === t.key ? ' is-active' : '')} onClick={() => go({ type: t.key })}>
            {t.icon}<span>{t.label}</span>
          </button>
        ))}
      </div>
      {type === 'teams' && isTournament && (
        <StageTabs externalId={league.externalId} stage={stage} onChange={(s) => go({ stage: s })} />
      )}
      {isTournament && (type !== 'teams' || stage !== 'history') && (
        <YearPicker leagueId={leagueId} externalId={league.externalId} year={year} leaders={type !== 'teams'}
                    onChange={(y) => go({ year: y })} />
      )}
      {type !== 'teams' && <LeadersTable league={league} type={type} year={year} />}
      {type === 'teams' && !isTournament && <TeamTable league={league} leagueId={leagueId} />}
      {type === 'teams' && isTournament && stage === 'group' && (
        // 이번 대회 조별리그가 아직 없으면 지난 대회(유로 2024) 조별리그를 대신 보여 줌
        <PastGroupGate leagueId={leagueId} externalId={league.externalId} year={year}>
          <TeamTable league={league} leagueId={leagueId} />
          {GROUP_TOURNAMENTS.includes(league.externalId) && <GroupMatches leagueId={leagueId} />}
        </PastGroupGate>
      )}
      {type === 'teams' && isTournament && stage === 'knockout' && <KnockoutBracket leagueId={leagueId} externalId={league.externalId} year={year} />}
      {type === 'teams' && isTournament && stage === 'history' && HISTORY_LEAGUES.includes(league.externalId) && (
        <ChampionsHistory leagueId={leagueId} externalId={league.externalId} />
      )}
    </div>
  );
}

/** 팀 순위표 (진행 중인 경기가 있으면 실시간 스코어와 예상 순위) */
function TeamTable({ league, leagueId }) {
  const { data, loading, error, setData } = useAsync(
    () => (leagueId ? api.liveStandings(leagueId) : Promise.resolve({ standings: [], matches: [] })), [leagueId]);
  const [applied, setApplied] = useState(true);
  const standings = data?.standings;
  const matches = data?.matches || [];
  const liveCount = countLive(matches);
  const hasExtra = matches.length > 0;

  // 실시간 스코어: 이 리그 경기면 목록에 반영 → 순위 다시 계산
  useLiveScores((fixture) => {
    setData((d) => (d ? { ...d, matches: mergeLiveFixture(d.matches, fixture, leagueId) } : d));
  }, Boolean(leagueId));

  // 경기가 있는 동안은 3분마다 순위표도 새로 받기 (끝난 경기가 순위표에 들어갔는지)
  useEffect(() => {
    if (!leagueId || !hasExtra) return undefined;
    const timer = setInterval(() => {
      api.liveStandings(leagueId).then((next) => setData(next), () => {});
    }, 180_000);
    return () => clearInterval(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [leagueId, hasExtra]);

  const rows = useMemo(() => {
    const base = data?.standings || [];
    return applied ? applyLive(base, data?.matches || []) : base.map((s) => ({ ...s, baseRank: s.rank, games: [] }));
  }, [data, applied]);

  return (
      <section className="card table-wrap" aria-label={`${league?.name ?? ''} 순위표`}>
        {hasExtra && (
          <div className="live-table__bar">
            <span className="live-table__status">
              {liveCount > 0
                ? <><span className="live-table__dot" aria-hidden="true" />진행 중 {liveCount}경기</>
                : '방금 끝난 경기'}
              <span className="muted small">
                {applied ? ' · 지금 스코어대로 끝난다고 본 예상 순위예요' : ' · 공식 순위표 기준이에요'}
              </span>
            </span>
            <button type="button" className={'chip chip--sm' + (applied ? ' is-active' : '')} aria-pressed={applied}
                    onClick={() => setApplied((v) => !v)}>
              실시간 반영
            </button>
          </div>
        )}
        <StateBox loading={loading} error={error} empty={!standings?.length} emptyText="순위 정보가 아직 없어요.">
          <table className="table">
            <thead>
              <tr><th>#</th><th className="left">팀</th><th>경기</th><th>승</th><th>무</th><th>패</th><th>득실</th><th>승점</th><th title="왼쪽이 오래된 경기, 오른쪽이 가장 최근 경기">최근 5경기</th></tr>
            </thead>
            <tbody>
              {rows.map((s, i) => {
                const zone = zoneOf(league?.externalId, s.rank);
                const prev = i > 0 ? zoneOf(league?.externalId, rows[i - 1].rank) : null;
                const live = s.games.some((g) => g.status === 'LIVE');
                // 월드컵 · 유로: 조가 바뀌는 줄 위에 "A조" 머리 줄
                const newGroup = s.group && (i === 0 || rows[i - 1].group !== s.group);
                return (
                <Fragment key={s.team.id}>
                {newGroup && (
                  <tr className="group-row"><th colSpan={9} scope="colgroup" className="left">{s.group}조</th></tr>
                )}
                <tr className={[i > 0 && !newGroup && (zone?.key ?? null) !== (prev?.key ?? null) ? 'zone-break' : '', live ? 'is-live-row' : '']
                      .filter(Boolean).join(' ') || undefined}>
                  <td className="rank-num zone-cell" title={zone?.label}>
                    {zone && <span className="zone-bar" style={{ background: zone.color }} aria-hidden="true" />}
                    {s.rank}
                    <RankMove from={s.baseRank} to={s.rank} />
                  </td>
                  <td className="left">
                    <div className="live-team">
                      <Link to={`/teams/${s.team.id}`} className="team-cell team-cell--link"><Emblem src={s.team.logoUrl} name={s.team.name} size={24} />{s.team.name}</Link>
                      {s.games.map((g) => <LiveChip key={g.fixtureId} game={g} />)}
                    </div>
                  </td>
                  <td>{s.played}</td><td>{s.win}</td><td>{s.draw}</td><td>{s.lose}</td>
                  <td>{s.goalDiff > 0 ? `+${s.goalDiff}` : s.goalDiff}</td>
                  <td>
                    <strong className={'num' + (live ? ' is-live' : '')}>{s.points}</strong>
                    {s.games.length > 0 && <span className={'live-pts' + (s.addedPoints ? '' : ' is-zero')}>+{s.addedPoints}</span>}
                  </td>
                  <td><FormDots form={s.form} /></td>
                </tr>
                </Fragment>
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
              {zoneNote(league.externalId) && (
                <p className="muted small zone-legend__note">{zoneNote(league.externalId)}</p>
              )}
            </div>
          )}
        </StateBox>
      </section>
  );
}

/** 원래 순위와 비교한 화살표 */
function RankMove({ from, to }) {
  if (from == null || from === to) return null;
  const up = to < from;
  return (
    <span className={'rank-move ' + (up ? 'is-up' : 'is-down')} title={`원래 ${from}위`}>
      {up ? '▲' : '▼'}{Math.abs(from - to)}
    </span>
  );
}

/** 팀 이름 옆 실시간 스코어 (예: LIVE 67' 2-1 vs 아스널) */
function LiveChip({ game }) {
  const live = game.status === 'LIVE';
  const label = { W: '이기는 중', D: '비기는 중', L: '지는 중' }[game.result];
  const opp = game.opponent?.name ?? '';
  return (
    <Link to={`/fixtures/${game.fixtureId}`} className={`live-chip live-chip--${game.result}` + (live ? ' is-live' : '')}
          title={`${game.home ? '홈' : '원정'} vs ${opp} · ${live ? label : '종료 (순위표 반영 전)'}`}>
      <span className="live-chip__time">{live ? `${game.elapsed ?? ''}′` : '종료'}</span>
      <span className="live-chip__score num">{game.gf}-{game.ga}</span>
      <Emblem src={game.opponent?.logoUrl} name={opp} size={16} />
    </Link>
  );
}
