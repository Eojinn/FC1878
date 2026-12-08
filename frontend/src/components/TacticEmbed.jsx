import { useMemo } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import TacticView from './TacticView';

/* 게시글에 붙은 전술판 (읽기 전용). 지워졌으면 안내 */

/** 게시글 안에 넣는 전술판 미리보기 (공유 코드로 불러와 읽기 전용으로 보여 줌) */
export default function TacticEmbed({ code }) {
  const { data, loading, error } = useAsync(() => api.sharedTactic(code), [code]);
  const board = useMemo(() => { try { return data ? JSON.parse(data.data) : null; } catch { return null; } }, [data]);

  if (loading) return <div className="tactic-embed"><p className="muted small">전술판 불러오는 중…</p></div>;
  if (error || !board) return <div className="tactic-embed"><p className="muted small">글쓴이가 전술판을 삭제했어요.</p></div>;
  return (
    <div className="tactic-embed">
      <div className="tactic-embed__head">
        <span className="tag-chip tag-chip--tactic"><span className="tag-chip__kind">전술판</span>{data.title}</span>
        <Link to={`/tactics/${code}`} className="more">크게 보기 · 가져오기</Link>
      </div>
      <TacticView board={board} />
    </div>
  );
}
