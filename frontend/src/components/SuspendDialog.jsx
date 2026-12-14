import { useEffect, useId, useRef, useState } from 'react';
import { api } from '../api/api';

/* 관리자: 회원 이용 정지 창 (기간 + 사유). 정지하면 그 회원은 바로 로그아웃되고, 로그인할 때 사유 · 기한을 보게 됨 */

const PERIODS = [
  { days: 1, label: '1일' },
  { days: 3, label: '3일' },
  { days: 7, label: '7일' },
  { days: 30, label: '30일' },
  { days: null, label: '영구' },
];

const QUICK_REASONS = ['광고 · 도배', '욕설 · 비하', '음란물', '불법 정보', '개인정보 노출', '신고 누적'];

/** 이용 정지 창 */
export default function SuspendDialog({ member, onClose, onDone }) {
  const [period, setPeriod] = useState(7);
  const [reason, setReason] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const titleId = useId();
  const boxRef = useRef(null);

  // Esc 로 닫기, 열리면 창 안으로 포커스
  useEffect(() => {
    boxRef.current?.querySelector('input')?.focus();
    const onKey = (e) => { if (e.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const canSend = reason.trim() && !sending;

  /** 정지하기 */
  const submit = async (e) => {
    e.preventDefault();
    if (!canSend) return;
    setSending(true); setError('');
    try {
      onDone(await api.adminSuspend(member.id, period, reason.trim()));
    } catch (err) {
      setError(err.message);
      setSending(false);
    }
  };

  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <form className="modal report-dialog" role="dialog" aria-modal="true" aria-labelledby={titleId} ref={boxRef} onSubmit={submit}>
        <h2 id={titleId} className="h3">{member.nickname} 님 이용 정지</h2>
        <p className="muted small">정지하면 바로 모든 기기에서 로그아웃되고, 기한까지 로그인할 수 없어요. 로그인하려고 하면 사유와 기한이 보여요.</p>
        <fieldset className="suspend-periods">
          <legend className="h4">기간</legend>
          {PERIODS.map((p) => (
            <label key={p.label} className={'chip chip--sm' + (period === p.days ? ' is-active' : '')}>
              <input type="radio" name="period" className="sr-only" checked={period === p.days} onChange={() => setPeriod(p.days)} />
              {p.label}
            </label>
          ))}
        </fieldset>
        <label className="field">
          <span>사유 <strong className="req">(필수)</strong></span>
          <input maxLength={200} value={reason} onChange={(e) => setReason(e.target.value)} placeholder="본인에게 보여 줄 정지 사유" />
        </label>
        <div className="chips">
          {QUICK_REASONS.map((r) => (
            <button key={r} type="button" className="chip chip--sm" onClick={() => setReason(r)}>{r}</button>
          ))}
        </div>
        {error && <p className="error-text" role="alert">{error}</p>}
        <div className="modal__actions">
          <button type="button" className="btn btn--ghost" onClick={onClose}>취소</button>
          <button type="submit" className="btn btn--danger" disabled={!canSend}>
            {sending ? '정지하는 중…' : period ? `${period}일 정지` : '영구 정지'}
          </button>
        </div>
      </form>
    </div>
  );
}
