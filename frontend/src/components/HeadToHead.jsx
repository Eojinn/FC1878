import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';

/* 경기 상세의 상대 전적: 두 팀의 지난 맞대결 (최근 10경기, football-data.org) */

function dateLabel(dt) {
  if (!dt) return '';
  const [y, m, d] = dt.slice(0, 10).split('-');
  return `${y}.${m}.${d}`;
}

export default function HeadToHead({ fixture }) {
  const { data, loading, error } = useAsync(() => api.headToHead(fixture.id), [fixture.id]);
  const home = fixture.home.name;
  const away = fixture.away.name;

  let body;
  if (loading) body = <p className="muted">상대 전적 불러오는 중… (데이터 제공처 요청 간격 때문에 몇 초 걸릴 수 있어요)</p>;
  else if (error) body = <p className="muted">상대 전적을 불러오지 못했어요.</p>;
  else if (!data?.available) body = <p className="muted">{data?.message ?? '상대 전적 정보가 없어요.'}</p>;
  else if (data.played === 0) body = <p className="muted">최근 맞대결 기록이 없어요.</p>;
  else {
    const pct = (n) => `${(n / data.played) * 100}%`;
    body = (
      <>
        <div className="h2h-summary">
          <div className="h2h-summary__side">
            <strong className="num">{data.homeWins}</strong><span>{home} 승</span>
          </div>
          <div className="h2h-summary__side is-draw">
            <strong className="num">{data.draws}</strong><span>무</span>
          </div>
          <div className="h2h-summary__side">
            <strong className="num">{data.awayWins}</strong><span>{away} 승</span>
          </div>
        </div>
        <div className="h2h-bar" aria-hidden="true">
          <span className="h2h-bar__home" style={{ width: pct(data.homeWins) }} />
          <span className="h2h-bar__draw" style={{ width: pct(data.draws) }} />
          <span className="h2h-bar__away" style={{ width: pct(data.awayWins) }} />
        </div>
        <p className="muted small center">최근 {data.played}경기 · 골 {data.homeGoals} : {data.awayGoals}</p>
        <ul className="h2h-list">
          {data.matches.map((m, i) => (
            <li key={i} className="h2h-row">
              <span className="h2h-row__meta muted small">{dateLabel(m.date)}<br />{m.competition}</span>
              <span className={'h2h-row__team is-home' + (winnerName(m) === m.homeName ? ' is-win' : '')}>{m.homeName}</span>
              <span className="h2h-row__score num">
                {m.homeScore} : {m.awayScore}
                {m.homePenalty != null && <small className="muted"> (PK {m.homePenalty}-{m.awayPenalty})</small>}
              </span>
              <span className={'h2h-row__team' + (winnerName(m) === m.awayName ? ' is-win' : '')}>{m.awayName}</span>
              <span className={`h2h-row__res h2h-row__res--${m.result}`}>
                {m.result === 'D' ? '무' : m.result === 'H' ? `${home} 승` : `${away} 승`}
              </span>
            </li>
          ))}
        </ul>
      </>
    );
  }

  return (
    <section className="card h2h">
      <h2 className="h2h__title">상대 전적</h2>
      {body}
    </section>
  );
}

/** 그 경기에서 이긴 팀 이름 (무승부면 null) — 이름 굵게 표시용 */
function winnerName(m) {
  if (m.homePenalty != null && m.homeScore === m.awayScore) return m.homePenalty > m.awayPenalty ? m.homeName : m.awayName;
  if (m.homeScore === m.awayScore) return null;
  return m.homeScore > m.awayScore ? m.homeName : m.awayName;
}
