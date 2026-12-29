import { useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import Emblem from '../components/Emblem';
import GearIcon from '../components/GearIcon';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { num } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';
import BadgeShop from '../components/BadgeShop';

/** 마이페이지 (내 정보 · 좋아하는 팀). 닉네임 · 비밀번호 · 탈퇴 · 알림은 설정 화면(/me/settings)에서 */
export default function MyPage() {
  usePageTitle('내 정보');
  const { user, loading, setUser } = useAuth();
  const { data: teams, loading: tLoading, error } = useAsync(() => api.teams(), []);
  const [q, setQ] = useState('');

  if (!loading && !user) return <Navigate to="/login" state={{ from: '/me' }} replace />;
  if (!user) return null;

  /** 좋아하는 팀 고르기 */
  const choose = async (teamId) => setUser(await api.setFavoriteTeam(teamId));
  const list = (teams || []).filter((t) => t.name.toLowerCase().includes(q.toLowerCase()));

  return (
    <div className="stack page-narrow">
      <div className="page-head">
        <h1 className="h1">내 정보</h1>
        <Link to="/me/settings" className="btn btn--ghost settings-btn"><GearIcon />설정</Link>
      </div>
      <section className="card my-info">
        <div><span className="muted small">닉네임</span><strong>{user.nickname}</strong></div>
        <div><span className="muted small">이메일</span>
          <span>{user.email || '(이메일 정보 없음)'}
            {user.email && (user.emailVerified
              ? <span className="badge-ok"> ✓ 인증됨</span>
              : <span className="badge-warn"> 인증 전</span>)}
          </span>
        </div>
        <div><span className="muted small">포인트</span>
          <span><strong className="num">{num(user.point)}P</strong>
            {user.walletPoint != null && user.walletPoint !== user.point && <span className="muted small"> (쓸 수 있는 {num(user.walletPoint)}P)</span>}</span>
        </div>
        <div><span className="muted small">승부예측</span>
          <span>{user.currentStreak > 0 ? `${user.currentStreak}연속 적중 중 · ` : ''}최고 {user.bestStreak ?? 0}연속
            {' '}<Link to="/predict/me" className="more">내 예측 기록</Link></span>
        </div>
        <div><span className="muted small">내 팀</span>
          <span className="team-cell">{user.favoriteTeamId
            ? <><Emblem src={user.favoriteTeamLogo} name={user.favoriteTeamName} size={24} />{user.favoriteTeamName}</>
            : '아직 선택하지 않았어요'}</span>
        </div>
      </section>

      <BadgeShop />

      <section className="card side-card">
        <div className="side-card__head">
          <h2 className="h3">좋아하는 팀 선택</h2>
          <input className="input-sm" type="search" placeholder="팀 이름 검색" aria-label="팀 이름 검색" value={q} onChange={(e) => setQ(e.target.value)} />
        </div>
        <StateBox loading={tLoading} error={error} empty={!list.length} emptyText="팀이 없어요.">
          <div className="team-grid">
            {list.map((t) => (
              <button key={t.id} type="button" aria-pressed={user.favoriteTeamId === t.id}
                      className={'team-pick' + (user.favoriteTeamId === t.id ? ' is-active' : '')} onClick={() => choose(t.id)}>
                <Emblem src={t.logoUrl} name={t.name} size={40} />
                <span>{t.name}</span>
              </button>
            ))}
          </div>
        </StateBox>
      </section>
    </div>
  );
}
