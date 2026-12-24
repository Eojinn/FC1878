import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';
import PlayerAvatar from './PlayerAvatar';
import KorBadge from './KorBadge';
import StateBox from './StateBox';
import { pastLeaders } from '../utils/pastTournaments';
import { seasonText } from '../utils/leagues';
import { POSITION_LABEL } from '../utils/countries';
import { hasPlayerPage, playerHref, rowClick } from '../utils/playerLink';

/* 순위 · 통계 페이지의 득점 · 도움 · 공격포인트 순위 (리그별, 상위 50명, 포지션별로도) */

const META = {
  goals: { label: '득점', unit: '골', key: 'goals' },
  assists: { label: '도움', unit: '도움', key: 'assists' },
  points: { label: '공격포인트', unit: 'P', key: 'points' },
};

/** 공격포인트 = 골 + 도움 */
const withPoints = (r) => ({ ...r, points: (r.goals ?? 0) + (r.assists ?? 0) });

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

/** 선수 사진 + 이름 (한글 이름이 있으면 함께, 한국 선수면 KOR 배지). 이름을 누르면 선수 정보 화면 (사이트 선수가 아니면 검색) */
function PlayerName({ row }) {
  return (
    <span className="leaders-player">
      {row.role && <PlayerAvatar src={row.photoUrl} focus={row.photoFocus} name={row.name} role={row.role} size={38} />}
      <span className="leaders-player__line">
        <Link to={playerHref(row)} title={hasPlayerPage(row) ? '선수 정보 보기' : '선수 검색으로 찾기'}>{row.name}</Link>
        {row.korean && <KorBadge />}
      </span>
      {row.koreanName && <span className="muted small">{row.koreanName}</span>}
      {row.team && <span className="leaders-player__team muted small">{row.team.name}</span>}
    </span>
  );
}

/** 1 ~ 3위 카드 */
function Podium({ rows, meta }) {
  const navigate = useNavigate();
  const top = rows.filter((r) => r.rank <= 3).slice(0, 3);
  if (top.length === 0) return null;
  return (
    <div className="leaders-podium">
      {top.map((r) => (
        // 카드 어디를 눌러도 선수 정보 화면으로
        <div key={r.playerId ?? r.name} className={`leaders-podium__card is-rank${r.rank} is-clickable` + (r.korean ? ' is-korean' : '')}
             onClick={rowClick(navigate, playerHref(r))}>
          <span className="leaders-podium__rank">{r.rank}위</span>
          {r.photoUrl
            ? <PlayerAvatar src={r.photoUrl} focus={r.photoFocus} name={r.name} size={52} />
            : <Emblem src={r.team?.logoUrl} name={r.team?.name ?? r.name} size={44} />}
          <div className="leaders-podium__who">
            <span className="leaders-podium__line">
              <Link to={playerHref(r)} className="leaders-podium__name" title={hasPlayerPage(r) ? '선수 정보 보기' : '선수 검색으로 찾기'}>{r.name}</Link>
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
 * 득점 · 도움 · 공격포인트 순위표 (1~3위 카드, 표, 한국 선수 모음).
 * role(FW · MF · DF · GK)을 주면 그 포지션 선수만 모아 순위를 다시 매김 (지난 대회 기록에는 적용 안 됨).
 * year 를 주면 지난 대회 기록(utils/pastTournaments.js, 월드컵 2022 · 2018, 챔스 2025-26 · 2024-25) — 이때는 골 또는 도움 한 가지 기록만 있어서 다른 열은 숨김
 */
export default function LeadersTable({ league, type, year = null, role = null }) {
  const navigate = useNavigate();
  const meta = META[type] ?? META.goals;
  const past = year != null && league && type !== 'points'
    ? pastLeaders(league.externalId, year, type === 'assists' ? 'assists' : 'goals') : null;
  const roleLabel = !past && POSITION_LABEL[role] ? POSITION_LABEL[role] : null;
  const { data, loading: fetching, error } = useAsync(
    () => (league && !past ? api.leaders(league.id, type, 50, roleLabel ? role : null) : Promise.resolve(null)),
    [league?.id, type, year, roleLabel]);
  const loading = !past && fetching;
  // 지난 챔스 기록: 클럽 엠블럼을 영문 이름으로 서버에서 찾아 채움
  const crestNames = past?.clubs ? [...new Set(past.rows.flatMap((r) => r.team.en || []))] : [];
  const { data: logos } = useAsync(
    () => (crestNames.length ? api.teamLogos(crestNames).catch(() => ({})) : Promise.resolve(null)),
    [past ? `${past.title}-${type}` : '']);
  const withLogo = (r) => (logos && r.team?.en
    ? { ...r, team: { ...r.team, logoUrl: r.team.en.map((n) => logos[n]).find(Boolean) || null } } : r);
  const rows = past ? past.rows.map(withLogo) : (data?.rows ?? []).map(withPoints);
  const koreans = past ? past.koreans : data?.koreans?.map(withPoints);
  const isGoals = type === 'goals';
  const isAssists = type === 'assists';
  const isPoints = type === 'points';
  const title = `${roleLabel ? `${roleLabel} ` : ''}${meta.label} 순위`;

  return (
    <section className="card leaders" aria-label={`${league?.name ?? ''} ${title}`}>
      <StateBox loading={loading} error={error} empty={!rows.length}
                emptyText={roleLabel
                  ? `${roleLabel} 중에 ${meta.label} 기록이 있는 선수가 아직 없어요.`
                  : `${meta.label} 기록이 아직 없어요. 서버를 켜고 몇 분 뒤(선수 기록은 3시간마다 갱신)에 다시 확인해 주세요.`}>
        <div className="leaders__head">
          <h2 className="h3">{past ? past.title : league?.name} {title}</h2>
          <span className="muted small">{past ? `${past.min}${meta.unit} 이상` : seasonText(data?.season, league?.externalId)}</span>
        </div>
        <KoreanStrip koreans={koreans} meta={meta} shown={rows.length ? rows[rows.length - 1].rank : 0} />
        <Podium rows={rows} meta={meta} />
        <div className="table-wrap">
          <table className="table leaders-table">
            <thead>
              <tr>
                <th>#</th><th className="left">선수</th><th className="left col-team">팀</th><th>경기</th>
                {(!past || !isAssists) && <th className={isGoals ? 'is-main' : ''}>골</th>}
                {(!past || isAssists) && <th className={isAssists ? 'is-main' : ''}>도움</th>}
                {isPoints && <th className="is-main" title="공격포인트 (골 + 도움)">포인트</th>}
                {isGoals && !past && <th className="col-pk" title="골 중 페널티킥 골">PK</th>}
                <th className="col-pg" title={`경기당 ${meta.label}`}>경기당</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r, i) => (
                <tr key={r.playerId ?? `${r.name}-${i}`} onClick={rowClick(navigate, playerHref(r))}
                    className={['is-clickable', i > 0 && rows[i - 1].rank === r.rank ? 'is-tie' : '', r.korean ? 'is-korean' : ''].filter(Boolean).join(' ')}>
                  <td className="rank-num">{r.rank}</td>
                  <td className="left"><PlayerName row={r} /></td>
                  <td className="left col-team"><TeamLink team={r.team} /></td>
                  <td>{r.played ?? '-'}</td>
                  {(!past || !isAssists) && <td className={isGoals ? 'is-main' : ''}>{r.goals}</td>}
                  {(!past || isAssists) && <td className={isAssists ? 'is-main' : ''}>{r.assists ?? '-'}</td>}
                  {isPoints && <td className="is-main">{r.points}</td>}
                  {isGoals && !past && <td className="muted col-pk">{r.penalties ?? 0}</td>}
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
          같은 기록이면 {isGoals ? '도움' : '골'}이 많은 선수, 그다음 경기 수가 적은 선수가 위에 있어요.
          {!isGoals && ` ${meta.label} 순위는 데이터 제공처(football-data.org 무료 플랜)의 득점 순위 100명 안에서 매겨서, 골 없이 도움만 많은 선수는 빠질 수 있어요.`}
          {roleLabel && ' 포지션은 데이터 제공처의 선수 포지션 기준이에요.'}
          {' '}기록은 3시간마다 갱신돼요.
        </p>
        )}
      </StateBox>
    </section>
  );
}
