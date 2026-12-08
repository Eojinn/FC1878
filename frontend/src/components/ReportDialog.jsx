import { useEffect, useId, useRef, useState } from 'react';
import { api } from '../api/api';

/* 게시글 신고 창: 사유 고르기 (기타는 내용 필수) → 신고. 한 글에 한 번만 */

export const REPORT_REASONS = [
  { key: 'SPAM', label: '광고 · 도배', hint: '홍보 링크, 같은 글 반복' },
  { key: 'ABUSE', label: '욕설 · 비하', hint: '특정 선수 · 팬 · 지역 비하' },
  { key: 'ADULT', label: '음란물', hint: '' },
  { key: 'ILLEGAL', label: '불법 정보', hint: '불법 중계 · 도박 사이트 등' },
  { key: 'PRIVACY', label: '개인정보 노출', hint: '연락처 · 주소 · 실명 공개' },
  { key: 'ETC', label: '기타', hint: '내용을 적어 주세요' },
];

/** 게시글 신고 창 (사유 고르기 + 자세한 내용) */
export default function ReportDialog({ postId, onClose, onDone }) {
  const [reason, setReason] = useState('');
  const [detail, setDetail] = useState('');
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

  const needDetail = reason === 'ETC';
  const canSend = reason && (!needDetail || detail.trim()) && !sending;

  /** 신고 보내기 */
  const submit = async (e) => {
    e.preventDefault();
    if (!canSend) return;
    setSending(true); setError('');
    try {
      onDone(await api.reportPost(postId, reason, detail.trim() || null));
    } catch (err) {
      setError(err.message);
      setSending(false);
    }
  };

  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <form className="modal report-dialog" role="dialog" aria-modal="true" aria-labelledby={titleId} ref={boxRef} onSubmit={submit}>
        <h2 id={titleId} className="h3">게시글 신고</h2>
        <p className="muted small">신고는 한 글에 한 번만 할 수 있어요. 신고가 여러 건 쌓이면 글이 자동으로 가려져요.</p>
        <fieldset className="report-reasons">
          <legend className="sr-only">신고 사유</legend>
          {REPORT_REASONS.map((r) => (
            <label key={r.key} className={'report-reason' + (reason === r.key ? ' is-on' : '')}>
              <input type="radio" name="reason" value={r.key} checked={reason === r.key} onChange={() => setReason(r.key)} />
              <span>{r.label}</span>
              {r.hint && <small className="muted">{r.hint}</small>}
            </label>
          ))}
        </fieldset>
        <label className="field">
          <span>내용 {needDetail ? <strong className="req">(필수)</strong> : <span className="muted">(선택)</span>}</span>
          <textarea rows={3} maxLength={300} value={detail} onChange={(e) => setDetail(e.target.value)}
                    placeholder="어떤 점이 문제인지 적어 주시면 확인에 도움이 돼요" />
          <small className="muted right">{detail.length} / 300</small>
        </label>
        {error && <p className="error-text" role="alert">{error}</p>}
        <div className="modal__actions">
          <button type="button" className="btn btn--ghost" onClick={onClose}>취소</button>
          <button type="submit" className="btn btn--danger" disabled={!canSend}>{sending ? '신고하는 중…' : '신고하기'}</button>
        </div>
      </form>
    </div>
  );
}
