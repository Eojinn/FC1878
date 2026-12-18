import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import Emblem from './Emblem';
import DetailLeadersTable from './DetailLeadersTable';
import LeadersTable from './LeadersTable';
import StateBox from './StateBox';
import { TOURNAMENT_LEAGUES, YearPicker } from './TournamentView';
import { useAsync } from '../hooks/useAsync';
import { POSITION_LABEL } from '../utils/countries';
import { seasonText } from '../utils/leagues';
import { BASIC_RECORDS, DETAIL_RECORDS, isDetailRecord } from '../utils/playerRecords';

/*
 * 순위 화면의 "통계" 탭: 팀 기록(득점 · 실점 · 무실점 · 홈/원정 · 연승)과 선수 기록(득점 · 도움 · 공격포인트, 포지션별).
 * 데이터 제공처(football-data.org 무료 플랜)에 있는 기록만 다룸 — 태클 · 선방 같은 세부 기록은 아직 없음
 */

/** 통계 안의 두 갈래 */
const VIEWS_MAIN = [
  { key: 'teams', label: '팀 기록' },
  { key: 'players', label: '선수 기록' },
];

const ROLES = ['FW', 'MF', 'DF', 'GK'];

const VIEWS = [
  { key: 'total', label: '전체' },
  { key: 'home', label: '홈' },
  { key: 'away', label: '원정' },
];

/** 경기당 기록 (소수 둘째 자리) */
const perGame = (value, played) => (played ? value / played : 0);

/*
 * 팀 표의 열. get(row, rec): rec 은 전체 · 홈 · 원정 중 고른 기록.
 * low: 적을수록 좋은 기록 (처음 누르면 적은 순). totalOnly: 홈/원정으로 나눈 값이 없는 기록 (전체에서만 보임)
 */
const COLUMNS = [
  { key: 'played', label: '경기', get: (r, x) => x.played },
  { key: 'win', label: '승', get: (r, x) => x.win, className: 'col-wdl' },
  { key: 'draw', label: '무', get: (r, x) => x.draw, className: 'col-wdl' },
  { key: 'lose', label: '패', get: (r, x) => x.lose, low: true, className: 'col-wdl' },
  { key: 'gf', label: '득점', get: (r, x) => x.goalsFor },
  { key: 'ga', label: '실점', get: (r, x) => x.goalsAgainst, low: true },
  { key: 'gd', label: '득실', get: (r, x) => x.goalsFor - x.goalsAgainst, sign: true },
  { key: 'gfpg', label: '경기당 득점', short: '경기당\n득점', get: (r, x) => perGame(x.goalsFor, x.played), fixed: 2, className: 'col-pg' },
  { key: 'gapg', label: '경기당 실점', short: '경기당\n실점', get: (r, x) => perGame(x.goalsAgainst, x.played), fixed: 2, low: true, className: 'col-pg' },
  { key: 'cs', label: '무실점', get: (r) => r.cleanSheets, totalOnly: true, title: '실점 없이 끝난 경기' },
  { key: 'fts', label: '무득점', get: (r) => r.failedToScore, totalOnly: true, low: true, title: '골을 못 넣은 경기', className: 'col-extra' },
  { key: 'ws', label: '최다 연승', short: '최다\n연승', get: (r) => r.winStreak, totalOnly: true, title: '이번 시즌 가장 길게 이어진 연승', className: 'col-extra' },
];

/** 표에 보이는 값 */
function show(col, v) {
  if (col.fixed) return v.toFixed(col.fixed);
  if (col.sign && v > 0) return `+${v}`;
  return v;
}

/** 팀 이름 + 엠블럼 (팀 페이지 링크) */
function TeamCell({ team }) {
  const inner = <><Emblem src={team.logoUrl} name={team.name} size={22} /><span className="ellipsis">{team.name}</span></>;
  return team.id ? <Link to={`/teams/${team.id}`} className="team-cell team-cell--link">{inner}</Link>
    : <span className="team-cell">{inner}</span>;
}

/** 한 기록에서 가장 좋은 팀들 (같은 기록이 여럿이면 모두) */
function best(rows, get, low = false) {
  if (!rows.length) return null;
  const values = rows.map(get);
  const top = low ? Math.min(...values) : Math.max(...values);
  return { value: top, teams: rows.filter((r) => get(r) === top).map((r) => r.team) };
}

/** 리그 전체 요약: 경기 수 · 총 골 · 경기당 골 · 홈 승 / 무 / 원정 승 비율 */
function Summary({ summary }) {
  const { matches, goals, homeWins, draws, awayWins } = summary;
  const pct = (n) => Math.round((n / matches) * 100);
  return (
    <div className="stats-summary">
      <div className="stats-summary__item"><span className="muted small">끝난 경기</span><strong className="num">{matches}</strong></div>
      <div className="stats-summary__item"><span className="muted small">총 골</span><strong className="num">{goals}</strong></div>
      <div className="stats-summary__item">
        <span className="muted small">경기당 골</span><strong className="num">{(goals / matches).toFixed(2)}</strong>
      </div>
      <div className="stats-summary__item stats-summary__result">
        <span className="muted small">결과 비율</span>
        <div className="stats-result-bar" role="img"
             aria-label={`홈 승 ${pct(homeWins)}%, 무승부 ${pct(draws)}%, 원정 승 ${pct(awayWins)}%`}>
          <span className="is-home" style={{ flexGrow: homeWins }} />
          <span className="is-draw" style={{ flexGrow: draws }} />
          <span className="is-away" style={{ flexGrow: awayWins }} />
        </div>
        <span className="stats-result-legend small">
          <span><i className="is-home" />홈 승 {pct(homeWins)}%</span>
          <span><i className="is-draw" />무 {pct(draws)}%</span>
          <span><i className="is-away" />원정 승 {pct(awayWins)}%</span>
        </span>
      </div>
    </div>
  );
}

/** 부문별 1위 카드 (최다 득점 · 최소 실점 · 최다 무실점 · 최다 연승) */
function Highlights({ rows }) {
  const cards = [
    { label: '최다 득점', unit: '골', top: best(rows, (r) => r.total.goalsFor) },
    { label: '최소 실점', unit: '실점', top: best(rows, (r) => r.total.goalsAgainst, true) },
    { label: '최다 무실점', unit: '경기', top: best(rows, (r) => r.cleanSheets) },
    { label: '최다 연승', unit: '연승', top: best(rows, (r) => r.winStreak) },
  ].filter((c) => c.top);
  return (
    <div className="stats-highlights">
      {cards.map(({ label, unit, top }) => {
        const [first, ...others] = top.teams;
        return (
          <div key={label} className="stats-highlight">
            <span className="stats-highlight__label">{label}</span>
            <div className="stats-highlight__team">
              <Emblem src={first.logoUrl} name={first.name} size={32} />
              <span className="ellipsis">{first.name}{others.length > 0 && <span className="muted small"> 외 {others.length}팀</span>}</span>
            </div>
            <strong className="stats-highlight__value num">{top.value}<span className="muted small">{unit}</span></strong>
          </div>
        );
      })}
    </div>
  );
}

/** 팀 기록: 요약 · 부문별 1위 · 정렬되는 표 (전체 / 홈 / 원정) */
function TeamStats({ league }) {
  const { data, loading, error } = useAsync(
    () => (league ? api.teamStats(league.id) : Promise.resolve(null)), [league?.id]);
  const [view, setView] = useState('total');
  const [sort, setSort] = useState({ key: 'gf', low: false });
  const columns = COLUMNS.filter((c) => view === 'total' || !c.totalOnly);
  const sortCol = columns.find((c) => c.key === sort.key) ?? columns.find((c) => c.key === 'gf');
  const rows = useMemo(() => {
    const list = (data?.rows ?? []).map((r) => ({ row: r, value: sortCol.get(r, r[view]) }));
    // 같은 값이면 득실 → 득점 → 이름
    list.sort((a, b) => (sort.low ? a.value - b.value : b.value - a.value)
      || (b.row[view].goalsFor - b.row[view].goalsAgainst) - (a.row[view].goalsFor - a.row[view].goalsAgainst)
      || b.row[view].goalsFor - a.row[view].goalsFor
      || a.row.team.name.localeCompare(b.row.team.name));
    // 같은 값이면 같은 순위 (1, 2, 2, 4 …)
    return list.map((x) => ({ ...x, rank: 1 + list.findIndex((y) => y.value === x.value) }));
  }, [data, view, sortCol, sort.low]);

  /** 홈 · 원정으로 바꿀 때 전체에만 있는 기록으로 정렬 중이었으면 득점 순으로 */
  const changeView = (v) => {
    setView(v);
    if (v !== 'total' && COLUMNS.find((c) => c.key === sort.key)?.totalOnly) setSort({ key: 'gf', low: false });
  };
  const pick = (col) => setSort((s) => (s.key === col.key ? { key: col.key, low: !s.low } : { key: col.key, low: !!col.low }));

  return (
    <StateBox loading={loading} error={error} empty={!data?.rows?.length}
              emptyText="아직 끝난 경기가 없어서 팀 기록이 없어요. 경기가 끝나면 자동으로 채워져요.">
      {data && (
        <>
          <div className="stats-head">
            <h2 className="h3">{league.name} 팀 기록</h2>
            <span className="muted small">{seasonText(data.season, league.externalId)}</span>
          </div>
          <Summary summary={data.summary} />
          <Highlights rows={data.rows} />
          <section className="card stats-table" aria-label={`${league.name} 팀 기록 표`}>
            <div className="stats-table__bar">
              <div className="chips" role="group" aria-label="경기 장소">
                {VIEWS.map((v) => (
                  <button key={v.key} type="button" className={'chip chip--sm' + (view === v.key ? ' is-active' : '')}
                          aria-pressed={view === v.key} onClick={() => changeView(v.key)}>{v.label}</button>
                ))}
              </div>
              <span className="muted small">열 이름을 누르면 그 기록 순으로 정렬돼요</span>
            </div>
            <div className="table-wrap">
              <table className="table stats-team-table">
                <thead>
                  <tr>
                    <th>#</th>
                    <th className="left">팀</th>
                    {columns.map((c) => {
                      const active = c.key === sortCol.key;
                      return (
                        <th key={c.key} className={[c.className, active ? 'is-main' : ''].filter(Boolean).join(' ') || undefined}
                            aria-sort={active ? (sort.low ? 'ascending' : 'descending') : 'none'} title={c.title}>
                          <button type="button" className="sort-btn" onClick={() => pick(c)}>
                            <span className="sort-btn__label">{c.short ?? c.label}</span>
                            <span className="sort-btn__arrow" aria-hidden="true">{active ? (sort.low ? '▲' : '▼') : ''}</span>
                          </button>
                        </th>
                      );
                    })}
                  </tr>
                </thead>
                <tbody>
                  {rows.map(({ row, rank }, i) => (
                    <tr key={row.team.id ?? row.team.name} className={i > 0 && rows[i - 1].rank === rank ? 'is-tie' : undefined}>
                      <td className="rank-num">{rank}</td>
                      <td className="left"><TeamCell team={row.team} /></td>
                      {columns.map((c) => (
                        <td key={c.key} className={[c.className, c.key === sortCol.key ? 'is-main' : ''].filter(Boolean).join(' ') || undefined}>
                          {show(c, c.get(row, row[view]))}
                        </td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="muted small leaders__note">
              끝난 경기 스코어로 계산해요 (승부차기로 끝난 경기는 무승부로 봐요). 무실점 · 무득점 · 최다 연승은 전체에서만 보여요.
            </p>
          </section>
        </>
      )}
    </StateBox>
  );
}

/**
 * 통계 탭 본문. view: teams(팀 기록) · players(선수 기록), record: goals · assists · points 또는 세부 기록(rating · tackles …), role: FW · MF · DF · GK,
 * year: 지난 대회 (선수 기록의 득점 · 도움만). 값은 주소(StandingsPage)가 들고 있고 바꿀 때는 go({ … })
 */
export default function StatsView({ league, view, record, role, year, go }) {
  const isTournament = TOURNAMENT_LEAGUES.includes(league?.externalId);
  if (!league) return null;
  return (
    <>
      <div className="tb-tabs stage-tabs" role="tablist" aria-label="통계 종류">
        {VIEWS_MAIN.map((v) => (
          <button key={v.key} type="button" role="tab" aria-selected={view === v.key}
                  className={'tb-tab' + (view === v.key ? ' is-active' : '')} onClick={() => go({ view: v.key })}>
            {v.label}
          </button>
        ))}
      </div>

      {view === 'teams' && <TeamStats league={league} />}

      {view === 'players' && (
        <>
          <div className="stats-filters">
            <div className="stats-filters__row" role="group" aria-label="기록 종류">
              <span className="stats-filters__label">기록</span>
              <div className="chips">
                {BASIC_RECORDS.map((t) => (
                  <button key={t.key} type="button" className={'chip chip--sm' + (record === t.key ? ' is-active' : '')}
                          aria-pressed={record === t.key} onClick={() => go({ record: t.key, year: t.key === 'points' ? null : year })}>
                    {t.label}
                  </button>
                ))}
              </div>
            </div>
            {/* 세부 기록 (API-Football): 수비 · 골키퍼 · 평점. 이번 시즌만이라 지난 대회 연도는 지움 */}
            <div className="stats-filters__row" role="group" aria-label="세부 기록">
              <span className="stats-filters__label">세부</span>
              <div className="chips">
                {DETAIL_RECORDS.map((t) => (
                  <button key={t.key} type="button" className={'chip chip--sm' + (record === t.key ? ' is-active' : '')}
                          aria-pressed={record === t.key} onClick={() => go({ record: t.key, year: null })}>
                    {t.label}
                  </button>
                ))}
              </div>
            </div>
            {year == null && (
              <div className="stats-filters__row" role="group" aria-label="포지션">
                <span className="stats-filters__label">포지션</span>
                <div className="chips">
                  {[null, ...ROLES].map((r) => (
                    <button key={r ?? 'all'} type="button" className={'chip chip--sm' + (role === r ? ' is-active' : '')}
                            aria-pressed={role === r} onClick={() => go({ role: r })}>
                      {r ? POSITION_LABEL[r] : '전체'}
                    </button>
                  ))}
                </div>
              </div>
            )}
          </div>
          {isTournament && (record === 'goals' || record === 'assists') && (
            <YearPicker leagueId={league.id} externalId={league.externalId} year={year} leaders onChange={(y) => go({ year: y })} />
          )}
          {isDetailRecord(record)
            ? <DetailLeadersTable league={league} record={record} role={role} />
            : <LeadersTable league={league} type={record} year={year} role={year == null ? role : null} />}
        </>
      )}

      <p className="muted small stats-foot">
        팀 기록 · 득점 · 도움은 football-data.org, 평점 · 태클 · 선방 같은 세부 기록은 API-Football 무료 플랜 기록이에요.
      </p>
    </>
  );
}
