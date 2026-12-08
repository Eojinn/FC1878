import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import Emblem from '../components/Emblem';
import FixtureBoard from '../components/FixtureBoard';
import { ScorersMini } from '../components/LeadersTable';
import MyTeamHome, { FavoriteTeamPicker } from '../components/MyTeamHome';
import PredictionCard from '../components/PredictionCard';
import { PopularPosts, RankingMini, StandingsMini } from '../components/Sidebar';
import { useAsync } from '../hooks/useAsync';
import { useLeagues } from '../hooks/useLeagues';
import { EPL_IDS } from '../utils/format';

/** 홈 왼쪽의 인기 리그 메뉴 (누르면 그 리그 순위표). 좁은 화면에서는 위쪽 가로 목록으로 바뀜 */
function PopularLeagues({ leagues }) {
  return (
    <nav className="card league-menu" aria-labelledby="lg-title">
      <h2 id="lg-title" className="h3 titled titled--purple">인기 리그</h2>
      <ul className="league-menu__list">
        {leagues.map((l) => (
          <li key={l.id}>
            <Link to={`/standings?league=${l.id}`} className="league-menu__item">
              <Emblem src={l.logoUrl} name={l.name} size={28} light />
              <span className="ellipsis">{l.name}</span>
            </Link>
          </li>
        ))}
      </ul>
      {leagues.length === 0 && <p className="muted small">리그 데이터가 아직 없어요.</p>}
      <Link to="/standings" className="more league-menu__more">전체 순위 보기</Link>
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

/** 홈 화면 (내 팀, 오늘의 승부예측, 경기 일정, 사이드바) */
export default function HomePage() {
  const { leagues } = useLeagues();
  const { data: featured, loading } = useAsync(() => api.featured(), []);
  const { user } = useAuth();
  const epl = leagues.find((l) => EPL_IDS.includes(l.externalId)) || leagues[0];

  return (
    <div className="home-layout">
      <aside className="home-layout__left">
        <PopularLeagues leagues={leagues} />
      </aside>
      <div className="stack-lg home-layout__main">
      {user?.favoriteTeamId && <MyTeamHome teamId={user.favoriteTeamId} />}
      <div className="row">
        <div className="col-main">
          {featured ? <PredictionCard fixture={featured} /> : (
            <section className="card pick-card pick-card--large">
              <h2 className="h2">오늘의 승부예측</h2>
              <p className="muted">{loading ? '불러오는 중…' : '예정된 경기가 없어요.'}</p>
            </section>
          )}
        </div>
        {/* 내 팀이 있으면 팔로우 안내가 없어서 승부예측 카드가 넓게 보임 */}
        {!user?.favoriteTeamId && (
          <div className="col-side stack-lg">
            <FollowBanner />
          </div>
        )}
      </div>

      <div className="row row--top">
        <section className="col-main stack" aria-labelledby="fx-title">
          <div className="section-head">
            <h2 id="fx-title" className="h2 titled titled--red">경기 일정</h2>
            <Link to="/fixtures" className="more">전체 일정 보기</Link>
          </div>
          <FixtureBoard leagues={leagues} />
        </section>
        <aside className="col-side stack-lg">
          <StandingsMini league={epl} />
          <ScorersMini league={epl} />
          <RankingMini />
          <PopularPosts />
        </aside>
      </div>
      </div>
    </div>
  );
}
