import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { buildBracket, championOf, splitBracket, THIRD_PLACE } from '../utils/bracket';
import { CHAMPIONS_HISTORY } from '../utils/championsHistory';
import { crestNamesOf, pastEdition, pastYears, withCrests } from '../utils/pastTournaments';
import { zoneOf, zonesOf } from '../utils/zones';
import { kickoffLabel } from '../utils/format';
import Emblem from './Emblem';
import StateBox from './StateBox';

/**
 * 이번 대회 경기가 아직 없어도 지난 대회로 바꿔 보여 주지 않고 "아직 진행 전"이라고 안내하는 대회 (챔스 · 월드컵).
 * 지난 대회는 연도(시즌) 버튼으로 봄. 유로는 다음 대회 전까지 가장 최근 대회를 대신 보여 줌
 */
const NO_FALLBACK = [2001, 2000];

/** 조별리그 / 토너먼트를 나눠 보여 주는 대회 (월드컵 · 유로 · 챔피언스리그, football-data.org 대회 ID) */
export const TOURNAMENT_LEAGUES = [2000, 2018, 2001];

/** 조별리그 탭 이름 (챔스는 리그 페이즈) */
export const groupStageLabel = (externalId) => (externalId === 2001 ? '리그 페이즈' : '조별리그');

/** 지난 시즌 클럽 기록(챔스)에 서버 DB 의 엠블럼 채우기 (영문 이름으로 찾음, 나라 기록은 국기라 그대로) */
function useCrests(edition) {
  const names = crestNamesOf(edition);
  const { data } = useAsync(() => (names.length ? api.teamLogos(names).catch(() => ({})) : Promise.resolve(null)),
    [edition?.title ?? '']);
  return withCrests(edition, data);
}

/** 지난 대회 경기 날짜 "2024년 7월 14일" */
const staticDate = (iso) => {
  const [y, m, d] = iso.slice(0, 10).split('-').map(Number);
  return `${y}년 ${m}월 ${d}일`;
};

/** 이긴 쪽: 'home' | 'away' | null (끝난 경기만, 승부차기까지 봄) */
function winnerOf(f) {
  if (f.status !== 'FINISHED' || f.homeScore == null || f.awayScore == null) return null;
  if (f.homeScore !== f.awayScore) return f.homeScore > f.awayScore ? 'home' : 'away';
  if (f.homePenalty != null && f.awayPenalty != null && f.homePenalty !== f.awayPenalty) {
    return f.homePenalty > f.awayPenalty ? 'home' : 'away';
  }
  return null;
}

/** 경기 카드 한 장 (날짜, 두 팀, 점수, 승부차기). 누르면 경기 상세 */
function MatchCard({ f }) {
  const win = winnerOf(f);
  const played = f.status === 'FINISHED' || f.status === 'LIVE';
  const side = (team, score, key) => (
    <div className={'ko-match__team' + (win === key ? ' is-win' : win ? ' is-lose' : '')}>
      <Emblem src={team.logoUrl} name={team.name} size={20} />
      <span className="ellipsis">{team.name}</span>
      <strong className="num">{played ? score : ''}</strong>
    </div>
  );
  const body = (
    <>
      <span className="ko-match__time">
        {f.status === 'LIVE' ? <><span className="tag tag--live">LIVE</span> {f.elapsed ?? ''}′</>
          : f.id == null ? `${f.matchday ? `${f.matchday}차전 · ` : ''}${staticDate(f.kickoffAt)}` : kickoffLabel(f.kickoffAt)}
      </span>
      {side(f.home, f.homeScore, 'home')}
      {side(f.away, f.awayScore, 'away')}
      {f.homePenalty != null && <span className="ko-match__pen muted small">승부차기 {f.homePenalty}-{f.awayPenalty}</span>}
    </>
  );
  // 지난 대회 기록(경기 상세가 없음)은 링크 없이
  if (f.id == null) return <div className="ko-match is-static">{body}</div>;
  return <Link to={`/fixtures/${f.id}`} className={'ko-match' + (f.status === 'LIVE' ? ' is-live' : '')}>{body}</Link>;
}

/** 역대 우승 탭이 있는 대회 (외부 ID): 월드컵 · 유로 · 챔피언스리그 */
export const HISTORY_LEAGUES = Object.keys(CHAMPIONS_HISTORY).map(Number);

/** 조별리그 · 토너먼트 (· 역대 우승) 탭 */
export function StageTabs({ externalId, stage, onChange }) {
  return (
    <div className="tb-tabs stage-tabs" role="tablist" aria-label="경기 단계">
      {[['group', groupStageLabel(externalId)], ['knockout', '토너먼트'],
        ...(HISTORY_LEAGUES.includes(externalId) ? [['history', '역대 우승']] : [])].map(([key, label]) => (
        <button key={key} type="button" role="tab" aria-selected={stage === key}
                className={'tb-tab' + (stage === key ? ' is-active' : '')} onClick={() => onChange(key)}>
          {label}
        </button>
      ))}
    </div>
  );
}

/** 맞대결 한 칸의 팀 한 줄 (엠블럼 · 이름 · 점수, 이긴 팀 강조) */
function TieTeam({ tie, team, index }) {
  const win = tie.winnerId === team.id;
  const lose = tie.winnerId != null && !win;
  const legs = tie.legs.length > 1 && tie.status !== 'upcoming';
  return (
    <div className={'tie__team' + (win ? ' is-win' : '') + (lose ? ' is-lose' : '')}>
      <Emblem src={team.logoUrl} name={team.name} size={18} />
      <span className="ellipsis">{team.name}</span>
      {legs && (
        <span className="tie__legs" title="1차전 · 2차전">
          {tie.legs.map((f) => (f.status === 'SCHEDULED' ? '-' : (f.home.id === team.id ? f.homeScore : f.awayScore))).join(' · ')}
        </span>
      )}
      <strong className="tie__score num">
        {tie.agg ? tie.agg[index] : ''}
        {tie.pens && <small className="tie__pen">({tie.pens[team.id]})</small>}
      </strong>
    </div>
  );
}

/** 맞대결 카드: 두 팀 (+ 진행 중 / 예정이면 상태 줄). 누르면 (2차전이 있으면 마지막) 경기 상세 */
function TieCard({ tie }) {
  const f = tie.legs[tie.legs.length - 1];
  const live = tie.status === 'live';
  const labels = [tie.legs.length > 1 && (tie.status === 'upcoming' ? '1 · 2차전' : '합계'), f.aet && '연장', tie.pens && '승부차기']
    .filter(Boolean);
  // 끝난 경기는 날짜를 툴팁으로만 (칸을 낮게 해서 대진표가 한 화면에 들어오도록)
  const showMeta = live || tie.status === 'upcoming' || labels.length > 0;
  const className = 'tie' + (live ? ' is-live' : '') + (tie.status === 'upcoming' ? ' is-upcoming' : '') + (f.id == null ? ' is-static' : '');
  const body = (
    <>
      {showMeta && (
        <span className="tie__meta">
          {live && <><span className="tie__live">LIVE</span>{f.elapsed != null && `${f.elapsed}′`}</>}
          {tie.status === 'upcoming' && kickoffLabel(tie.kickoffAt)}
          {labels.length > 0 && <span className="tie__agg-label">{labels.join(' · ')}</span>}
        </span>
      )}
      {tie.teams.map((t, i) => <TieTeam key={t.id} tie={tie} team={t} index={i} />)}
    </>
  );
  // 지난 대회 기록(경기 상세가 없음)은 링크 없이
  if (f.id == null) return <div className={className} title={staticDate(tie.kickoffAt)}>{body}</div>;
  return <Link to={`/fixtures/${f.id}`} title={kickoffLabel(tie.kickoffAt)} className={className}>{body}</Link>;
}


/** 3·4위전 (대진표 선과는 따로) */
function ThirdPlace({ ties }) {
  return (
    <div className="bracket__third">
      <h3 className="bracket__head">{THIRD_PLACE}</h3>
      {ties.map((t) => <TieCard key={t.key} tie={t} />)}
    </div>
  );
}

/** 우승 팀 표시 (결승이 끝났을 때) */
function Champion({ team }) {
  return (
    <div className="champion">
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round"
           strokeLinejoin="round" aria-hidden="true">
        <path d="M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0V4zM7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4" />
      </svg>
      <span className="champion__label">우승</span>
      <Emblem src={team.logoUrl} name={team.name} size={34} />
      <strong>{team.name}</strong>
    </div>
  );
}

/** 대진표 한 열. side: 'left'(선이 오른쪽으로) / 'right'(선이 왼쪽으로) / 'center'(결승) */
function BracketColumn({ col, side, children }) {
  // 다음 라운드로 이어지는 열은 두 칸씩 묶어서 가운데 쪽에 ㄷ자 선
  const groups = col.linked
    ? Array.from({ length: Math.ceil(col.ties.length / 2) }, (_, i) => col.ties.slice(i * 2, i * 2 + 2))
    : col.ties.map((t) => [t]);
  return (
    <div className={`bracket__col is-${side}` + (col.linked ? ' is-out' : '') + (col.round === '결승' ? ' is-final' : '')}>
      <h3 className="bracket__head">{col.round}</h3>
      <div className="bracket__body">
        {groups.map((g) => (
          <div key={g.map((t) => t.key).join('|')} className={'bracket__pair' + (g.length === 2 ? ' is-pair' : '')}>
            {g.map((t) => (
              <div key={t.key} className="bracket__slot"><TieCard tie={t} /></div>
            ))}
          </div>
        ))}
      </div>
      {children}
    </div>
  );
}

/**
 * 토너먼트 대진표 (가로형): 왼쪽 절반 → 가운데 결승 ← 오른쪽 절반.
 * 다음 라운드에서 만나는 맞대결끼리 선으로 이어 줌. 1 · 2차전은 한 칸으로 묶어 합계, 승부차기는 괄호.
 * 우승 팀과 3·4위전은 가운데 결승 열 위아래에
 */
export function KnockoutBracket({ leagueId, externalId, year = null }) {
  // 연도를 고르면 그 대회 기록 (서버 요청 없음)
  const picked = year != null ? pastEdition(externalId, year) : null;
  const { data, loading: fetching, error } = useAsync(
    () => (picked ? Promise.resolve(null) : api.tournament(leagueId)), [leagueId, externalId, year]);
  const loading = !picked && fetching;
  // 이번 대회 토너먼트 경기가 아직 없으면 (예: 유로 2028 전) 가장 최근 지난 대회 대진표를 대신 보여 줌
  // 단, 챔스 · 월드컵은 지난 대회 대신 "아직 진행 전"이라고 안내 (지난 대회는 연도 · 시즌 버튼으로)
  const pending = NO_FALLBACK.includes(externalId);
  const fallback = !picked && !pending && !loading && !error && !data?.knockout?.length ? pastEdition(externalId) : null;
  const past = useCrests(picked || fallback);
  const { columns, third } = buildBracket(past ? past.knockout : data?.knockout);
  const { left, center, right } = splitBracket(columns);
  const champion = championOf(columns);
  const thirdBox = third.length > 0 && <ThirdPlace ties={third} />;
  return (
    <section className="card ko" aria-label="토너먼트">
      <StateBox loading={loading} error={error} empty={!columns.length && !third.length}
                emptyText={pending ? <NotStarted externalId={externalId} season={data?.season} /> : '아직 토너먼트 경기가 없어요.'}>
        {fallback && (
          <p className="ko-past muted small">
            <strong>지난 대회 · {fallback.title}</strong> 결선 토너먼트예요. 다음 대회 토너먼트가 시작되면 여기에 실시간으로 보여요.
          </p>
        )}
        {picked && <p className="ko-past muted small"><strong>{picked.title}</strong> 결선 토너먼트 기록이에요.</p>}
        <div className="bracket">
          {left.map((c) => <BracketColumn key={c.round} col={c} side="left" />)}
          {center && (
            <BracketColumn col={center} side="center">
              {champion && <Champion team={champion} />}
              {thirdBox}
            </BracketColumn>
          )}
          {right.map((c) => <BracketColumn key={c.round} col={c} side="right" />)}
        </div>
        {!center && thirdBox}
      </StateBox>
    </section>
  );
}

/** 챔스 · 월드컵 이번 대회 토너먼트가 아직 시작 전일 때 안내 */
function NotStarted({ externalId, season }) {
  const club = externalId === 2001;
  const label = club
    ? (season ? `${season}-${String((season + 1) % 100).padStart(2, '0')} 시즌 ` : '이번 시즌 ')
    : (season ? `${season} 월드컵 ` : '이번 월드컵 ');
  return (
    <div className="ko-pending">
      <strong>{label}토너먼트는 아직 진행되기 전이에요.</strong>
      <span className="muted small">
        {club
          ? '리그 페이즈가 끝나면 플레이오프부터 대진표가 채워져요. 지난 시즌 대진표는 위의 시즌 버튼에서 볼 수 있어요.'
          : '조별리그가 끝나면 토너먼트 대진표가 채워져요. 지난 대회 대진표는 위의 연도 버튼에서 볼 수 있어요.'}
      </span>
    </div>
  );
}

/** 조별리그 경기: 조마다 경기 목록 (팀이 어느 조인지는 순위표로 알아냄) */
export function GroupMatches({ leagueId }) {
  const { data, loading, error } = useAsync(
    () => Promise.all([api.tournament(leagueId), api.standings(leagueId)]), [leagueId]);
  const [tour, table] = data || [];
  const groupOf = new Map((table || []).map((s) => [s.team.id, s.group]));
  const byGroup = new Map();
  for (const f of tour?.groupStage || []) {
    const g = groupOf.get(f.home.id) || groupOf.get(f.away.id) || '기타';
    if (!byGroup.has(g)) byGroup.set(g, []);
    byGroup.get(g).push(f);
  }
  const groups = [...byGroup.entries()].sort(([a], [b]) => a.localeCompare(b));
  return (
    <section className="card ko" aria-label="조별리그 경기">
      <h2 className="h3 titled titled--blue">조별리그 경기</h2>
      <StateBox loading={loading} error={error} empty={!groups.length} emptyText="조별리그 경기가 아직 없어요.">
        <div className="group-matches">
          {groups.map(([g, list]) => (
            <div key={g} className="group-matches__group">
              <h3 className="ko__title">{g === '기타' ? g : `${g}조`}</h3>
              <div className="ko__list">
                {list.map((f) => <MatchCard key={f.id} f={f} />)}
              </div>
            </div>
          ))}
        </div>
      </StateBox>
    </section>
  );
}


/**
 * 이번 대회 조별리그 경기가 아직 없으면 (예: 유로 2028 전) 지난 대회 조별리그를 보여 주고,
 * 있으면 원래 화면(children: 순위표 · 조별 경기)을 그대로
 */
export function PastGroupGate({ leagueId, externalId, year = null, children }) {
  const picked = year != null ? pastEdition(externalId, year) : null;
  // 챔스 · 월드컵은 이번 대회가 비어 있어도 지난 대회로 바꿔 보여 주지 않음
  const latest = NO_FALLBACK.includes(externalId) ? null : pastEdition(externalId);
  const { data, loading, error } = useAsync(
    () => (!picked && latest ? api.tournament(leagueId) : Promise.resolve(null)), [leagueId, externalId, year]);
  const shown = picked || latest;
  if (!picked && (!latest || error || (data && data.groupStage?.length))) return children;
  if (!picked && loading) return <section className="card"><StateBox loading /></section>;
  // 챔스는 조 대신 36팀 리그 페이즈 한 표
  return shown.leaguePhase
    ? <PastLeaguePhase past={shown} fallback={!picked} />
    : <PastGroupStage past={shown} fallback={!picked} />;
}

/** 지난 시즌 챔스 리그 페이즈: 36팀 최종 순위 (1~8위 16강 직행 · 9~24위 플레이오프 · 25위부터 탈락) */
function PastLeaguePhase({ past: raw, fallback = false }) {
  const past = useCrests(raw);
  const zones = zonesOf(2001);
  return (
    <div className="stack">
      <p className="ko-past muted small">
        {fallback
          ? <><strong>지난 시즌 · {past.title}</strong> 리그 페이즈예요. 이번 시즌 경기가 시작되면 여기에 실시간 순위가 보여요.</>
          : <><strong>{past.title}</strong> 리그 페이즈 최종 순위예요. 플레이오프부터 결승까지는 토너먼트 탭에서 볼 수 있어요.</>}
      </p>
      <section className="card table-wrap" aria-label={`${past.title} 리그 페이즈 순위`}>
        <table className="table">
          <thead>
            <tr><th>#</th><th className="left">팀</th><th>경기</th><th>승</th><th>무</th><th>패</th><th>득실</th><th>승점</th></tr>
          </thead>
          <tbody>
            {past.leaguePhase.map((r, i) => {
              const zone = zoneOf(2001, r.rank);
              const prev = i > 0 ? zoneOf(2001, r.rank - 1) : null;
              const gd = r.goalsFor - r.goalsAgainst;
              return (
                <tr key={r.team.id} className={i > 0 && zone?.key !== prev?.key ? 'zone-break' : undefined}>
                  <td className="rank-num zone-cell" title={zone?.label}>
                    {zone && <span className="zone-bar" style={{ background: zone.color }} aria-hidden="true" />}
                    {r.rank}
                  </td>
                  <td className="left"><span className="team-cell"><Emblem src={r.team.logoUrl} name={r.team.name} size={24} />{r.team.name}</span></td>
                  <td className="num">{r.played}</td>
                  <td className="num">{r.won}</td>
                  <td className="num">{r.draw}</td>
                  <td className="num">{r.lost}</td>
                  <td className="num" title={`${r.goalsFor}득점 ${r.goalsAgainst}실점`}>{gd > 0 ? '+' : ''}{gd}</td>
                  <td><strong className="num">{r.points}</strong></td>
                </tr>
              );
            })}
          </tbody>
        </table>
        <div className="zone-legend">
          {zones.map((z) => (
            <span key={z.key} className="zone-legend__item">
              <span className="zone-legend__dot" style={{ background: z.color }} />
              {z.label} <span className="muted">{`${z.from}~${z.to}위`}</span>
            </span>
          ))}
        </div>
        <p className="muted small past-note">리그 페이즈 144경기의 개별 결과는 넣지 않았어요 (최종 순위만). 출처: Wikipedia · UEFA.</p>
      </section>
    </div>
  );
}

/**
 * 대회 연도 고르기: 이번 대회(서버 실시간) + 지난 대회들(기록). 지난 대회 기록이 있는 대회(월드컵 · 유로)만.
 * leaders: 득점 · 도움 순위 화면이면 그 기록이 있는 연도만
 * 이번 대회가 지난 기록과 같은 해면(예: 서버가 아직 유로 2024 시즌) 그 연도는 한 번만
 */
export function YearPicker({ leagueId, externalId, year, leaders = false, onChange }) {
  const years = pastYears(externalId, { leaders });
  const { data } = useAsync(() => (years.length ? api.tournament(leagueId).catch(() => null) : Promise.resolve(null)),
    [leagueId, externalId]);
  if (!years.length) return null;
  const current = data?.season;
  // 챔스처럼 두 해에 걸친 시즌은 "2026-27"
  const club = externalId === 2001;
  const seasonLabel = (s) => (club ? `${s}-${String((s + 1) % 100).padStart(2, '0')}` : `${s}`);
  const past = years.filter((y) => y.season !== current);
  if (!past.length) return null; // 고를 게 이번 대회뿐이면 숨김
  const chip = (key, label, active) => (
    <button key={key} type="button" className={'chip chip--sm' + (active ? ' is-active' : '')} aria-pressed={active}
            onClick={() => onChange(key)}>
      {label}
    </button>
  );
  return (
    <div className="year-picker" role="group" aria-label="대회 연도">
      <span className="year-picker__label">{club ? '시즌' : '연도'}</span>
      <div className="chips">
        {chip(null, current ? `${seasonLabel(current)} · ${club ? '이번 시즌' : '이번 대회'}` : (club ? '이번 시즌' : '이번 대회'), year == null)}
        {past.map((y) => chip(y.year, y.label, year === y.year))}
      </div>
    </div>
  );
}

/** 지난 대회 조별리그: 조마다 순위표(다음 라운드 진출 표시) + 경기 결과 (경기 상세 링크 없음) */
function PastGroupStage({ past, fallback = false }) {
  return (
    <div className="stack">
      <p className="ko-past muted small">
        {fallback
          ? <><strong>지난 대회 · {past.title}</strong> 조별리그예요. 다음 대회 조별리그가 시작되면 여기에 실시간 순위와 경기가 보여요.</>
          : <><strong>{past.title}</strong> 조별리그 기록이에요.</>}
      </p>
      <section className="card table-wrap" aria-label="지난 대회 조별 순위">
        <table className="table">
          <thead>
            <tr><th>#</th><th className="left">팀</th><th>경기</th><th>승</th><th>무</th><th>패</th><th>득실</th><th>승점</th><th>결과</th></tr>
          </thead>
          <tbody>
            {past.groups.map((g) => [
              <tr key={`${g.name}-head`} className="group-row"><th colSpan={9} scope="colgroup" className="left">{g.name}조</th></tr>,
              ...g.table.map((r) => (
                <tr key={r.team.id}>
                  <td className="rank-num zone-cell">
                    {r.advanced && <span className="zone-bar" style={{ background: '#1DB954' }} aria-hidden="true" />}
                    {r.rank}
                  </td>
                  <td className="left"><span className="team-cell"><Emblem src={r.team.logoUrl} name={r.team.name} size={24} />{r.team.name}</span></td>
                  <td className="num">{r.played}</td>
                  <td className="num">{r.won}</td>
                  <td className="num">{r.draw}</td>
                  <td className="num">{r.lost}</td>
                  <td className="num">{r.goalsFor - r.goalsAgainst > 0 ? '+' : ''}{r.goalsFor - r.goalsAgainst}</td>
                  <td><strong className="num">{r.points}</strong></td>
                  <td>{r.advanced ? <span className="past-adv">16강</span> : <span className="muted small">탈락</span>}</td>
                </tr>
              )),
            ])}
          </tbody>
        </table>
        <p className="muted small past-note">{past.advanceNote}</p>
      </section>
      <section className="card ko" aria-label="지난 대회 조별리그 경기">
        <h2 className="h3 titled titled--blue">조별리그 경기</h2>
        <div className="group-matches">
          {past.groups.map((g) => (
            <div key={g.name} className="group-matches__group">
              <h3 className="ko__title">{g.name}조</h3>
              <div className="ko__list">
                {g.fixtures.map((f) => <MatchCard key={`${f.kickoffAt}-${f.home.id}`} f={f} />)}
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
