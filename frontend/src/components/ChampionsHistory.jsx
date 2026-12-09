import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { buildBracket, championOf } from '../utils/bracket';
import { finalScoreText, flagUrl, NATIONS, titleCounts, WORLD_CUP_FINALS } from '../utils/worldCupHistory';
import Emblem from './Emblem';

/**
 * 결승이 끝났는데 아직 역대 기록에 없는 시즌이면 (예: 2030년 대회) 대진표 결과로 한 줄 만들기
 */
function latestFinal(data) {
  if (!data?.season || WORLD_CUP_FINALS.some((f) => f.year === data.season)) return null;
  const { columns } = buildBracket(data.knockout);
  const champion = championOf(columns);
  if (!champion) return null;
  const tie = columns[columns.length - 1].ties[0];
  const runnerUp = tie.teams.find((t) => t.id !== champion.id);
  const [a, b] = tie.agg;
  const i = tie.teams[0].id === champion.id ? 0 : 1;
  const score = i === 0 ? `${a}-${b}` : `${b}-${a}`;
  const pen = tie.pens ? `${tie.pens[champion.id]}-${tie.pens[runnerUp.id]}` : null;
  return {
    year: data.season, host: '', score, pen,
    winnerName: champion.name, winnerLogo: champion.logoUrl,
    runnerUpName: runnerUp.name, runnerUpLogo: runnerUp.logoUrl,
  };
}

/** 나라 한 칸 (국기 + 이름) */
function Nation({ code, name, logo, strong }) {
  const label = name || NATIONS[code];
  return (
    <span className="wc-nation">
      <Emblem src={logo || flagUrl(code)} name={label} size={22} rounded />
      {strong ? <strong>{label}</strong> : <span>{label}</span>}
    </span>
  );
}

/** 월드컵 역대 우승: 위에 나라별 우승 횟수, 아래에 연도별 결승 기록 */
export default function ChampionsHistory({ leagueId }) {
  // 진행 중인 시즌의 결승이 끝났으면 그 결과도 함께 (실패해도 지난 기록은 그대로 보여 줌)
  const { data } = useAsync(() => api.tournament(leagueId).catch(() => null), [leagueId]);
  const extra = latestFinal(data);
  const finals = extra ? [extra, ...WORLD_CUP_FINALS] : WORLD_CUP_FINALS;
  const counts = titleCounts(finals);
  const most = counts[0].years.length;

  return (
    <div className="stack wc-history">
      <section className="card wc-titles" aria-label="나라별 우승 횟수">
        <h2 className="wc-history__title">나라별 우승 횟수 <small>{finals.length}개 대회</small></h2>
        <ol className="wc-titles__list">
          {counts.map((c) => (
            <li key={c.code || c.name} className={'wc-title' + (c.years.length === most ? ' is-top' : '')}>
              <Emblem src={c.logoUrl} name={c.name} size={40} rounded />
              <div className="wc-title__body">
                <strong>{c.name}</strong>
                <span className="wc-title__years">{[...c.years].sort((x, y) => x - y).join(' · ')}</span>
              </div>
              <span className="wc-title__count num">
                {c.years.length}<small>회</small>
              </span>
              {/* 별: 우승 횟수만큼 (유니폼 엠블럼 위 별처럼) */}
              <span className="wc-title__stars" aria-hidden="true">{'★'.repeat(c.years.length)}</span>
            </li>
          ))}
        </ol>
      </section>

      <section className="card" aria-label="연도별 결승 기록">
        <h2 className="wc-history__title">연도별 우승 팀</h2>
        <div className="table-wrap">
          <table className="table wc-finals">
            <thead>
              <tr>
                <th>연도</th>
                <th className="left">개최국</th>
                <th className="left">우승</th>
                <th>결승</th>
                <th className="left">준우승</th>
              </tr>
            </thead>
            <tbody>
              {finals.map((f) => (
                <tr key={f.year}>
                  <td className="num wc-finals__year">{f.year}</td>
                  <td className="left wc-finals__host">{f.host || '-'}</td>
                  <td className="left"><Nation code={f.winner} name={f.winnerName} logo={f.winnerLogo} strong /></td>
                  <td className="wc-finals__score num">{finalScoreText(f)}</td>
                  <td className="left wc-finals__runner"><Nation code={f.runnerUp} name={f.runnerUpName} logo={f.runnerUpLogo} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="wc-history__note">서독(1954 ~ 1990)의 우승은 독일 횟수에 포함했어요. 1950년은 결승전 없이 결선 리그로 치러져, 우승을 가른 마지막 경기 결과예요.</p>
      </section>
    </div>
  );
}
