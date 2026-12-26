import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import ChatWidget from './components/ChatWidget';
import MatchNotifier from './components/MatchNotifier';
import MiniScoreboard from './components/MiniScoreboard';
import Footer from './components/Footer';
import Header from './components/Header';
import VerifyEmailBanner from './components/VerifyEmailBanner';
import LeagueMenu from './components/LeagueMenu';
import { showsLeagueMenu, statsToStandingsUrl } from './utils/leagues';
import AccountNotice from './components/AccountNotice';
import ScrollToTop from './components/ScrollToTop';
import HomePage from './pages/HomePage';

// 페이지는 들어갈 때 불러옴 (첫 화면 로딩을 가볍게: 세계 지도·전술판 코드 등은 그 페이지에서만)
const LoginPage = lazy(() => import('./pages/AuthPages').then((m) => ({ default: m.LoginPage })));
const SignupPage = lazy(() => import('./pages/AuthPages').then((m) => ({ default: m.SignupPage })));
const ForgotPasswordPage = lazy(() => import('./pages/AuthPages').then((m) => ({ default: m.ForgotPasswordPage })));
const ResetPasswordPage = lazy(() => import('./pages/AuthPages').then((m) => ({ default: m.ResetPasswordPage })));
const VerifyEmailPage = lazy(() => import('./pages/AuthPages').then((m) => ({ default: m.VerifyEmailPage })));
const CommunityPage = lazy(() => import('./pages/CommunityPage'));
const LeaguesPage = lazy(() => import('./pages/LeaguesPage'));
const ComingSoonPage = lazy(() => import('./pages/ComingSoonPage'));
const FixtureDetailPage = lazy(() => import('./pages/FixtureDetailPage'));
const FixturesPage = lazy(() => import('./pages/FixturesPage'));
const MyPage = lazy(() => import('./pages/MyPage'));
const SettingsPage = lazy(() => import('./pages/SettingsPage'));
const NewsPage = lazy(() => import('./pages/NewsPage'));
const SearchPage = lazy(() => import('./pages/SearchPage'));
const TeamPage = lazy(() => import('./pages/TeamPage'));
const PlayerPage = lazy(() => import('./pages/PlayerPage'));
const CareerPage = lazy(() => import('./pages/CareerPage'));
const OAuthCallbackPage = lazy(() => import('./pages/OAuthCallbackPage'));
const OverseasPage = lazy(() => import('./pages/OverseasPage'));
const PostDetailPage = lazy(() => import('./pages/PostDetailPage'));
const PostWritePage = lazy(() => import('./pages/PostWritePage'));
const RankingPage = lazy(() => import('./pages/RankingPage'));
const StandingsPage = lazy(() => import('./pages/StandingsPage'));
const TacticBoardPage = lazy(() => import('./pages/TacticBoardPage'));
const TransfersPage = lazy(() => import('./pages/TransfersPage'));
const DictionaryPage = lazy(() => import('./pages/DictionaryPage'));
const MyPredictionsPage = lazy(() => import('./pages/MyPredictionsPage'));
const AdminPage = lazy(() => import('./pages/AdminPage'));
const TeamBuilderPage = lazy(() => import('./pages/TeamBuilderPage'));
const TacticSharedPage = lazy(() => import('./pages/TacticSharedPage'));

/** 앱 전체 틀: 위 헤더, 가운데 주소별 화면(라우트), 아래 푸터와 챗봇 · 경기 알림 · 작은 스코어 창 */
/** 본문: 왼쪽 리그 메뉴(모든 화면 공통, 넓은 화면만) + 화면 내용 */
function AppLayout({ children }) {
  const location = useLocation();
  if (!showsLeagueMenu(location)) return children;
  const home = location.pathname === '/';
  return (
    <div className={'app-layout' + (home ? ' is-home' : '')}>
      <aside className="app-layout__left">
        <LeagueMenu />
      </aside>
      <div className="app-layout__main">{children}</div>
    </div>
  );
}

/** 예전 통계 주소(/stats?league=…&tab=…)를 순위 화면의 통계 탭 주소로 바꿔서 이동 */
function StatsRedirect() {
  const { search } = useLocation();
  return <Navigate to={statsToStandingsUrl(search)} replace />;
}

export default function App() {
  return (
    <div className="app">
      <ScrollToTop />
      <Header />
      <main className="container main">
        <AccountNotice />
        <VerifyEmailBanner />
        <AppLayout>
          <Suspense fallback={<div className="state">불러오는 중…</div>}>
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route path="/fixtures" element={<FixturesPage />} />
              <Route path="/fixtures/:id" element={<FixtureDetailPage />} />
              <Route path="/predict" element={<FixturesPage predictMode />} />
              <Route path="/predict/me" element={<MyPredictionsPage />} />
              <Route path="/standings" element={<StandingsPage />} />
              {/* 통계는 순위 화면의 "통계" 탭으로 옮김: 예전 주소는 순위로 넘김 */}
              <Route path="/stats" element={<StatsRedirect />} />
              <Route path="/leagues" element={<LeaguesPage />} />
              <Route path="/ranking" element={<RankingPage />} />
              <Route path="/community" element={<CommunityPage />} />
              <Route path="/community/write" element={<PostWritePage />} />
              <Route path="/community/:id" element={<PostDetailPage />} />
              <Route path="/community/:id/edit" element={<PostWritePage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/signup" element={<SignupPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route path="/verify-email" element={<VerifyEmailPage />} />
              <Route path="/oauth/callback" element={<OAuthCallbackPage />} />
              <Route path="/me" element={<MyPage />} />
              <Route path="/me/settings" element={<SettingsPage />} />
              <Route path="/news" element={<NewsPage />} />
              <Route path="/search" element={<SearchPage />} />
              <Route path="/teams/:id" element={<TeamPage />} />
              <Route path="/players/:id" element={<PlayerPage />} />
              <Route path="/career" element={<CareerPage />} />
              <Route path="/transfers" element={<TransfersPage />} />
              <Route path="/overseas" element={<OverseasPage />} />
              <Route path="/tacticboard" element={<TacticBoardPage />} />
              <Route path="/tactics/:code" element={<TacticSharedPage />} />
              <Route path="/dictionary" element={<DictionaryPage />} />
              <Route path="/admin" element={<AdminPage />} />
              <Route path="/teambuilder" element={<TeamBuilderPage />} />
              <Route path="*" element={<ComingSoonPage title="페이지를 찾을 수 없어요" />} />
            </Routes>
          </Suspense>
        </AppLayout>
      </main>
      <Footer />
      <ChatWidget />
      <MatchNotifier />
      <MiniScoreboard />
    </div>
  );
}
