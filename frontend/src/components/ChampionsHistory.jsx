import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { buildBracket, championOf } from '../utils/bracket';
import { CHAMPIONS_HISTORY, crestNames, finalScoreText, sideOf, titleCounts } from '../utils/championsHistory';
import Emblem from './Emblem';

/**
 * 결승이 끝났는데 아직 역대 기록에 없는 시즌이면 (예: 2030 월드컵) 대진표 결과로 한 줄 만들기
 */
function latestFinal(history, data) {
  if (!data?.season) return null;
  const year = history.seasonToYear(data.season);
  if (history.finals.some((f) => f.year === year)) return null;
  const { columns } = buildBracket(data.knockout);
  const champion = championOf(columns);
  if (!champion) return null;
  const tie = columns[columns.length - 1].ties[0];
  const runnerUp = tie.teams.find((t) => t.id !== champion.id);
  const [a, b] = tie.teams[0].id === champion.id ? tie.agg : [...tie.agg].reverse();
  return {
    year, place: '', score: `${a}-${b}`,
    pen: tie.pens ? `${tie.pens[champion.id]}-${tie.pens[runnerUp.id]}` : null,
    winnerName: champion.name, winnerLogo: champion.logoUrl,
    runnerUpName: runnerUp.name, runnerUpLogo: runnerUp.logoUrl,
  };
}

/** 팀 한 칸 (국기 / 엠블럼 + 이름) */
function Side({ side, strong }) {
  return (
    <span className="wc-nation">
      <Emblem src={side.logoUrl} name={side.name} size={22} />
      {strong ? <strong>{side.name}</strong> : <span>{side.name}</span>}
    </span>
  );
}

/**
 * 역대 우승 (월드컵 · 챔피언스리그): 위에 팀별 우승 횟수, 아래에 연도(시즌)별 결승 기록.
 * 나라는 국기, 클럽은 팀 엠블럼으로 표시
 */
export default function ChampionsHistory({ leagueId, externalId }) {
  const history = CHAMPIONS_HISTORY[externalId];
  // 진행 중인 시즌의 결승이 끝났으면 그 결과도 함께 (실패해도 지난 기록은 그대로 보여 줌)
  const { data } = useAsync(() => api.tournament(leagueId).catch(() => null), [leagueId]);
  // 클럽 엠블럼: 기록에 적힌 영문 이름으로 서버 DB 에서 찾기 (없는 팀은 이름 약자 원)
  const { data: logos } = useAsync(
    () => (history?.crests ? api.teamLogos(crestNames(history)).catch(() => ({})) : Promise.resolve({})), [externalId]);
  if (!history) return null;
  const extra = latestFinal(history, data);
  const finals = extra ? [extra, ...history.finals] : history.finals;
  const counts = titleCounts(history, finals, logos || {});
  const most = counts[0].years.length;

  return (
    <div className={'stack wc-history' + (history.crests ? '' : ' is-flags')}>
      <section className="card wc-titles" aria-label={`${history.unit}별 우승 횟수`}>
        <h2 className="wc-history__title">{history.unit}별 우승 횟수 <small>{finals.length}개 대회 · {counts.length}{history.unit === '나라' ? '개국' : '개 클럽'}</small></h2>
        <ol className="wc-titles__list">
          {counts.map((c) => (
            <li key={c.key} className={'wc-title' + (c.years.length === most ? ' is-top' : '')}>
              <Emblem src={c.logoUrl} name={c.name} size={40} />
              <div className="wc-title__body">
                <strong>{c.name}</strong>
                {/* 별: 우승 횟수만큼 (유니폼 엠블럼 위 별처럼) */}
                <span className="wc-title__stars" aria-hidden="true">{'★'.repeat(c.years.length)}</span>
                <span className="wc-title__years">
                  {[...c.years].sort((x, y) => x - y).map((y) => <span key={y}>{history.yearLabel(y)}</span>)}
                </span>
              </div>
              <span className="wc-title__count num">
                {c.years.length}<small>회</small>
              </span>
            </li>
          ))}
        </ol>
      </section>

      <section className="card" aria-label={history.listTitle}>
        <h2 className="wc-history__title">{history.listTitle}</h2>
        <div className="table-wrap">
          <table className="table wc-finals">
            <thead>
              <tr>
                <th>{history.unit === '나라' ? '연도' : '시즌'}</th>
                <th className="left">{history.placeLabel}</th>
                <th className="left">우승</th>
                <th>결승</th>
                <th className="left">준우승</th>
              </tr>
            </thead>
            <tbody>
              {finals.map((f) => (
                <tr key={f.year}>
                  <td className="num wc-finals__year">{history.yearLabel(f.year)}</td>
                  <td className="left wc-finals__host">{f.place || '-'}</td>
                  <td className="left"><Side side={sideOf(history, f, 'winner', logos || {})} strong /></td>
                  <td className="wc-finals__score num">{finalScoreText(f)}</td>
                  <td className="left wc-finals__runner"><Side side={sideOf(history, f, 'runnerUp', logos || {})} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="wc-history__note">{history.note}</p>
      </section>
    </div>
  );
}
