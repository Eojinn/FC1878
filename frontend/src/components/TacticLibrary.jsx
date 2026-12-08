import { useEffect, useId, useState } from 'react';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { relativeTime } from '../utils/format';
import { copyText, shareUrl } from '../utils/tacticStorage';

/*
 * 전술판 저장 · 내 전술판 창
 * - 저장: 제목을 정해 새로 저장, 지금 판이 내 저장본이면 덮어쓰기도
 * - 내 전술판: 열기 · 공유 링크 복사 · 삭제 (최대 30개)
 */

/** 전술판 저장 / 불러오기 창 (내 전술판 목록, 공유 링크 복사, 삭제) */
export default function TacticLibrary({ mode: initialMode, board, saved, defaultTitle, onClose, onSaved, onOpen }) {
  const [mode, setMode] = useState(initialMode);
  const [title, setTitle] = useState(saved?.title || defaultTitle || '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(null);
  const titleId = useId();
  const list = useAsync(() => (mode === 'list' ? api.myTactics() : Promise.resolve(null)), [mode]);

  useEffect(() => {
    const onKey = (e) => { if (e.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  /** 전술판 저장 (asNew: 새로 저장, 아니면 열어 둔 판 덮어쓰기) */
  const save = async (asNew) => {
    const t = title.trim();
    if (!t) { setError('제목을 적어 주세요.'); return; }
    setBusy(true); setError('');
    try {
      const r = !asNew && saved?.id
        ? await api.updateTactic(saved.id, t, board).catch((e) => (e.status === 404 ? api.saveTactic(t, board) : Promise.reject(e)))
        : await api.saveTactic(t, board);
      onSaved({ id: r.id, title: r.title, shareCode: r.shareCode });
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  };

  /** 저장한 전술판 열기 */
  const open = async (item) => {
    setBusy(true); setError('');
    try {
      const d = await api.sharedTactic(item.shareCode);
      onOpen(JSON.parse(d.data), { id: d.id, title: d.title, shareCode: d.shareCode });
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  };

  /** 저장한 전술판 지우기 (확인 후) */
  const remove = async (item) => {
    if (!window.confirm(`'${item.title}' 전술판을 지울까요? 이 판을 붙인 게시글에서도 더 이상 보이지 않아요.`)) return;
    try {
      await api.deleteTactic(item.id);
      list.setData((rows) => rows.filter((r) => r.id !== item.id));
      if (saved?.id === item.id) onSaved(null, true);
    } catch (e) {
      setError(e.message);
    }
  };

  /** 공유 링크 복사 (잠깐 "복사됨" 표시) */
  const copy = async (item) => {
    await copyText(shareUrl(item.shareCode));
    setCopied(item.id);
    setTimeout(() => setCopied(null), 1500);
  };

  return (
    <div className="modal-backdrop" role="presentation" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className="modal tactic-library" role="dialog" aria-modal="true" aria-labelledby={titleId}>
        <div className="tb-tabs" role="tablist">
          <button type="button" role="tab" aria-selected={mode === 'save'} className={'tb-tab' + (mode === 'save' ? ' is-active' : '')}
                  onClick={() => setMode('save')}>저장</button>
          <button type="button" role="tab" aria-selected={mode === 'list'} className={'tb-tab' + (mode === 'list' ? ' is-active' : '')}
                  onClick={() => setMode('list')}>내 전술판</button>
        </div>

        {mode === 'save' ? (
          <form className="stack" onSubmit={(e) => { e.preventDefault(); save(!saved?.id); }}>
            <h2 id={titleId} className="h3">전술판 저장</h2>
            <label className="field">
              <span>제목</span>
              <input value={title} maxLength={100} autoFocus onChange={(e) => setTitle(e.target.value)} placeholder="예: 북런던 더비 대비 4-3-3" />
            </label>
            <p className="muted small">저장하면 공유 링크가 생겨요. 링크를 받은 사람은 로그인 없이 볼 수 있고, 자기 전술판으로 가져갈 수 있어요.</p>
            {error && <p className="error-text" role="alert">{error}</p>}
            <div className="modal__actions">
              <button type="button" className="btn btn--ghost" onClick={onClose}>취소</button>
              {saved?.id && <button type="button" className="btn btn--ghost" disabled={busy} onClick={() => save(true)}>새로 저장</button>}
              <button type="submit" className="btn btn--primary" disabled={busy}>
                {busy ? '저장하는 중…' : saved?.id ? `'${saved.title}'에 덮어쓰기` : '저장'}
              </button>
            </div>
          </form>
        ) : (
          <div className="stack">
            <h2 id={titleId} className="h3">내 전술판 <span className="muted small">{list.data ? `${list.data.length} / 30` : ''}</span></h2>
            {list.loading && <p className="muted">불러오는 중…</p>}
            {list.data?.length === 0 && <p className="muted">아직 저장한 전술판이 없어요.</p>}
            {list.data?.length > 0 && (
              <ul className="tactic-list">
                {list.data.map((it) => (
                  <li key={it.id} className={saved?.id === it.id ? 'is-current' : ''}>
                    <div className="tactic-list__main">
                      <strong>{it.title}</strong>
                      <span className="muted small">{it.summary} · {relativeTime(it.updatedAt)}{saved?.id === it.id ? ' · 지금 판' : ''}</span>
                    </div>
                    <div className="tactic-list__actions">
                      <button type="button" className="btn btn--primary btn--sm" disabled={busy} onClick={() => open(it)}>열기</button>
                      <button type="button" className="btn btn--ghost btn--sm" onClick={() => copy(it)}>{copied === it.id ? '복사됨' : '링크'}</button>
                      <button type="button" className="btn btn--ghost btn--sm" onClick={() => remove(it)}>삭제</button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
            {(error || list.error) && <p className="error-text" role="alert">{error || list.error?.message}</p>}
            <div className="modal__actions">
              <button type="button" className="btn btn--ghost" onClick={onClose}>닫기</button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
