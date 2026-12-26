import { Fragment, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import Emblem from '../components/Emblem';
import FormDots from '../components/FormDots';
import StatsView from '../components/StatsView';
import LeaguePicker from '../components/LeaguePicker';
import StateBox from '../components/StateBox';
import ChampionsHistory from '../components/ChampionsHistory';
import { GroupMatches, HISTORY_LEAGUES, KnockoutBracket, PastGroupGate, StageTabs, TOURNAMENT_LEAGUES, YearPicker } from '../components/TournamentView';
import { pastYears } from '../utils/pastTournaments';
import { ALL_RECORDS } from '../utils/playerRecords';
import { useAsync } from '../hooks/useAsync';
import { useLiveScores } from '../hooks/useLiveScores';
import { useLeagues } from '../hooks/useLeagues';
import { applyLive, countLive, mergeLiveFixture } from '../utils/liveTable';
import { GROUP_TOURNAMENTS, zoneNote, zoneOf, zonesOf } from '../utils/zones';
import { usePageTitle } from '../hooks/usePageTitle';

/* 탭 아이콘 (선 아이콘, 글자색을 따라감) */
const svg = (children) => (
  <svg className="standings-tab__icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
       strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{children}</svg>
);
const TABS = [
  // 순위표: 줄 세 개 + 점
  { key: 'teams', label: '팀 순위', icon: svg(<><path d="M8 6h12M8 12h12M8 18h12" /><path d="M4 6h.01M4 12h.01M4 18h.01" /></>) },
  // 막대그래프
  { key: 'stats', label: '통계', icon: svg(<><path d="M4 20h16" /><path d="M7 16v-5M12 16V6M17 16v-8" /></>) },
  // 트로피 (월드컵 · 유로 · 챔스만)
  { key: 'history', label: '역대 우승', icon: svg(<><path d="M8 4h8v5a4 4 0 0 1-8 0z" /><path d="M8 6H5a3 3 0 0 0 3 4M16 6h3a3 3 0 0 1-3 4" /><path d="M12 13v4M9 20h6" /></>) },
];
const STATS_VIEWS = ['teams', 'players'];
const ROLES = ['FW', 'MF', 'DF', 'GK'];

/**
 * 순위 화면: 위쪽 큰 탭 팀 순위 · 통계(팀 기록 / 선수 기록) · 역대 우승(월드컵 · 유로 · 챔스).
 * 주소: type=teams|stats|history, stage=group|knockout, view=teams|players, record=goals|assists|points|세부 기록(rating · tackles …), role, year.
 * 예전 주소도 받음: type=goals · assists(득점 · 도움 순위 탭) → 통계 선수 기록, stage=history → 역대 우승
 */
export default function StandingsPage() {
  const { leagues } = useLeagues();
  const [params, setParams] = useSearchParams();
  const leagueId = Number(params.get('league')) || leagues[0]?.id;
  const league = leagues.find((l) => l.id === leagueId);
  const isTournament = TOURNAMENT_LEAGUES.includes(league?.externalId);
  const hasHistory = HISTORY_LEAGUES.includes(league?.externalId);
  const tabs = TABS.filter((t) => t.key !== 'history' || hasHistory);

  const rawType = params.get('type');
  const oldLeaders = rawType === 'goals' || rawType === 'assists';
  let type = tabs.some((t) => t.key === rawType) ? rawType : 'teams';
  if (oldLeaders) type = 'stats';
  if (params.get('stage') === 'history' && hasHistory) type = 'history';
  const stage = isTournament && params.get('stage') === 'knockout' ? 'knockout' : 'group';
  const view = oldLeaders ? 'players' : STATS_VIEWS.includes(params.get('view')) ? params.get('view') : 'teams';
  const record = oldLeaders ? rawType : ALL_RECORDS.includes(params.get('record')) ? params.get('record') : 'goals';
  const role = ROLES.includes(params.get('role')) ? params.get('role') : null;
  // 지난 대회 연도: 팀 순위는 경기 기록을 넣어 둔 대회, 선수 기록은 득점 · 도움 기록을 넣어 둔 대회
  // (팀 기록 · 공격포인트 · 세부 기록 · 역대 우승은 연도 없음)
  const yearParam = Number(params.get('year'));
  const players = type === 'stats' && view === 'players';
  const yearOk = isTournament && (type === 'teams' || (players && (record === 'goals' || record === 'assists')))
    && pastYears(league?.externalId, { leaders: players }).some((y) => y.year === yearParam);
  const year = yearOk ? yearParam : null;
  usePageTitle(league ? `${league.name} ${type === 'teams' ? '순위' : type === 'stats' ? '통계' : '역대 우승'}` : '순위');

  /** 탭 · 리그 · 필터를 주소에 반영 (기본값은 주소에서 빼고, 리그를 바꾸면 단계 · 연도는 처음으로) */
  const go = (next) => {
    const fresh = 'league' in next;
    const merged = { league: leagueId, type, stage: fresh ? null : stage, view, record, role, year: fresh ? null : year, ...next };
    const keep = { type: 'teams', stage: 'group', view: 'teams', record: 'goals' };
    setParams(Object.fromEntries(Object.entries(merged).filter(([k, v]) => v != null && keep[k] !== v)));
  };

  return (
    // 대진표는 열이 많아서 넓게
    <div className={'stack page-narrow' + (type === 'teams' && isTournament && stage === 'knockout' ? ' is-wide' : '')}>
      <h1 className="h1">순위</h1>
      {/* 리그(정규 시즌)와 대회(챔스 · 월드컵 · 유로)를 줄로 나눠 고르기 */}
      <LeaguePicker leagues={leagues} leagueId={leagueId} onPick={(id) => go({ league: id })} />
      {/* 위쪽 큰 탭: 팀 순위 · 통계 · 역대 우승 (일반 리그는 두 개) */}
      <div className="standings-tabs" role="tablist" aria-label="순위 화면 메뉴">
        {tabs.map((t) => (
          <button key={t.key} type="button" role="tab" aria-selected={type === t.key}
                  className={'standings-tab' + (type === t.key ? ' is-active' : '')} onClick={() => go({ type: t.key })}>
            {t.icon}<span>{t.label}</span>
          </button>
        ))}
      </div>

      {type === 'teams' && isTournament && (
        <StageTabs externalId={league.externalId} stage={stage} onChange={(s) => go({ stage: s })} />
      )}
      {type === 'teams' && isTournament && (
        <YearPicker leagueId={leagueId} externalId={league.externalId} year={year} leaders={false}
                    onChange={(y) => go({ year: y })} />
      )}
      {type === 'teams' && !isTournament && <TeamTable league={league} leagueId={leagueId} />}
      {type === 'teams' && isTournament && stage === 'group' && (
        // 이번 대회 조별리그가 아직 없으면 "아직 진행되기 전" 안내, 지난 대회를 고르면 그 대회 조별리그
        <PastGroupGate leagueId={leagueId} externalId={league.externalId} year={year}>
          <TeamTable league={league} leagueId={leagueId} />
          {GROUP_TOURNAMENTS.includes(league.externalId) && <GroupMatches leagueId={leagueId} />}
        </PastGroupGate>
      )}
      {type === 'teams' && isTournament && stage === 'knockout' && <KnockoutBracket leagueId={leagueId} externalId={league.externalId} year={year} />}

      {type === 'stats' && <StatsView league={league} view={view} record={record} role={role} year={year} go={go} />}

      {type === 'history' && <ChampionsHistory leagueId={leagueId} externalId={league.externalId} />}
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
