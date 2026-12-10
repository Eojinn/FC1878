import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import Emblem from '../components/Emblem';
import FixtureBoard from '../components/FixtureBoard';
import HomeHero from '../components/HomeHero';
import HomeNews from '../components/HomeNews';
import { ScorersMini } from '../components/LeadersTable';
import MyTeamHome, { FavoriteTeamPicker } from '../components/MyTeamHome';
import PredictionCard from '../components/PredictionCard';
import { PopularPosts, RankingMini, StandingsMini } from '../components/Sidebar';
import { useAsync } from '../hooks/useAsync';
import { useLeagues } from '../hooks/useLeagues';
import { EPL_IDS } from '../utils/format';
import { groupLeagues } from '../utils/leagues';

/**
 * 홈 왼쪽의 리그 메뉴: 인기 리그(유럽 5대 리그)와 주요 대회만 보여 주고,
 * 나머지는 "전체 리그 보기"를 누르면 넘어가는 전체 리그 화면(/leagues)에서 봄.
 * 누르면 그 리그 순위표. 좁은 화면에서는 분류마다 가로 목록으로 바뀜
 */
function PopularLeagues({ leagues }) {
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
                <Link to={`/standings?league=${l.id}`} className="league-menu__item">
                  <Emblem src={l.logoUrl} name={l.name} size={28} light />
                  <span className="ellipsis">{l.name}</span>
                </Link>
              </li>
            ))}
          </ul>
        </section>
      ))}
      {leagues.length === 0 && <p className="muted small">리그 데이터가 아직 없어요.</p>}
      <Link to="/leagues" className="league-menu__toggle">
        전체 리그 보기{hiddenCount > 0 && ` (+${hiddenCount})`}
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round"
             strokeLinejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6" /></svg>
      </Link>

    </nav>
  );
}

/** 내 팀이 없을 때만 보임 (내 팀이 있으면 홈 맨 위 "내 팀" 영역이 대신함) */
function FollowBanner() {
  const { user } = useAuth();
  if (user?.favoriteTeamId) return null;
  if (user) {
    return (
      <section className="follow-banner">
        <h2 className="h3">좋아하는 팀을 골라 주세요</h2>
        <p>팀을 고르면 홈 맨 위에 다음 경기, 최근 결과, 순위, 팀 소식이 나와요.</p>
        <FavoriteTeamPicker label="팀 검색해서 고르기" />
      </section>
    );
  }
  return (
    <section className="follow-banner">
      <h2 className="h3">좋아하는 팀을 팔로우하세요</h2>
      <p>로그인하고 팀을 고르면 다음 경기, 최근 결과, 순위, 팀 소식을 홈에서 바로 볼 수 있어요.</p>
      <Link to="/login" className="btn btn--light">로그인하고 팀 선택</Link>
    </section>
  );
}

/** 홈 화면 (맨 위 자동 배너, 내 팀, 오늘의 승부예측, 경기 일정, 축구 뉴스, 사이드바) */
export default function HomePage() {
  const { leagues } = useLeagues();
  const { data: featured, loading } = useAsync(() => api.featured(), []);
  const { user } = useAuth();
  const epl = leagues.find((l) => EPL_IDS.includes(l.externalId)) || leagues[0];

  return (
    <div className="stack-lg">
      {/* 맨 위: 자동으로 넘어가는 주요 소식 배너 */}
      <HomeHero leagues={leagues} featured={featured} />
      <div className="home-layout">
        <aside className="home-layout__left">
          <PopularLeagues leagues={leagues} />
        </aside>
        <div className="stack-lg home-layout__main">
        {user?.favoriteTeamId && <MyTeamHome teamId={user.favoriteTeamId} />}
        {/* 가운데: 경기 일정을 크게 / 오른쪽: 작은 승부예측 카드 → 순위 · 득점 · 랭킹 · 인기글 */}
        <div className="row row--top">
          <div className="col-main stack-lg">
            <section className="stack" aria-labelledby="fx-title">
              <div className="section-head">
                <h2 id="fx-title" className="h2 titled titled--red">경기 일정</h2>
                <Link to="/fixtures" className="more">전체 일정 보기</Link>
              </div>
              <FixtureBoard leagues={leagues} />
            </section>
            <HomeNews />
          </div>
          <aside className="col-side stack-lg">
            {featured ? <PredictionCard fixture={featured} compact /> : (
              <section className="card pick-card pick-card--compact">
                <h2 className="h3 titled titled--blue">오늘의 승부예측</h2>
                <p className="muted small">{loading ? '불러오는 중…' : '예정된 경기가 없어요.'}</p>
              </section>
            )}
            <FollowBanner />
            <StandingsMini league={epl} />
            <ScorersMini league={epl} />
            <RankingMini />
            <PopularPosts />
          </aside>
        </div>
        </div>
      </div>
    </div>
  );
}
