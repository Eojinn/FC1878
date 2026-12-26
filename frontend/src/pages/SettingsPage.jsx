import { useEffect } from 'react';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import AccountSettings from '../components/AccountSettings';
import AlertSettings from '../components/AlertSettings';
import ResendVerificationButton from '../components/ResendVerificationButton';
import { usePageTitle } from '../hooks/usePageTitle';

const SECTIONS = [
  { id: 'account', label: '계정' },
  { id: 'alerts', label: '경기 알림' },
];

/** 설정 화면 (/me/settings): 이메일 인증 상태, 닉네임 · 비밀번호 변경, 탈퇴, 경기 알림 */
export default function SettingsPage() {
  usePageTitle('설정');
  const { user, loading } = useAuth();
  const location = useLocation();

  // /me/settings#alerts 처럼 들어오면 그 칸으로 스크롤
  useEffect(() => {
    const id = location.hash.replace('#', '');
    if (!id || !user) return undefined;
    // 화면이 다 그려진 뒤에 스크롤 (바로 하면 위치가 어긋날 수 있음)
    const t = setTimeout(() => document.getElementById(id)?.scrollIntoView({ block: 'start' }), 50);
    return () => clearTimeout(t);
  }, [location.hash, user]);

  if (!loading && !user) return <Navigate to="/login" state={{ from: '/me/settings' }} replace />;
  if (!user) return null;

  return (
    <div className="stack page-narrow">
      <div className="page-head">
        <div>
          <Link to="/me" className="back-link">← 내 정보</Link>
          <h1 className="h1">설정</h1>
        </div>
        <nav className="chips" aria-label="설정 목차">
          {SECTIONS.map((s) => <a key={s.id} href={`#${s.id}`} className="chip">{s.label}</a>)}
        </nav>
      </div>

      <section className="card side-card settings-email" id="account" aria-labelledby="email-title">
        <h2 id="email-title" className="h3">이메일</h2>
        <div className="settings-email__row">
          <span>{user.email || '(이메일 정보 없음)'}</span>
          {user.email && (user.emailVerified
            ? <span className="badge-ok">✓ 인증됨</span>
            : <span className="badge-warn">인증 전</span>)}
        </div>
        {user.email && !user.emailVerified && (
          <div className="settings-email__row">
            <span className="muted small">받은 메일의 링크를 누르면 인증이 끝나요. 인증해야 글과 댓글을 쓸 수 있어요.</span>
            <ResendVerificationButton />
          </div>
        )}
      </section>

      <AccountSettings />

      <AlertSettings />
    </div>
  );
}
