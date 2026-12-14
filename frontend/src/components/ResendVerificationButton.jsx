import { useEffect, useState } from 'react';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';

const WAIT = 60; // 서버도 같은 계정에 60초에 한 번만 보냄

/** 인증 메일 다시 보내기 버튼 (보낸 뒤 60초는 다시 못 누름) */
export default function ResendVerificationButton({ block = false }) {
  const { refresh } = useAuth();
  const [left, setLeft] = useState(0);
  const [msg, setMsg] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (left <= 0) return undefined;
    const t = setTimeout(() => setLeft((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [left]);

  const send = async () => {
    setBusy(true);
    setMsg('');
    try {
      const r = await api.resendVerification();
      if (r?.sent === false) { setMsg('이미 인증을 마쳤어요.'); refresh(); return; }
      setMsg('인증 메일을 보냈어요. 메일함(스팸함 포함)을 확인해 주세요.');
      setLeft(WAIT);
    } catch (err) {
      setMsg(err.message);
      const sec = Number(/(\d+)초/.exec(err.message || '')?.[1]);
      if (sec > 0) setLeft(sec);
    } finally { setBusy(false); }
  };

  return (
    <>
      <button type="button" className={'btn btn--sm' + (block ? ' btn--block' : '')} onClick={send} disabled={busy || left > 0}>
        {busy ? '보내는 중…' : left > 0 ? `다시 보내기 (${left}초)` : '인증 메일 다시 보내기'}
      </button>
      {msg && <span className="muted small" role="status">{msg}</span>}
    </>
  );
}
