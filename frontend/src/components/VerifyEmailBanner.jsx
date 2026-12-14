import { useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import ResendVerificationButton from './ResendVerificationButton';

/** 이메일 인증을 아직 안 한 회원에게 화면 위에 띄우는 안내 (인증해야 글 · 댓글을 쓸 수 있음) */
export default function VerifyEmailBanner() {
  const { user } = useAuth();
  const location = useLocation();
  if (!user || user.emailVerified !== false || location.pathname === '/verify-email' || location.pathname === '/me/settings') return null;
  const justSignedUp = location.state?.justSignedUp;
  return (
    <div className="verify-banner" role="status">
      <span>
        <strong>{justSignedUp ? '가입을 환영해요! ' : ''}이메일 인증이 필요해요.</strong>{' '}
        {user.email ? <><b>{user.email}</b>(으)로 보낸 메일의 링크를 눌러 주세요. </> : null}
        인증해야 글과 댓글을 쓸 수 있어요.
      </span>
      <span className="verify-banner__actions"><ResendVerificationButton /></span>
    </div>
  );
}
