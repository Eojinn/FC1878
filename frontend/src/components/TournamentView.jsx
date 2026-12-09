import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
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
      <Emblem src={team.logoUrl} name={team.name} size={22} />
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

/** 토너먼트: 라운드별 열 (32강 → 16강 → … → 결승), 옆으로 밀어서 봄 */
export function KnockoutBracket({ leagueId }) {
  const { data, loading, error } = useAsync(() => api.tournament(leagueId), [leagueId]);
  const rounds = data?.knockout || [];
  return (
    <section className="card ko" aria-label="토너먼트">
      <StateBox loading={loading} error={error} empty={!rounds.length} emptyText="아직 토너먼트 경기가 없어요.">
        <div className="ko__rounds">
          {rounds.map((r) => (
            <div key={r.round} className="ko__round">
              <h3 className="ko__title">{r.round} <span className="muted small">{r.fixtures.length}경기</span></h3>
              <div className="ko__list">
                {r.fixtures.map((f) => <MatchCard key={f.id} f={f} />)}
              </div>
            </div>
          ))}
        </div>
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
