import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import { useAsync } from '../hooks/useAsync';
import { kickoffLabel, kstToday, relativeTime, roundLabel } from '../utils/format';
import { zoneOf } from '../utils/zones';
import Emblem from './Emblem';
import FormDots from './FormDots';
import StateBox from './StateBox';
import TeamPicker from './TeamPicker';

const CL_ID = 2001; // 챔피언스리그 (리그 순위보다 뒤에 보여줌)

/** 이 경기를 내 팀 입장에서: 상대, 홈/원정, 내 점수·상대 점수, 결과(W/D/L) */
function view(f, teamId) {
  const home = f.home.id === teamId;
  const me = home ? f.homeScore : f.awayScore;
  const op = home ? f.awayScore : f.homeScore;
  let result = null;
  if (me != null && op != null) {
    if (me !== op) result = me > op ? 'W' : 'L';
    else {
      const mp = home ? f.homePenalty : f.awayPenalty;
      const opP = home ? f.awayPenalty : f.homePenalty;
      result = mp != null && opP != null && mp !== opP ? (mp > opP ? 'W' : 'L') : 'D';
    }
  }
  return { home, opponent: home ? f.away : f.home, me, op, result };
}

/** 킥오프까지 남은 날 (한국 날짜 기준): "오늘", "내일", "D-3" */
function dDay(kickoffAt) {
  if (!kickoffAt) return '';
  const days = Math.round((Date.parse(kickoffAt.slice(0, 10)) - Date.parse(kstToday())) / 86400000);
  if (days <= 0) return '오늘';
  if (days === 1) return '내일';
  return `D-${days}`;
}

const RESULT_LABEL = { W: '승', D: '무', L: '패' };

/** 내 팀 다음 경기 (D-day, 홈 / 원정, 진행 중이면 LIVE 스코어) */
function NextMatch({ fixture, teamId }) {
  if (!fixture) {
    return (
      <div className="myteam__box">
        <h3 className="myteam__label">다음 경기</h3>
        <p className="muted">예정된 경기가 아직 없어요.</p>
      </div>
    );
  }
  const v = view(fixture, teamId);
  const live = fixture.status === 'LIVE';
  return (
    <div className="myteam__box myteam__next">
      <div className="myteam__box-head">
        <h3 className="myteam__label">{live ? '지금 경기 중' : '다음 경기'}</h3>
        <span className={'myteam__dday' + (live ? ' is-live' : '')}>{live ? `LIVE ${fixture.elapsed ?? ''}′` : dDay(fixture.kickoffAt)}</span>
      </div>
      <p className="myteam__meta">
        <Emblem src={fixture.league.logoUrl} name={fixture.league.name} size={18} light />
        {fixture.league.name}{fixture.round ? ` · ${roundLabel(fixture.round)}` : ''}
      </p>
      <div className="myteam__vs">
        <Emblem src={v.opponent.logoUrl} name={v.opponent.name} size={44} />
        <div>
          <span className={'myteam__ha myteam__ha--' + (v.home ? 'home' : 'away')}>{v.home ? '홈' : '원정'}</span>
          <strong className="myteam__opp">vs {v.opponent.name}</strong>
          <span className="muted small">{live ? `${v.me ?? 0} : ${v.op ?? 0}` : kickoffLabel(fixture.kickoffAt)}</span>
        </div>
      </div>
      <Link to={`/fixtures/${fixture.id}`} className="btn btn--primary btn--sm">{live ? '경기 보기' : '승부예측 하러 가기'}</Link>
    </div>
  );
}

/** 내 팀 최근 결과 (승무패, 스코어) */
function RecentResults({ fixtures, teamId }) {
  return (
    <div className="myteam__box">
      <h3 className="myteam__label">최근 결과</h3>
      {fixtures.length === 0 ? <p className="muted">아직 끝난 경기가 없어요.</p> : (
        <ul className="myteam__results">
          {fixtures.map((f) => {
            const v = view(f, teamId);
            return (
              <li key={f.id}>
                <Link to={`/fixtures/${f.id}`} className="myteam__result">
                  <span className={'myteam__badge form__dot form__dot--' + v.result}>{RESULT_LABEL[v.result] ?? '-'}</span>
                  <span className="muted small myteam__date">{f.kickoffAt?.slice(5, 10).replace('-', '.')}</span>
                  <span className="muted small">{v.home ? '홈' : '원정'}</span>
                  <Emblem src={v.opponent.logoUrl} name={v.opponent.name} size={20} />
                  <span className="myteam__result-name">{v.opponent.name}</span>
                  <strong className="num">{v.me} : {v.op}</strong>
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

/** 리그 순위: 내 팀 위아래 두 팀씩 (총 5줄) */
function TableSlice({ standing, teamId }) {
  const leagueId = standing?.league.id;
  const { data, loading, error } = useAsync(
    () => (leagueId ? api.standings(leagueId) : Promise.resolve([])), [leagueId]);

  const rows = useMemo(() => {
    if (!data?.length) return [];
    const i = Math.max(0, data.findIndex((s) => s.team.id === teamId));
    const start = Math.max(0, Math.min(i - 2, data.length - 5));
    return data.slice(start, start + 5);
  }, [data, teamId]);

  if (!standing) {
    return (
      <div className="myteam__box">
        <h3 className="myteam__label">리그 순위</h3>
        <p className="muted">순위 정보가 아직 없어요.</p>
      </div>
    );
  }
  const zone = zoneOf(standing.league.externalId, standing.rank);
  return (
    <div className="myteam__box">
      <div className="myteam__box-head">
        <h3 className="myteam__label">{standing.league.name} 순위</h3>
        <Link to={`/standings?league=${standing.league.id}`} className="more">전체</Link>
      </div>
      <p className="myteam__rank">
        <strong className="num">{standing.rank}위</strong>
        <span className="muted small">{standing.points}점 · {standing.win}승 {standing.draw}무 {standing.lose}패</span>
        {zone && <span className="myteam__zone" style={{ '--zone': zone.color }}>{zone.label}권</span>}
      </p>
      <StateBox loading={loading} error={error} empty={!rows.length} emptyText="">
        <div className="mini-table">
          {rows.map((s) => {
            const z = zoneOf(standing.league.externalId, s.rank);
            return (
              <div key={s.team.id} className={'mini-table__row zone-cell' + (s.team.id === teamId ? ' is-me' : '')}>
                {z && <span className="zone-bar" style={{ background: z.color }} aria-hidden="true" />}
                <span className="rank-num">{s.rank}</span>
                <Link to={`/teams/${s.team.id}`} className="team-cell team-cell--link">
                  <Emblem src={s.team.logoUrl} name={s.team.name} size={20} />{s.team.name}
                </Link>
                <span className="muted">{s.played}</span>
                <strong className="num">{s.points}</strong>
              </div>
            );
          })}
        </div>
      </StateBox>
    </div>
  );
}

/** 내 팀 뉴스 3개 (뉴스 키가 없어 샘플 기사만 있으면 숨김) */
function TeamNews({ query }) {
  const { data } = useAsync(() => (query ? api.news({ q: query }) : Promise.resolve(null)), [query]);
  const items = data && !data.sample ? data.items.slice(0, 3) : [];
  if (!items.length) return null;
  return (
    <div className="myteam__news">
      <h3 className="myteam__label">내 팀 소식</h3>
      <ul>
        {items.map((n) => (
          <li key={n.link}>
            <a href={n.originalLink || n.link} target="_blank" rel="noreferrer">{n.title}</a>
            <span className="muted small">{n.source ? `${n.source} · ` : ''}{relativeTime(n.publishedAt)}</span>
          </li>
        ))}
      </ul>
      <Link to={`/news?q=${encodeURIComponent(query)}`} className="more">뉴스 더 보기</Link>
    </div>
  );
}

/** 팀 바꾸기 (검색되는 팀 고르기). "팀 선택 안 함"을 고르면 팔로우 해제 */
export function FavoriteTeamPicker({ label = '팀 선택 안 함', onDone }) {
  const { user, setUser } = useAuth();
  const { data: teams } = useAsync(() => api.teams(), []);
  const [error, setError] = useState(null);
  /** 좋아하는 팀 바꾸기 / 해제 */
  const change = async (id) => {
    setError(null);
    try {
      setUser(await (id == null ? api.clearFavoriteTeam() : api.setFavoriteTeam(id)));
      onDone?.();
    } catch (e) {
      setError(e.message || '팀을 바꾸지 못했어요.');
    }
  };
  return (
    <div className="myteam__picker">
      <TeamPicker teams={teams || []} value={user?.favoriteTeamId ?? null} onChange={change} emptyLabel={label} />
      {error && <p className="small error-text" role="alert">{error}</p>}
    </div>
  );
}

/** 홈 맨 위 "내 팀" 영역: 다음 경기 · 최근 결과 · 순위 · 소식 */
export default function MyTeamHome({ teamId }) {
  const { data, loading, error } = useAsync(() => api.teamProfile(teamId), [teamId]);
  const [changing, setChanging] = useState(false);

  const standing = useMemo(() => {
    const list = data?.standings ?? [];
    return list.find((s) => s.league.externalId !== CL_ID) ?? list[0] ?? null;
  }, [data]);
  const extra = (data?.standings ?? []).filter((s) => s !== standing);

  return (
    <section className="card myteam" aria-labelledby="myteam-title">
      <div className="myteam__head">
        <div className="myteam__team">
          {data && <Emblem src={data.team.logoUrl} name={data.team.name} size={56} />}
          <div>
            <p className="myteam__eyebrow">내 팀</p>
            <h2 id="myteam-title" className="h2">{data?.team.name ?? '불러오는 중…'}</h2>
            {data && (
              <p className="myteam__sub">
                {data.koreanName && <span>{data.koreanName}</span>}
                {data.team.form && <FormDots form={data.team.form} />}
              </p>
            )}
          </div>
        </div>
        <div className="myteam__actions">
          {changing ? <FavoriteTeamPicker label="팔로우 해제" onDone={() => setChanging(false)} /> : (
            <button type="button" className="btn btn--ghost btn--sm" onClick={() => setChanging(true)}>팀 바꾸기</button>
          )}
          <Link to={`/teams/${teamId}`} className="btn btn--ghost btn--sm">팀 정보</Link>
          <Link to={`/fixtures?team=${teamId}`} className="btn btn--ghost btn--sm">전체 일정</Link>
          <Link to={`/tacticboard?team=${teamId}`} className="btn btn--ghost btn--sm">전술판</Link>
        </div>
      </div>

      <StateBox loading={loading} error={error} empty={false}>
        {data && (
          <>
            <div className="myteam__grid">
              <NextMatch fixture={data.upcoming?.[0]} teamId={data.team.id} />
              <RecentResults fixtures={data.recent ?? []} teamId={data.team.id} />
              <TableSlice standing={standing} teamId={data.team.id} />
            </div>
            {extra.length > 0 && (
              <p className="myteam__extra muted small">
                {extra.map((s) => (
                  <Link key={s.league.id} to={`/standings?league=${s.league.id}`} className="myteam__extra-item">
                    <Emblem src={s.league.logoUrl} name={s.league.name} size={16} light />
                    {s.league.name} {s.rank}위 · {s.points}점
                  </Link>
                ))}
              </p>
            )}
            <TeamNews query={data.koreanName || data.team.name} />
          </>
        )}
      </StateBox>
    </section>
  );
}
