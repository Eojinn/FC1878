import { useEffect, useState } from 'react';
import { Link, Navigate, useLocation, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import ImagePicker from '../components/ImagePicker';
import TagPicker from '../components/TagPicker';
import { CATEGORY_LABEL } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/** 글쓰기 / 글 수정 화면 (id 가 있으면 수정) */
export default function PostWritePage() {
  const { id } = useParams();
  usePageTitle(id ? '글 수정' : '글쓰기');
  const { user, loading } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  // 팀 · 선수 페이지의 "이야기 쓰기"로 오면 그 태그를 미리 달아 둠 (?tagType=TEAM&tagId=2&tagName=토트넘)
  const preset = !id && params.get('tagType') && params.get('tagId')
    ? [{ type: params.get('tagType'), id: Number(params.get('tagId')), name: params.get('tagName') || '태그' }] : [];
  // 전술판의 "전술 게시판에 올리기"로 오면 카테고리 · 제목 · 전술판 · 판 이미지가 채워져 있음
  const fromBoard = useLocation().state?.preset;
  const [form, setForm] = useState({
    category: fromBoard?.category ?? 'FREE', title: fromBoard?.title ?? '', content: '',
    imageUrls: fromBoard?.imageUrls ?? [], tags: preset, tacticCode: fromBoard?.tacticCode ?? null,
  });
  const [tacticTitle, setTacticTitle] = useState(fromBoard?.tacticTitle ?? null);
  const [error, setError] = useState('');

  useEffect(() => {
    if (id) api.post(id).then((p) => setForm({ category: p.category, title: p.title, content: p.content, imageUrls: p.images || [], tags: (p.tags || []).map((t) => ({ type: t.type, id: t.id, name: t.name })),
      tacticCode: p.tacticCode ?? null }));
  }, [id]);

  if (!loading && !user) return <Navigate to="/login" state={{ from: '/community/write' }} replace />;

  /** 글 저장 후 상세 화면으로 */
  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const body = { ...form, tags: form.tags.map(({ type, id: tagId }) => ({ type, id: tagId })) };
      if (id) { await api.updatePost(id, body); navigate(`/community/${id}`); }
      else { const { id: newId } = await api.createPost(body); navigate(`/community/${newId}`); }
    } catch (err) {
      setError(Object.values(err.body?.fieldErrors || {})[0] || err.message);
    }
  };

  /** 입력칸 하나의 값을 바꾸는 함수를 만들어 줌 */
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  return (
    <form className="card form page-narrow" onSubmit={submit}>
      <h1 className="h1">{id ? '글 수정' : '글쓰기'}</h1>
      <label className="field">
        <span>카테고리</span>
        <select value={form.category} onChange={set('category')}>
          {Object.entries(CATEGORY_LABEL).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
      </label>
      <label className="field">
        <span>제목</span>
        <input required maxLength={200} value={form.title} onChange={set('title')} />
      </label>
      <label className="field">
        <span>내용</span>
        <textarea required rows={12} value={form.content} onChange={set('content')} />
      </label>
      {form.tacticCode && (
        <div className="attached-tactic">
          <span className="tag-chip tag-chip--tactic"><span className="tag-chip__kind">전술판</span>{tacticTitle || '첨부한 전술판'}</span>
          <span className="muted small">글 상세에서 전술판이 그대로 보여요</span>
          <Link to={`/tactics/${form.tacticCode}`} target="_blank" className="more">미리 보기</Link>
          <button type="button" className="link-btn" onClick={() => { setForm((f) => ({ ...f, tacticCode: null })); setTacticTitle(null); }}>빼기</button>
        </div>
      )}
      <TagPicker tags={form.tags} onChange={(tags) => setForm((f) => ({ ...f, tags }))} />
      <ImagePicker urls={form.imageUrls} onChange={(imageUrls) => setForm((f) => ({ ...f, imageUrls }))} />
      {error && <p className="error-text">{error}</p>}
      <button type="submit" className="btn btn--primary btn--block">{id ? '수정하기' : '등록하기'}</button>
    </form>
  );
}
