import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import ImageGallery from '../components/ImageGallery';
import AdminPostBar from '../components/AdminPostBar';
import TacticEmbed from '../components/TacticEmbed';
import ReportDialog from '../components/ReportDialog';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { CATEGORY_LABEL, num, relativeTime } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';
import MemberBadge from '../components/MemberBadge';

/** 좋아요 버튼: 누르면 바로 바뀌고(낙관적 갱신), 서버 결과로 숫자를 맞춤 */
function LikeButton({ post, onChange }) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const mine = user?.id === post.authorId;

  /** 좋아요 누르기 / 취소 (로그인 필요, 내 글은 불가). 화면을 먼저 바꾸고 실패하면 되돌림 */
  const toggle = async () => {
    if (!user) { navigate('/login', { state: { from: location.pathname } }); return; }
    if (mine || busy) return;
    const next = !post.liked;
    setBusy(true); setError('');
    onChange({ liked: next, likeCount: Math.max(0, post.likeCount + (next ? 1 : -1)) });
    try {
      const r = next ? await api.likePost(post.id) : await api.unlikePost(post.id);
      onChange({ liked: r.liked, likeCount: r.likeCount });
    } catch (e) {
      onChange({ liked: post.liked, likeCount: post.likeCount }); // 되돌리기
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="like-wrap">
      <button type="button" className={'like-btn' + (post.liked ? ' is-on' : '')} aria-pressed={post.liked}
              disabled={mine} title={mine ? '내 글에는 좋아요를 누를 수 없어요' : post.liked ? '좋아요 취소' : '좋아요'}
              onClick={toggle}>
        <span className="like-btn__heart" aria-hidden="true">{post.liked ? '♥' : '♡'}</span>
        좋아요 <strong className="num">{num(post.likeCount)}</strong>
      </button>
      {!user && <span className="muted small">로그인하면 좋아요를 누를 수 있어요</span>}
      {error && <span className="error-text small">{error}</span>}
    </div>
  );
}

/** 게시글 상세 (본문, 이미지, 태그, 전술판, 좋아요, 신고, 댓글) */
export default function PostDetailPage() {
  const { id } = useParams();
  const { user, loading: authLoading } = useAuth();
  const navigate = useNavigate();
  // 로그인 확인이 끝난 뒤 한 번만 불러옴 (그래야 '내가 좋아요 눌렀는지'가 맞고 조회수도 한 번만 오름)
  const { data: post, loading, error, setData: setPost } = useAsync(
    () => (authLoading ? new Promise(() => {}) : api.post(id)), [id, authLoading]);
  usePageTitle(post?.title ?? '커뮤니티');
  const comments = useAsync(() => api.comments(id), [id]);
  const [text, setText] = useState('');
  const [msg, setMsg] = useState('');
  const [reporting, setReporting] = useState(false);
  const [reportMsg, setReportMsg] = useState('');

  /** 글 삭제 (확인 후) */
  const remove = async () => {
    if (!window.confirm('게시글을 삭제할까요?')) return;
    await api.deletePost(id);
    navigate('/community');
  };

  /** 댓글 쓰기 */
  const addComment = async (e) => {
    e.preventDefault();
    if (!text.trim()) return;
    try { await api.createComment(id, text.trim()); setText(''); comments.reload(); }
    catch (err) { setMsg(err.message); }
  };

  /** 댓글 지우기 */
  const removeComment = async (cid) => { await api.deleteComment(cid); comments.reload(); };

  return (
    <div className="stack page-narrow">
      <Link to="/community" className="more">← 목록으로</Link>
      <StateBox loading={loading} error={error}>
        {post && (
          <article className="card post">
            {post.blinded && (
              <p className="blind-banner" role="status">
                신고가 쌓이거나 관리자가 가려서 이 글은 <strong>다른 사람에게 보이지 않아요</strong>. 글쓴이와 관리자만 볼 수 있어요.
              </p>
            )}
            <span className={`cat cat--${post.category}`}>{CATEGORY_LABEL[post.category]}</span>
            <h1 className="h1">{post.title}</h1>
            <p className="muted small">{post.authorNickname}<MemberBadge badge={post.authorBadge} /> · 조회 {num(post.viewCount)} · 좋아요 {num(post.likeCount)} · {relativeTime(post.createdAt)}</p>
            {post.tags?.length > 0 && (
              <div className="post-tags" aria-label="태그">
                {post.tags.map((t) => (
                  <Link key={`${t.type}-${t.id}`} to={t.link} className={'tag-chip tag-chip--' + t.type.toLowerCase() + ' is-link'}>
                    <span className="tag-chip__kind">{t.type === 'TEAM' ? '팀' : '선수'}</span>{t.name}
                  </Link>
                ))}
              </div>
            )}
            <div className="post__body">{post.content}</div>
            {post.tacticCode && <TacticEmbed code={post.tacticCode} />}
            <ImageGallery images={post.images} />
            <LikeButton post={post} onChange={(patch) => setPost((p) => ({ ...p, ...patch }))} />
            {user?.id === post.authorId ? (
              <div className="post__actions">
                <Link to={`/community/${id}/edit`} className="btn btn--ghost">수정</Link>
                <button type="button" className="btn btn--ghost" onClick={remove}>삭제</button>
              </div>
            ) : user && (
              <div className="post__actions">
                <button type="button" className="report-btn" disabled={post.reported}
                        onClick={() => { setReportMsg(''); setReporting(true); }}>
                  {post.reported ? '신고함' : '신고'}
                </button>
              </div>
            )}
            {reportMsg && <p className="muted small right" role="status">{reportMsg}</p>}
            {user?.role === 'ADMIN' && (
              <AdminPostBar post={post} onChange={(patch) => setPost((p) => ({ ...p, ...patch }))}
                            onDeleted={() => navigate('/community')} />
            )}
          </article>
        )}
      </StateBox>
      {reporting && post && (
        <ReportDialog postId={post.id} onClose={() => setReporting(false)}
                      onDone={(r) => {
                        setReporting(false);
                        setPost((p) => ({ ...p, reported: true }));
                        setReportMsg(r.blinded ? '신고가 접수됐어요. 신고가 쌓여 이 글은 가려졌어요.' : '신고가 접수됐어요. 고마워요.');
                      }} />
      )}

      {post && (
      <section className="card post" aria-label="댓글">
        <h2 className="h3">댓글 {comments.data?.length ?? 0}</h2>
        {comments.data?.map((c) => (
          <div className="comment" key={c.id}>
            <div><strong>{c.authorNickname}</strong><MemberBadge badge={c.authorBadge} /> <span className="muted small">{relativeTime(c.createdAt)}</span></div>
            <p>{c.content}</p>
            {(user?.id === c.authorId || user?.role === 'ADMIN') && (
              <button type="button" className="link-btn" onClick={() => removeComment(c.id)}
                      title={user?.id === c.authorId ? '내 댓글 삭제' : '관리자: 댓글 삭제'}>삭제</button>
            )}
          </div>
        ))}
        {user ? (
          <form className="comment-form" onSubmit={addComment}>
            <label className="sr-only" htmlFor="comment">댓글</label>
            <textarea id="comment" rows={3} maxLength={1000} value={text} onChange={(e) => setText(e.target.value)} placeholder="댓글을 남겨 주세요" />
            <button type="submit" className="btn btn--primary">등록</button>
          </form>
        ) : <p className="muted"><Link to="/login">로그인</Link>하면 댓글을 쓸 수 있어요.</p>}
        {msg && <p className="error-text">{msg}</p>}
      </section>
      )}
    </div>
  );
}
