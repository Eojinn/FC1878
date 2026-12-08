import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { zoneOf } from '../utils/zones';
import Emblem from './Emblem';
import FormDots from './FormDots';

/*
 * 경기 상세의 두 팀 순위 비교 (이 경기 대회의 순위표에서 두 팀 줄을 꺼내 나란히).
 * 순위표가 없는 대회이거나 한 팀이라도 순위표에 없으면 보이지 않음.
 */

/** 경기당 평균 (경기가 없으면 "-") */
const pg = (n, played) => (played ? (n / played).toFixed(2) : '-');
/** 양수에 + 붙이기 */
const signed = (n) => (n > 0 ? `+${n}` : `${n}`);

/** 비교 줄: better 는 'home' · 'away' · null(같음 / 비교 안 함) */
function Row({ label, home, away, better, sub }) {
  return (
    <div className="tc-row">
      <span className={'tc-val tc-val--home' + (better === 'home' ? ' is-better' : '')}>{home}</span>
      <span className="tc-label">{label}{sub && <small className="muted">{sub}</small>}</span>
      <span className={'tc-val tc-val--away' + (better === 'away' ? ' is-better' : '')}>{away}</span>
    </div>
  );
}

/** 큰 값이 좋은지(higher=true) 작은 값이 좋은지 */
function better(h, a, higher = true) {
  if (h == null || a == null || h === a) return null;
  return (h > a) === higher ? 'home' : 'away';
}

/** 승점 비율 막대 */
function PointsBar({ home, away }) {
  const total = home + away;
  const hp = total ? Math.round((home / total) * 100) : 50;
  return (
    <div className="tc-bar" aria-hidden="true">
      <span className="tc-bar__home" style={{ width: `${hp}%` }} />
      <span className="tc-bar__away" style={{ width: `${100 - hp}%` }} />
    </div>
  );
}

/** 경기 상세의 두 팀 순위 비교 */
export default function TeamCompare({ fixture }) {
  const leagueId = fixture.league?.id;
  const { data, loading } = useAsync(() => (leagueId ? api.standings(leagueId) : Promise.resolve([])), [leagueId]);

  if (loading || !data?.length) return null;
  const h = data.find((s) => s.team.id === fixture.home.id);
  const a = data.find((s) => s.team.id === fixture.away.id);
  if (!h || !a) return null;

  const ext = fixture.league.externalId;
  const hz = zoneOf(ext, h.rank);
  const az = zoneOf(ext, a.rank);
  const gap = Math.abs(h.points - a.points);
  const leader = h.points === a.points ? null : h.points > a.points ? fixture.home.name : fixture.away.name;

  return (
    <section className="card team-compare" aria-labelledby="tc-title">
      <div className="tc-head">
        <h2 id="tc-title" className="tc-title">순위 비교</h2>
        <Link to={`/standings?league=${leagueId}`} className="more">{fixture.league.name} 순위표</Link>
      </div>

      <div className="tc-teams">
        <Link to={`/teams/${fixture.home.id}`} className="tc-team">
          <Emblem src={fixture.home.logoUrl} name={fixture.home.name} size={40} />
          <strong>{fixture.home.name}</strong>
        </Link>
        <div className="tc-ranks">
          <div className="tc-rank">
            <strong className="num">{h.rank}<small>위</small></strong>
            {hz && <span className="tc-zone" style={{ '--zone': hz.color }}>{hz.label}</span>}
          </div>
          <span className="tc-vs">VS</span>
          <div className="tc-rank">
            <strong className="num">{a.rank}<small>위</small></strong>
            {az && <span className="tc-zone" style={{ '--zone': az.color }}>{az.label}</span>}
          </div>
        </div>
        <Link to={`/teams/${fixture.away.id}`} className="tc-team tc-team--away">
          <Emblem src={fixture.away.logoUrl} name={fixture.away.name} size={40} />
          <strong>{fixture.away.name}</strong>
        </Link>
      </div>

      <PointsBar home={h.points} away={a.points} />
      <p className="tc-gap muted small">
        {leader ? <>승점 <strong>{gap}점</strong> 차이로 <strong>{leader}</strong>이(가) 앞서 있어요</> : '두 팀 승점이 같아요'}
        {h.played !== a.played && ` · 치른 경기 수가 달라요 (${h.played} : ${a.played})`}
      </p>

      <div className="tc-rows">
        <Row label="승점" home={h.points} away={a.points} better={better(h.points, a.points)} />
        <Row label="경기" home={h.played} away={a.played} better={null} />
        <Row label="승 · 무 · 패" home={`${h.win} · ${h.draw} · ${h.lose}`} away={`${a.win} · ${a.draw} · ${a.lose}`}
             better={better(h.win, a.win)} />
        <Row label="득점" sub="경기당" home={<>{h.goalsFor}<small>{pg(h.goalsFor, h.played)}</small></>}
             away={<>{a.goalsFor}<small>{pg(a.goalsFor, a.played)}</small></>}
             better={better(h.goalsFor / (h.played || 1), a.goalsFor / (a.played || 1))} />
        <Row label="실점" sub="경기당" home={<>{h.goalsAgainst}<small>{pg(h.goalsAgainst, h.played)}</small></>}
             away={<>{a.goalsAgainst}<small>{pg(a.goalsAgainst, a.played)}</small></>}
             better={better(h.goalsAgainst / (h.played || 1), a.goalsAgainst / (a.played || 1), false)} />
        <Row label="득실차" home={signed(h.goalDiff)} away={signed(a.goalDiff)} better={better(h.goalDiff, a.goalDiff)} />
        <Row label="최근 5경기" home={<FormDots form={h.form || fixture.home.form} />}
             away={<FormDots form={a.form || fixture.away.form} />} better={null} />
      </div>
      <p className="muted small tc-note">더 나은 기록은 밝게 표시해요. 득점 · 실점은 경기당 기록으로 비교해요.</p>
    </section>
  );
}
