import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import Emblem from './Emblem';

/* 경기 상세의 상대 전적: 두 팀의 지난 맞대결 (최근 10경기, football-data.org) */

/** "2026-12-05T..." → "2026.12.05" */
function dateLabel(dt) {
  if (!dt) return '';
  const [y, m, d] = dt.slice(0, 10).split('-');
  return `${y}.${m}.${d}`;
}

/** 경기 상세의 상대 전적 (승 · 무 · 패 막대와 지난 경기 목록) */
export default function HeadToHead({ fixture }) {
  const { data, loading, error } = useAsync(() => api.headToHead(fixture.id), [fixture.id]);
  const home = fixture.home.name;
  const away = fixture.away.name;
  // 지난 경기 팀 이름 → 이번 경기 팀 로고 (이름이 같을 때만)
  const logoOf = (name) => (name === home ? fixture.home.logoUrl : name === away ? fixture.away.logoUrl : null);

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
          <div className={'h2h-summary__side is-home' + (data.homeWins > data.awayWins ? ' is-lead' : '')}>
            {data.homeWins > data.awayWins && <span className="h2h-lead">우세</span>}
            <strong className="num">{data.homeWins}</strong><span>{home} 승</span>
          </div>
          <div className="h2h-summary__side is-draw">
            <strong className="num">{data.draws}</strong><span>무</span>
          </div>
          <div className={'h2h-summary__side is-away' + (data.awayWins > data.homeWins ? ' is-lead' : '')}>
            {data.awayWins > data.homeWins && <span className="h2h-lead">우세</span>}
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
          {data.matches.map((m, i) => {
            const win = winnerName(m);
            const sideOf = (name) => (win == null ? 'draw' : win === name ? 'win' : 'lose');
            const hs = sideOf(m.homeName);
            const as = sideOf(m.awayName);
            return (
              <li key={i} className={`h2h-row h2h-row--${m.result}`}>
                <span className="h2h-row__meta muted small">{dateLabel(m.date)}<br />{m.competition}</span>
                <span className={`h2h-row__team is-home is-${hs}`}>
                  <OutcomeTag side={hs} />
                  <span className="h2h-row__name">{m.homeName}</span>
                  <Emblem src={logoOf(m.homeName)} name={m.homeName} size={22} />
                </span>
                <span className="h2h-row__score num">
                  <b className={`is-${hs}`}>{m.homeScore}</b>
                  <span className="h2h-row__colon">:</span>
                  <b className={`is-${as}`}>{m.awayScore}</b>
                  {m.homePenalty != null && <small className="h2h-row__pk">PK {m.homePenalty}-{m.awayPenalty}</small>}
                </span>
                <span className={`h2h-row__team is-${as}`}>
                  <Emblem src={logoOf(m.awayName)} name={m.awayName} size={22} />
                  <span className="h2h-row__name">{m.awayName}</span>
                  <OutcomeTag side={as} />
                </span>
                <span className={`h2h-row__res h2h-row__res--${m.result}`}>
                  {m.result === 'D' ? '무승부' : m.result === 'H' ? `${home} 승` : `${away} 승`}
                </span>
              </li>
            );
          })}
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

/** 팀 이름 옆 승 / 패 / 무 표시 */
function OutcomeTag({ side }) {
  const label = { win: '승', lose: '패', draw: '무' }[side];
  return <span className={`h2h-tag h2h-tag--${side}`}>{label}</span>;
}

/** 그 경기에서 이긴 팀 이름 (무승부면 null) — 이름 굵게 표시용 */
function winnerName(m) {
  if (m.homePenalty != null && m.homeScore === m.awayScore) return m.homePenalty > m.awayPenalty ? m.homeName : m.awayName;
  if (m.homeScore === m.awayScore) return null;
  return m.homeScore > m.awayScore ? m.homeName : m.awayName;
}
