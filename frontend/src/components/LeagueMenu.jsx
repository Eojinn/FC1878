import { Link, useLocation } from 'react-router-dom';
import { useLeagues } from '../hooks/useLeagues';
import { groupLeagues } from '../utils/leagues';
import Emblem from './Emblem';

/**
 * 왼쪽 리그 메뉴 (모든 화면 공통): 인기 리그(유럽 5대 리그)와 주요 대회만 보여 주고,
 * 나머지는 "전체 리그 보기"(/leagues)에서 봄. 누르면 그 리그 순위 화면(순위 화면에 있으면 보던 탭 그대로), 지금 보고 있는 리그는 강조.
 * 좁은 화면에서는 분류마다 가로 목록으로 바뀜 (홈에서만 보임)
 */
/** 순위 화면에서 리그만 바꾸는 주소 (보고 있던 탭 · 통계 종류 · 포지션은 그대로, 대회 단계 · 지난 대회 연도는 뺌) */
function standingsLink(search, leagueId) {
  const q = new URLSearchParams(search);
  q.set('league', leagueId);
  q.delete('year');
  q.delete('stage');
  return `/standings?${q}`;
}

export default function LeagueMenu() {
  const { leagues } = useLeagues();
  const location = useLocation();
  // 순위 · 통계 화면에서 보고 있는 리그 (없으면 첫 리그가 기본)
  const onStandings = location.pathname === '/standings';
  const currentId = onStandings
    ? Number(new URLSearchParams(location.search).get('league')) || leagues[0]?.id
    : null;
  const groups = groupLeagues(leagues);
  const hiddenCount = groups.filter((g) => !g.main).reduce((n, g) => n + g.leagues.length, 0);
  const visible = groups.filter((g) => g.main);
  return (
    <nav className="card league-menu" aria-label="리그 메뉴">
      {visible.map((g) => (
        <section key={g.key} className="league-menu__group" aria-labelledby={`lg-${g.key}`}>
          <h2 id={`lg-${g.key}`} className={`h3 titled titled--${g.tone}`}>{g.title}</h2>
          <ul className="league-menu__list">
            {g.leagues.map((l) => (
              <li key={l.id}>
                <Link to={onStandings ? standingsLink(location.search, l.id) : `/standings?league=${l.id}`} aria-current={l.id === currentId ? 'page' : undefined}
                      className={'league-menu__item' + (l.id === currentId ? ' is-active' : '')}>
                  <Emblem src={l.logoUrl} name={l.name} size={28} light />
                  <span className="ellipsis">{l.name}</span>
                </Link>
              </li>
            ))}
          </ul>
        </section>
      ))}
      {leagues.length === 0 && <p className="muted small">리그 데이터가 아직 없어요.</p>}
      <Link to="/leagues" className={'league-menu__toggle' + (location.pathname === '/leagues' ? ' is-active' : '')}>
        전체 리그 보기{hiddenCount > 0 && ` (+${hiddenCount})`}
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round"
             strokeLinejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>
      </Link>
    </nav>
  );
}
