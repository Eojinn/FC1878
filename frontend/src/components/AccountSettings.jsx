import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import PasswordRules from './PasswordRules';
import { isPasswordValid } from '../utils/password';

/** 서버 오류 중 첫 번째 입력칸 오류 메시지 (없으면 일반 메시지) */
const firstError = (err) => Object.values(err.body?.fieldErrors || {})[0] || err.message;

/** 성공/실패 메시지 한 줄 */
function Message({ msg }) {
  if (!msg) return null;
  return <p className={msg.ok ? 'ok-text' : 'error-text'} role="status">{msg.text}</p>;
}

/** 닉네임 바꾸기 폼 */
function NicknameForm() {
  const { user, setUser } = useAuth();
  const [nickname, setNickname] = useState(user.nickname);
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  /** 닉네임 저장 */
  const submit = async (e) => {
    e.preventDefault();
    setMsg(null); setBusy(true);
    try {
      setUser(await api.changeNickname(nickname));
      setMsg({ ok: true, text: '닉네임을 바꿨어요.' });
    } catch (err) {
      setMsg({ ok: false, text: firstError(err) });
    } finally { setBusy(false); }
  };

  return (
    <form className="account-block" onSubmit={submit}>
      <h3 className="h4">닉네임 변경</h3>
      <div className="inline-field">
        <label className="sr-only" htmlFor="nickname">새 닉네임</label>
        <input id="nickname" required minLength={2} maxLength={20} value={nickname}
               onChange={(e) => setNickname(e.target.value)} />
        <button type="submit" className="btn btn--primary" disabled={busy || nickname.trim() === user.nickname}>변경</button>
      </div>
      <p className="muted small">2~20자. 게시글과 랭킹에 보이는 이름이에요.</p>
      <Message msg={msg} />
    </form>
  );
}

/** 비밀번호 바꾸기 폼 (소셜 로그인만 쓰는 회원은 안내만) */
function PasswordForm() {
  const { user } = useAuth();
  const [form, setForm] = useState({ current: '', next: '', confirm: '' });
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);
  /** 입력칸 하나의 값을 바꾸는 함수를 만들어 줌 */
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  /** 비밀번호 저장 (새 비밀번호 확인이 맞아야 함) */
  const submit = async (e) => {
    e.preventDefault();
    setMsg(null);
    if (form.next !== form.confirm) { setMsg({ ok: false, text: '새 비밀번호 확인이 일치하지 않아요.' }); return; }
    setBusy(true);
    try {
      await api.changePassword(form.current, form.next);
      setForm({ current: '', next: '', confirm: '' });
      setMsg({ ok: true, text: '비밀번호를 바꿨어요. 이 기기를 뺀 다른 기기에서는 모두 로그아웃돼요.' });
    } catch (err) {
      setMsg({ ok: false, text: firstError(err) });
    } finally { setBusy(false); }
  };

  return (
    <form className="account-block" onSubmit={submit}>
      <h3 className="h4">비밀번호 변경</h3>
      <label className="field"><span>현재 비밀번호</span>
        <input type="password" required autoComplete="current-password" value={form.current} onChange={set('current')} />
      </label>
      <label className="field"><span>새 비밀번호</span>
        <input type="password" required minLength={8} maxLength={64} autoComplete="new-password"
               aria-describedby="change-pw-rules" value={form.next} onChange={set('next')} />
      </label>
      <PasswordRules id="change-pw-rules" password={form.next} email={user.email} nickname={user.nickname} />
      <label className="field"><span>새 비밀번호 확인</span>
        <input type="password" required minLength={8} maxLength={64} autoComplete="new-password" value={form.confirm} onChange={set('confirm')} />
      </label>
      <button type="submit" className="btn btn--primary align-start"
              disabled={busy || !isPasswordValid(form.next, { email: user.email, nickname: user.nickname })}>비밀번호 변경</button>
      <Message msg={msg} />
    </form>
  );
}

/** 회원 탈퇴 폼 (펼쳐서 비밀번호 또는 동의 체크 후 탈퇴) */
function WithdrawForm() {
  const { user, logout } = useAuth();
  const needPassword = user.passwordLogin;
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  const [password, setPassword] = useState('');
  const [agree, setAgree] = useState(false);
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  /** 탈퇴하고 로그아웃한 뒤 홈으로 */
  const submit = async (e) => {
    e.preventDefault();
    setMsg(null); setBusy(true);
    try {
      await api.withdraw(needPassword ? password : null);
      logout();
      navigate('/', { replace: true });
    } catch (err) {
      setMsg({ ok: false, text: firstError(err) });
      setBusy(false);
    }
  };

  if (!open) {
    return (
      <div className="account-block account-block--danger">
        <h3 className="h4">회원 탈퇴</h3>
        <p className="muted small">탈퇴하면 포인트와 랭킹이 사라지고 되돌릴 수 없어요.</p>
        <button type="button" className="btn btn--danger-ghost align-start" onClick={() => setOpen(true)}>탈퇴하기</button>
      </div>
    );
  }

  return (
    <form className="account-block account-block--danger" onSubmit={submit}>
      <h3 className="h4">회원 탈퇴</h3>
      <ul className="muted small notice-list">
        <li>포인트와 랭킹 기록이 사라지고, 다시 되돌릴 수 없어요.</li>
        <li>작성한 게시글·댓글은 지워지지 않고 작성자가 ‘탈퇴한회원’으로 표시돼요.</li>
        <li>같은 이메일로 나중에 다시 가입할 수 있어요.</li>
      </ul>
      {needPassword && (
        <label className="field"><span>비밀번호 확인</span>
          <input type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
        </label>
      )}
      <label className="check">
        <input type="checkbox" checked={agree} onChange={(e) => setAgree(e.target.checked)} />
        <span>위 내용을 확인했고 탈퇴에 동의합니다.</span>
      </label>
      <div className="row-actions">
        <button type="button" className="btn btn--ghost" onClick={() => { setOpen(false); setPassword(''); setAgree(false); setMsg(null); }}>취소</button>
        <button type="submit" className="btn btn--danger" disabled={!agree || busy}>탈퇴하기</button>
      </div>
      <Message msg={msg} />
    </form>
  );
}

/** 내 정보 화면의 계정 관리 영역 */
const PROVIDER_NAME = { google: 'Google', kakao: '카카오', apple: 'Apple' };

/** 마이페이지 계정 설정 (연결된 소셜 로그인, 닉네임, 비밀번호, 탈퇴) */
export default function AccountSettings() {
  const { user } = useAuth();
  const linked = user.socialProviders || [];
  return (
    <section className="card account" aria-labelledby="account-title">
      <h2 id="account-title" className="h3">계정 관리</h2>
      {linked.length > 0 && (
        <div className="account-block">
          <h3 className="h4">연결된 소셜 계정</h3>
          <div className="chips">{linked.map((p) => <span key={p} className="chip is-static">{PROVIDER_NAME[p] || p}</span>)}</div>
        </div>
      )}
      <NicknameForm />
      {user.passwordLogin
        ? <PasswordForm />
        : (
          <div className="account-block">
            <h3 className="h4">비밀번호</h3>
            <p className="muted small">소셜 로그인으로 가입한 계정이라 비밀번호가 없어요. 위의 소셜 계정으로 로그인해 주세요.</p>
          </div>
        )}
      <WithdrawForm />
    </section>
  );
}
