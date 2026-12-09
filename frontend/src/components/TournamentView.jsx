import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { buildBracket, championOf, THIRD_PLACE } from '../utils/bracket';
import { kickoffLabel } from '../utils/format';
import Emblem from './Emblem';
import StateBox from './StateBox';

/** 조별리그 / 토너먼트를 나눠 보여 주는 대회 (월드컵 · 유로 · 챔피언스리그, football-data.org 대회 ID) */
export const TOURNAMENT_LEAGUES = [2000, 2018, 2001];

/** 조별리그 탭 이름 (챔스는 리그 페이즈) */
export const groupStageLabel = (externalId) => (externalId === 2001 ? '리그 페이즈' : '조별리그');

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
  return (
    <Link to={`/fixtures/${f.id}`} className={'ko-match' + (f.status === 'LIVE' ? ' is-live' : '')}>
      <span className="ko-match__time">
        {f.status === 'LIVE' ? <><span className="tag tag--live">LIVE</span> {f.elapsed ?? ''}′</> : kickoffLabel(f.kickoffAt)}
      </span>
      {side(f.home, f.homeScore, 'home')}
      {side(f.away, f.awayScore, 'away')}
      {f.homePenalty != null && <span className="ko-match__pen muted small">승부차기 {f.homePenalty}-{f.awayPenalty}</span>}
    </Link>
  );
}

/** 조별리그 · 토너먼트 탭 */
export function StageTabs({ externalId, stage, onChange }) {
  return (
    <div className="tb-tabs stage-tabs" role="tablist" aria-label="경기 단계">
      {[['group', groupStageLabel(externalId)], ['knockout', '토너먼트']].map(([key, label]) => (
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
      <Emblem src={team.logoUrl} name={team.name} size={20} />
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
  const labels = [tie.legs.length > 1 && (tie.status === 'upcoming' ? '1 · 2차전' : '합계'), tie.pens && '승부차기'].filter(Boolean);
  // 끝난 경기는 날짜를 툴팁으로만 (칸을 낮게 해서 대진표가 한 화면에 들어오도록)
  const showMeta = live || tie.status === 'upcoming' || labels.length > 0;
  return (
    <Link to={`/fixtures/${f.id}`} title={kickoffLabel(tie.kickoffAt)}
          className={'tie' + (live ? ' is-live' : '') + (tie.status === 'upcoming' ? ' is-upcoming' : '')}>
      {showMeta && (
        <span className="tie__meta">
          {live && <><span className="tie__live">LIVE</span>{f.elapsed != null && `${f.elapsed}′`}</>}
          {tie.status === 'upcoming' && kickoffLabel(tie.kickoffAt)}
          {labels.length > 0 && <span className="tie__agg-label">{labels.join(' · ')}</span>}
        </span>
      )}
      {tie.teams.map((t, i) => <TieTeam key={t.id} tie={tie} team={t} index={i} />)}
    </Link>
  );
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
      <Emblem src={team.logoUrl} name={team.name} size={26} />
      <strong>{team.name}</strong>
    </div>
  );
}

/**
 * 토너먼트 대진표: 라운드마다 한 열, 다음 라운드에서 만나는 맞대결끼리 선으로 이어 줌.
 * 1 · 2차전은 한 칸으로 묶어 합계, 승부차기는 괄호. 3·4위전은 대진표 아래에 따로
 */
export function KnockoutBracket({ leagueId }) {
  const { data, loading, error } = useAsync(() => api.tournament(leagueId), [leagueId]);
  const { columns, third } = buildBracket(data?.knockout);
  const champion = championOf(columns);
  return (
    <section className="card ko" aria-label="토너먼트">
      <StateBox loading={loading} error={error} empty={!columns.length && !third.length} emptyText="아직 토너먼트 경기가 없어요.">
        {champion && <Champion team={champion} />}
        <div className="bracket">
          {columns.map((c, ci) => {
            const linkedIn = ci > 0 && columns[ci - 1].linked;
            // 다음 라운드로 이어지는 열은 두 칸씩 묶어서 오른쪽에 ㄷ자 선
            const groups = c.linked
              ? Array.from({ length: c.ties.length / 2 }, (_, i) => c.ties.slice(i * 2, i * 2 + 2))
              : c.ties.map((t) => [t]);
            return (
              <div key={c.round} className={'bracket__col' + (c.linked ? ' is-out' : '') + (linkedIn ? ' is-in' : '') + (c.round === '결승' ? ' is-final' : '')}>
                <h3 className="bracket__head">{c.round}</h3>
                <div className="bracket__body">
                  {groups.map((g) => (
                    <div key={g.map((t) => t.key).join('|')} className={'bracket__pair' + (g.length === 2 ? ' is-pair' : '')}>
                      {g.map((t) => (
                        <div key={t.key} className="bracket__slot"><TieCard tie={t} /></div>
                      ))}
                    </div>
                  ))}
                </div>
                {/* 3·4위전은 결승 열 아래쪽 빈 자리에 */}
                {ci === columns.length - 1 && third.length > 0 && <ThirdPlace ties={third} />}
              </div>
            );
          })}
        </div>
        {third.length > 0 && !columns.length && (
          <ThirdPlace ties={third} />
        )}
      </StateBox>
    </section>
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
