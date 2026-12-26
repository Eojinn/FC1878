import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import PasswordRules from '../components/PasswordRules';
import ResendVerificationButton from '../components/ResendVerificationButton';
import SocialLogin from '../components/SocialLogin';
import { isPasswordValid } from '../utils/password';
import { usePageTitle } from '../hooks/usePageTitle';

/** 서버 오류 중 첫 번째 입력칸 오류 메시지 (없으면 일반 메시지) */
const firstError = (err) => Object.values(err.body?.fieldErrors || {})[0] || err.message;

/** 로그인 화면 (이메일 로그인 + 소셜 로그인) */
export function LoginPage() {
  usePageTitle('로그인');
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '', rememberMe: false });
  const [params] = useSearchParams();
  const [error, setError] = useState(params.get('error') || '');

  /** 로그인 후 원래 가려던 화면(없으면 홈)으로 */
  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try { await login(form.email, form.password, form.rememberMe); navigate(location.state?.from || '/', { replace: true }); }
    catch (err) { setError(firstError(err)); }
  };

  return (
    <form className="card form auth-form" onSubmit={submit}>
      <h1 className="h1">로그인</h1>
      <SocialLogin />
      <label className="field"><span>이메일</span>
        <input type="email" required autoComplete="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
      </label>
      <label className="field"><span>비밀번호</span>
        <input type="password" required autoComplete="current-password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
      </label>
      <label className="check">
        <input type="checkbox" checked={form.rememberMe} onChange={(e) => setForm({ ...form, rememberMe: e.target.checked })} />
        <span>로그인 상태 유지</span>
      </label>
      {form.rememberMe && <p className="muted small">브라우저를 닫아도 14일 동안 로그인이 유지돼요. 공용 PC에서는 체크하지 마세요.</p>}
      {location.state?.notice && !error && <p className="notice-box" role="status">{location.state.notice}</p>}
      {error && <p className="error-text">{error}</p>}
      <button type="submit" className="btn btn--primary btn--block">로그인</button>
      <p className="muted center"><Link to="/forgot-password">비밀번호를 잊으셨나요?</Link></p>
      <p className="muted center">아직 회원이 아니신가요? <Link to="/signup">회원가입</Link></p>
    </form>
  );
}

/** 회원가입 화면 (비밀번호 규칙을 입력하는 동안 바로 보여 줌) */
export function SignupPage() {
  usePageTitle('회원가입');
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '', nickname: '' });
  const [error, setError] = useState('');

  /** 가입하고 바로 로그인 */
  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.signup(form);
      await login(form.email, form.password);
      navigate('/me', { replace: true, state: { justSignedUp: true } });
    } catch (err) { setError(firstError(err)); }
  };

  /** 입력칸 하나의 값을 바꾸는 함수를 만들어 줌 */
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  return (
    <form className="card form auth-form" onSubmit={submit}>
      <h1 className="h1">회원가입</h1>
      <SocialLogin />
      <label className="field"><span>이메일</span>
        <input type="email" required autoComplete="email" value={form.email} onChange={set('email')} />
      </label>
      <label className="field"><span>닉네임 (2~20자)</span>
        <input required minLength={2} maxLength={20} value={form.nickname} onChange={set('nickname')} />
      </label>
      <label className="field"><span>비밀번호</span>
        <input type="password" required minLength={8} maxLength={64} autoComplete="new-password"
               aria-describedby="signup-pw-rules" value={form.password} onChange={set('password')} />
      </label>
      <PasswordRules id="signup-pw-rules" password={form.password} email={form.email} nickname={form.nickname} />
      {error && <p className="error-text">{error}</p>}
      <button type="submit" className="btn btn--primary btn--block"
              disabled={!isPasswordValid(form.password, { email: form.email, nickname: form.nickname })}>가입하기</button>
      <p className="muted center">이미 계정이 있나요? <Link to="/login">로그인</Link></p>
    </form>
  );
}

/** 비밀번호를 잊었을 때: 이메일을 받아 재설정 링크를 보냄 (가입 여부와 상관없이 같은 안내) */
export function ForgotPasswordPage() {
  usePageTitle('비밀번호 찾기');
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try { setSent((await api.forgotPassword(email))?.message || '메일을 보냈어요.'); }
    catch (err) { setError(firstError(err)); }
    finally { setBusy(false); }
  };

  return (
    <form className="card form auth-form" onSubmit={submit}>
      <h1 className="h1">비밀번호 찾기</h1>
      <p className="muted">가입한 이메일을 적어 주세요. 새 비밀번호를 정할 수 있는 링크를 보내 드려요.</p>
      <label className="field"><span>이메일</span>
        <input type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
      </label>
      {sent && <p className="notice-box" role="status">{sent}</p>}
      {error && <p className="error-text">{error}</p>}
      <button type="submit" className="btn btn--primary btn--block" disabled={busy}>
        {busy ? '보내는 중…' : sent ? '메일 다시 보내기' : '재설정 메일 받기'}
      </button>
      <p className="muted small">소셜 로그인(구글 · 카카오 · 애플)으로 가입했다면 비밀번호 없이 그 버튼으로 로그인하세요.</p>
      <p className="muted center"><Link to="/login">로그인으로 돌아가기</Link></p>
    </form>
  );
}

/** 메일 링크로 들어와 새 비밀번호 정하기 (/reset-password?token=...) */
export function ResetPasswordPage() {
  usePageTitle('새 비밀번호 정하기');
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const navigate = useNavigate();
  const { user, logout } = useAuth();
  const [valid, setValid] = useState(token ? null : false);
  const [pw, setPw] = useState({ password: '', confirm: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  // 링크가 아직 쓸 수 있는지 먼저 확인 (만료된 링크면 입력칸 대신 안내)
  useEffect(() => {
    if (!token) return undefined;
    let alive = true;
    api.checkResetToken(token)
      .then((r) => { if (alive) setValid(!!r?.valid); })
      .catch(() => { if (alive) setValid(false); });
    return () => { alive = false; };
  }, [token]);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    if (pw.password !== pw.confirm) { setError('두 비밀번호가 달라요.'); return; }
    setBusy(true);
    try {
      await api.resetPassword(token, pw.password);
      // 서버에서 모든 기기를 로그아웃시켰으니 이 브라우저도 정리
      if (user) await logout();
      navigate('/login', { replace: true, state: { notice: '비밀번호를 바꿨어요. 새 비밀번호로 로그인해 주세요.' } });
    } catch (err) { setError(firstError(err)); }
    finally { setBusy(false); }
  };

  if (valid === null) return <div className="state">링크를 확인하는 중…</div>;
  if (!valid) {
    return (
      <div className="card form auth-form">
        <h1 className="h1">링크를 쓸 수 없어요</h1>
        <p className="muted">재설정 링크가 만료됐거나 이미 사용됐어요. 링크는 받은 뒤 30분 동안, 한 번만 쓸 수 있어요.</p>
        <Link to="/forgot-password" className="btn btn--primary btn--block">재설정 메일 다시 받기</Link>
      </div>
    );
  }

  const ok = isPasswordValid(pw.password, {});
  return (
    <form className="card form auth-form" onSubmit={submit}>
      <h1 className="h1">새 비밀번호 정하기</h1>
      <label className="field"><span>새 비밀번호</span>
        <input type="password" required minLength={8} maxLength={64} autoComplete="new-password"
               aria-describedby="reset-pw-rules" value={pw.password} onChange={(e) => setPw({ ...pw, password: e.target.value })} />
      </label>
      <PasswordRules id="reset-pw-rules" password={pw.password} />
      <label className="field"><span>새 비밀번호 확인</span>
        <input type="password" required autoComplete="new-password" value={pw.confirm}
               onChange={(e) => setPw({ ...pw, confirm: e.target.value })} />
      </label>
      {pw.confirm && pw.password !== pw.confirm && <p className="error-text">두 비밀번호가 달라요.</p>}
      {error && <p className="error-text">{error}</p>}
      <button type="submit" className="btn btn--primary btn--block" disabled={!ok || busy || pw.password !== pw.confirm}>
        {busy ? '바꾸는 중…' : '비밀번호 바꾸기'}
      </button>
      <p className="muted small">바꾸면 로그인돼 있던 모든 기기에서 로그아웃돼요.</p>
    </form>
  );
}

/** 메일 링크로 들어와 이메일 인증 (/verify-email?token=...) */
export function VerifyEmailPage() {
  usePageTitle('이메일 인증');
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const { user, refresh } = useAuth();
  const [state, setState] = useState(token ? 'loading' : 'error');
  const [error, setError] = useState(token ? '' : '링크에 인증 정보가 없어요.');
  const started = useRef(false);

  useEffect(() => {
    // 개발 모드에서 두 번 실행돼도 요청은 한 번만
    if (!token || started.current) return;
    started.current = true;
    api.verifyEmail(token)
      .then(() => { setState('done'); refresh(); })
      .catch((err) => { setState('error'); setError(firstError(err)); });
  }, [token, refresh]);

  if (state === 'loading') return <div className="state">이메일을 인증하는 중…</div>;
  return (
    <div className="card form auth-form">
      {state === 'done' ? (
        <>
          <h1 className="h1">이메일 인증 완료</h1>
          <p className="muted">이제 글과 댓글을 쓸 수 있어요.</p>
          <Link to={user ? '/community' : '/login'} className="btn btn--primary btn--block">
            {user ? '커뮤니티로 가기' : '로그인하기'}
          </Link>
        </>
      ) : (
        <>
          <h1 className="h1">인증하지 못했어요</h1>
          <p className="error-text">{error}</p>
          <p className="muted">{user ? '아래 버튼으로 인증 메일을 다시 받을 수 있어요.' : '로그인하면 인증 메일을 다시 받을 수 있어요.'}</p>
          {user ? <ResendVerificationButton block /> : <Link to="/login" className="btn btn--primary btn--block">로그인하기</Link>}
        </>
      )}
    </div>
  );
}
