import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import PostRow from './PostRow';
import StateBox from './StateBox';

/* 팀 · 선수 페이지의 "커뮤니티 이야기": 이 팀 · 선수를 태그한 최신 글 5개 + 이 태그로 글쓰기 */

/** 팀 · 선수 페이지의 "커뮤니티 이야기" (이 팀 · 선수를 태그한 최근 글) */
export default function TaggedPosts({ type, id, name }) {
  const key = type === 'TEAM' ? 'teamId' : 'playerId';
  const { data, loading, error } = useAsync(() => api.posts({ [key]: id, size: 5 }), [key, id]);
  const query = new URLSearchParams({ [key]: id, tagName: name }).toString();
  const writeQuery = new URLSearchParams({ tagType: type, tagId: id, tagName: name }).toString();

  return (
    <section className="card side-card side-card--flush tagged-posts" aria-label={`${name} 커뮤니티 이야기`}>
      <div className="side-card__head">
        <h2 className="h3 titled titled--green">커뮤니티 이야기</h2>
        <div className="row-gap">
          {data?.totalElements > 5 && <Link to={`/community?${query}`} className="more">더 보기</Link>}
          <Link to={`/community/write?${writeQuery}`} className="more">이 {type === 'TEAM' ? '팀' : '선수'} 이야기 쓰기</Link>
        </div>
      </div>
      <StateBox loading={loading} error={error} empty={!data?.content?.length}
                emptyText={`아직 ${name}을(를) 태그한 글이 없어요. 첫 이야기를 남겨 보세요!`}>
        {data?.content.map((p) => <PostRow key={p.id} p={p} />)}
      </StateBox>
    </section>
  );
}
