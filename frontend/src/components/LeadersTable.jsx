import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';
import PlayerAvatar from './PlayerAvatar';
import StateBox from './StateBox';
import { pastLeaders } from '../utils/pastTournaments';
import { tournamentYear } from '../utils/leagues';

/* 순위 페이지의 득점 · 도움 순위 (리그별, 상위 50명) */

const META = {
  goals: { label: '득점', unit: '골', key: 'goals' },
  assists: { label: '도움', unit: '도움', key: 'assists' },
};

/** 한 해에 끝나는 국가대표 대회 (월드컵 · 유로): 시즌을 "2026 대회"로 */
const ONE_YEAR_CUPS = [2000, 2018];

/** 시즌 표시 (2026 → "2026-27 시즌", 월드컵 · 유로는 "2026 대회") */
function seasonLabel(season, externalId) {
  if (!season) return '';
  if (ONE_YEAR_CUPS.includes(externalId)) return `${tournamentYear(externalId, season)} 대회`;
  return `${season}-${String((season + 1) % 100).padStart(2, '0')} 시즌`;
}

/** 경기당 기록 (소수 둘째 자리) */
function perGame(value, played) {
  if (!played || value == null) return '-';
  return (value / played).toFixed(2);
}

/** 팀 이름 + 엠블럼 (팀 페이지가 있으면 링크) */
function TeamLink({ team, size = 20 }) {
  if (!team) return <span className="muted">-</span>;
  const inner = <><Emblem src={team.logoUrl} name={team.name} size={size} />{team.name}</>;
  return team.id
    ? <Link to={`/teams/${team.id}`} className="team-cell team-cell--link">{inner}</Link>
    : <span className="team-cell">{inner}</span>;
}

/** 한국 선수 표시 (윈도우는 국기 이모지가 글자로 보여서 글자 배지로) */
export function KorBadge() {
  return <span className="kor-badge" title="한국 선수">KOR</span>;
}

/** 선수 사진 + 이름 (한글 이름이 있으면 함께, 한국 선수면 KOR 배지) */
function PlayerName({ row }) {
  return (
    <span className="leaders-player">
      {row.role && <PlayerAvatar src={row.photoUrl} focus={row.photoFocus} name={row.name} role={row.role} size={38} />}
      <span className="leaders-player__line">
        {row.playerId ? <Link to={`/players/${row.playerId}`}>{row.name}</Link> : <span>{row.name}</span>}
        {row.korean && <KorBadge />}
      </span>
      {row.koreanName && <span className="muted small">{row.koreanName}</span>}
      {row.team && <span className="leaders-player__team muted small">{row.team.name}</span>}
    </span>
  );
}

/** 1 ~ 3위 카드 */
function Podium({ rows, meta }) {
  const top = rows.filter((r) => r.rank <= 3).slice(0, 3);
  if (top.length === 0) return null;
  return (
    <div className="leaders-podium">
      {top.map((r) => (
        <div key={r.playerId ?? r.name} className={`leaders-podium__card is-rank${r.rank}` + (r.korean ? ' is-korean' : '')}>
          <span className="leaders-podium__rank">{r.rank}위</span>
          {r.photoUrl
            ? <PlayerAvatar src={r.photoUrl} focus={r.photoFocus} name={r.name} size={52} />
            : <Emblem src={r.team?.logoUrl} name={r.team?.name ?? r.name} size={44} />}
          <div className="leaders-podium__who">
            <span className="leaders-podium__line">
              {r.playerId ? <Link to={`/players/${r.playerId}`} className="leaders-podium__name">{r.name}</Link>
                : <strong className="leaders-podium__name">{r.name}</strong>}
              {r.korean && <KorBadge />}
            </span>
            <span className="muted small">{[r.koreanName, r.team?.name].filter(Boolean).join(' · ')}</span>
          </div>
          <div className="leaders-podium__value">
            <strong className="num">{r[meta.key] ?? 0}</strong>
            <span className="muted small">{meta.unit}</span>
          </div>
        </div>
      ))}
    </div>
  );
}

/** 이 리그의 한국 선수 (표 밖 순위여도 보여 줌) */
function KoreanStrip({ koreans, meta, shown }) {
  if (!koreans?.length) return null;
  return (
    <div className="kor-strip">
      <span className="kor-strip__label"><KorBadge /> 한국 선수</span>
      <div className="kor-strip__list">
        {koreans.map((r) => {
          const body = (
            <>
              <Emblem src={r.team?.logoUrl} name={r.team?.name ?? r.name} size={22} />
              <span className="kor-strip__name">{r.koreanName || r.name}</span>
              <strong className="num">{r.rank}위</strong>
              <span className="muted small">{r[meta.key] ?? 0}{meta.unit}</span>
              {r.rank > shown && <span className="muted small">(표 밖)</span>}
            </>
          );
          // 지난 대회 기록은 선수 페이지가 없어서 링크 없이
          return r.playerId
            ? <Link key={r.playerId} to={`/players/${r.playerId}`} className="kor-strip__item">{body}</Link>
            : <span key={r.name} className="kor-strip__item">{body}</span>;
        })}
      </div>
    </div>
  );
}

/**
 * 득점 · 도움 순위표 (1~3위 카드, 표, 한국 선수 모음).
 * year 를 주면 지난 대회 기록(utils/pastTournaments.js, 월드컵 2022 · 2018, 챔스 2025-26 · 2024-25) — 이때는 골 또는 도움 한 가지 기록만 있어서 다른 열은 숨김
 */
export default function LeadersTable({ league, type, year = null }) {
  const meta = META[type] ?? META.goals;
  const past = year != null && league ? pastLeaders(league.externalId, year, type === 'assists' ? 'assists' : 'goals') : null;
  const { data, loading: fetching, error } = useAsync(
    () => (league && !past ? api.leaders(league.id, type, 50) : Promise.resolve(null)), [league?.id, type, year]);
  const loading = !past && fetching;
  // 지난 챔스 기록: 클럽 엠블럼을 영문 이름으로 서버에서 찾아 채움
  const crestNames = past?.clubs ? [...new Set(past.rows.flatMap((r) => r.team.en || []))] : [];
  const { data: logos } = useAsync(
    () => (crestNames.length ? api.teamLogos(crestNames).catch(() => ({})) : Promise.resolve(null)),
    [past ? `${past.title}-${type}` : '']);
  const withLogo = (r) => (logos && r.team?.en
    ? { ...r, team: { ...r.team, logoUrl: r.team.en.map((n) => logos[n]).find(Boolean) || null } } : r);
  const rows = past ? past.rows.map(withLogo) : data?.rows ?? [];
  const koreans = past ? past.koreans : data?.koreans;
  const goals = type !== 'assists';

  return (
    <section className="card leaders" aria-label={`${league?.name ?? ''} ${meta.label} 순위`}>
      <StateBox loading={loading} error={error} empty={!rows.length}
                emptyText={`${meta.label} 기록이 아직 없어요. 서버를 켜고 몇 분 뒤(선수 기록은 3시간마다 갱신)에 다시 확인해 주세요.`}>
        <div className="leaders__head">
          <h2 className="h3">{past ? past.title : league?.name} {meta.label} 순위</h2>
          <span className="muted small">{past ? `${past.min}${meta.unit} 이상` : seasonLabel(data?.season, league?.externalId)}</span>
        </div>
        <KoreanStrip koreans={koreans} meta={meta} shown={rows.length ? rows[rows.length - 1].rank : 0} />
        <Podium rows={rows} meta={meta} />
        <div className="table-wrap">
          <table className="table leaders-table">
            <thead>
              <tr>
                <th>#</th><th className="left">선수</th><th className="left col-team">팀</th><th>경기</th>
                {(!past || goals) && <th className={goals ? 'is-main' : ''}>골</th>}
                {(!past || !goals) && <th className={goals ? '' : 'is-main'}>도움</th>}
                {goals && !past && <th className="col-pk" title="골 중 페널티킥 골">PK</th>}
                <th className="col-pg" title={`경기당 ${meta.label}`}>경기당</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r, i) => (
                <tr key={r.playerId ?? `${r.name}-${i}`}
                    className={[i > 0 && rows[i - 1].rank === r.rank ? 'is-tie' : '', r.korean ? 'is-korean' : ''].filter(Boolean).join(' ') || undefined}>
                  <td className="rank-num">{r.rank}</td>
                  <td className="left"><PlayerName row={r} /></td>
                  <td className="left col-team"><TeamLink team={r.team} /></td>
                  <td>{r.played ?? '-'}</td>
                  {(!past || goals) && <td className={goals ? 'is-main' : ''}>{r.goals}</td>}
                  {(!past || !goals) && <td className={goals ? '' : 'is-main'}>{r.assists ?? '-'}</td>}
                  {goals && !past && <td className="muted col-pk">{r.penalties ?? 0}</td>}
                  <td className="muted col-pg">{perGame(r[meta.key], r.played)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {past ? (
          <p className="muted small leaders__note">
            {past.title}에서 {meta.label} {past.min}개 이상 기록한 선수예요. 같은 기록이면 같은 순위로 보여요. 출처: {past.source} 대회 기록
            {past.rows.some((r) => r.played == null) && ' (경기 수는 발표된 선수만)'}.
          </p>
        ) : (
        <p className="muted small leaders__note">
          같은 기록이면 {goals ? '도움' : '골'}이 많은 선수, 그다음 경기 수가 적은 선수가 위에 있어요.
          {!goals && ' 도움 순위는 데이터 제공처(football-data.org 무료 플랜)의 득점 순위 100명 안에서 매겨서, 골 없이 도움만 많은 선수는 빠질 수 있어요.'}
          {' '}기록은 3시간마다 갱신돼요.
        </p>
        )}
      </StateBox>
    </section>
  );
}

/** 홈 사이드바: 득점 순위 TOP 5 */
export function ScorersMini({ league }) {
  const { data, error, loading } = useAsync(
    () => (league ? api.leaders(league.id, 'goals', 5) : Promise.resolve(null)), [league?.id]);
  const rows = data?.rows ?? [];
  return (
    <section className="card side-card" aria-label="득점 순위">
      <div className="side-card__head">
        <h2 className="h3 titled titled--orange">{league ? `${league.name} 득점` : '득점 순위'}</h2>
        {league && <Link to={`/standings?league=${league.id}&type=goals`} className="more">전체</Link>}
      </div>
      <StateBox loading={loading} error={error} empty={!rows.length} emptyText="득점 기록이 아직 없어요.">
        <ol className="scorers-mini">
          {rows.map((r) => (
            <li key={r.playerId ?? r.name} className={r.korean ? 'is-korean' : undefined}>
              <span className="rank-num">{r.rank}</span>
              <Emblem src={r.team?.logoUrl} name={r.team?.name ?? r.name} size={22} />
              <span className="scorers-mini__name">
                <span className="scorers-mini__line">
                  {r.playerId ? <Link to={`/players/${r.playerId}`}>{r.name}</Link> : r.name}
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
