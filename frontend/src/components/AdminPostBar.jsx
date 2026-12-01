import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';

/* 글 상세의 관리자 도구: 가리기 / 가림 해제 / 삭제 (관리자에게만 보임) */

export default function AdminPostBar({ post, onChange, onDeleted }) {
  const [busy, setBusy] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [msg, setMsg] = useState('');

  const run = async (fn, done) => {
    if (busy) return;
    setBusy(true); setMsg('');
    try { done(await fn(post.id)); } catch (e) { setMsg(e.message); } finally { setBusy(false); }
  };

  return (
    <div className="admin-post-bar" role="group" aria-label="관리자 도구">
      <span className="admin-post-bar__label">관리자</span>
      {post.blinded ? (
        <button type="button" className="btn btn--sm btn--ghost" disabled={busy}
                onClick={() => run(api.adminKeep, (r) => { onChange({ blinded: r.blinded }); setMsg('가림을 풀었어요. 지금까지 신고는 처리한 것으로 했어요.'); })}>
          가림 해제
        </button>
      ) : (
        <button type="button" className="btn btn--sm btn--ghost" disabled={busy}
                onClick={() => run(api.adminBlind, (r) => { onChange({ blinded: r.blinded }); setMsg('이 글을 가렸어요. 글쓴이와 관리자만 볼 수 있어요.'); })}>
          가리기
        </button>
      )}
      {confirmDelete ? (
        <>
          <button type="button" className="btn btn--sm btn--danger" disabled={busy}
                  onClick={() => run(api.adminDeletePost, onDeleted)}>정말 삭제</button>
          <button type="button" className="btn btn--sm btn--ghost" onClick={() => setConfirmDelete(false)}>취소</button>
        </>
      ) : (
        <button type="button" className="btn btn--sm btn--ghost admin-danger" onClick={() => setConfirmDelete(true)}>삭제</button>
      )}
      <span className="grow" />
      <Link to="/admin?tab=reports&status=ALL" className="more">신고 관리</Link>
      {msg && <p className="muted small admin-post-bar__msg" role="status">{msg}</p>}
    </div>
  );
}
