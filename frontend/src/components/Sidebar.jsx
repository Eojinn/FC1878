import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { CATEGORY_LABEL, num } from '../utils/format';
import Emblem from './Emblem';
import StateBox from './StateBox';
import PostRow from './PostRow';
import { zoneOf } from '../utils/zones';
import MemberBadge from './MemberBadge';

/** 홈 사이드바의 작은 순위표 */
export function StandingsMini({ league }) {
  const { data, error, loading } = useAsync(
    () => (league ? api.standings(league.id) : Promise.resolve([])), [league?.id]);
  return (
    <section className="card side-card" aria-label="순위">
      <div className="side-card__head">
        <h2 className="h3 titled titled--blue">{league ? `${league.name} 순위` : '리그 순위'}</h2>
        <Link to="/standings" className="more">전체 순위</Link>
      </div>
      <StateBox loading={loading} error={error} empty={!data?.length} emptyText="순위 정보가 아직 없어요.">
        <div className="mini-table">
          <div className="mini-table__row mini-table__row--head"><span>#</span><span>팀</span><span>경기</span><span>승점</span></div>
          {data?.slice(0, 6).map((s) => (
            <div className="mini-table__row" key={s.team.id}>
              <span className="rank-pill" style={{ '--zone': zoneOf(league?.externalId, s.rank)?.color }}
                    title={zoneOf(league?.externalId, s.rank)?.label}>{s.rank}</span>
              <Link to={`/teams/${s.team.id}`} className="team-cell team-cell--link"><Emblem src={s.team.logoUrl} name={s.team.name} size={22} />{s.team.name}</Link>
              <span className="muted">{s.played}</span>
              <strong className="num">{s.points}</strong>
            </div>
          ))}
        </div>
      </StateBox>
    </section>
  );
}

/** 홈 사이드바의 포인트 랭킹 TOP 5 */
export function RankingMini() {
  const { data, error, loading } = useAsync(() => api.rankings(5), []);
  return (
    <section className="card side-card" aria-label="포인트 랭킹">
      <div className="side-card__head">
        <h2 className="h3 titled titled--gold">포인트 랭킹</h2>
        <Link to="/ranking" className="more">전체 랭킹</Link>
      </div>
      <StateBox loading={loading} error={error} empty={!data?.length} emptyText="아직 랭킹이 없어요. 첫 예측에 참여해 보세요!">
        <ol className="rank-list">
          {data?.map((u) => (
            <li key={u.memberId}>
              <span className={'rank-badge' + (u.rank <= 3 ? ` is-top is-r${u.rank}` : '')}>{u.rank}</span>
              <span className="grow">{u.nickname}<MemberBadge badge={u.badge} /></span>
              <strong className="num">{num(u.point)}P</strong>
            </li>
          ))}
        </ol>
      </StateBox>
    </section>
  );
}

/** 홈 사이드바의 이번 주 인기글 */
export function PopularPosts() {
  // 이번 주 글이 없으면 전체 기간 인기글로 (fallback)
  const { data, error, loading } = useAsync(() => api.posts({ sort: 'popular', days: 7, fallback: true, size: 5 }), []);
  return (
    <section className="card side-card side-card--flush" aria-label="커뮤니티 인기글">
      <div className="side-card__head">
        <h2 className="h3 titled titled--green">이번 주 인기글</h2>
        <Link to="/community?sort=popular" className="more">더 보기</Link>
      </div>
      <StateBox loading={loading} error={error} empty={!data?.content?.length} emptyText="아직 게시글이 없어요.">
        {data?.content.map((p, i) => <PostRow key={p.id} p={p} rank={i + 1} />)}
      </StateBox>
    </section>
  );
}
