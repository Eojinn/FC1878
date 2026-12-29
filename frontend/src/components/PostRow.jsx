import { Link } from 'react-router-dom';
import { CATEGORY_LABEL, num, relativeTime } from '../utils/format';
import MemberBadge from './MemberBadge';

/** 목록 한 줄: 인기 배지 · 제목 · [댓글 수] / 작성자 · 조회 · 좋아요 · 시간 */
export default function PostRow({ p, rank }) {
  return (
    <Link to={`/community/${p.id}`} className={'post-row' + (p.thumbnail ? ' has-thumb' : '')}>
      {p.thumbnail && (
        <span className="post-row__thumb">
          <img src={p.thumbnail} alt="" loading="lazy" />
          {p.imageCount > 1 && <span className="post-row__more">+{p.imageCount - 1}</span>}
        </span>
      )}
      <span className="post-row__title">
        {rank != null && <span className={'post-rank' + (rank <= 3 ? ' is-top' : '')}>{rank}</span>}
        <span className={`cat cat--${p.category}`}>{CATEGORY_LABEL[p.category] || p.category}</span>
        {p.hot && <span className="hot-badge" title="좋아요가 많은 글">인기</span>}
        {p.hasTactic && <span className="tactic-badge" title="전술판이 붙은 글">전술판</span>}
        <span className="ellipsis">{p.title}</span>
        {p.commentCount > 0 && <span className="comment-count" aria-label={`댓글 ${p.commentCount}개`}>[{num(p.commentCount)}]</span>}
      </span>
      <span className="muted small">
        {p.authorNickname}<MemberBadge badge={p.authorBadge} /> · 조회 {num(p.viewCount)}
        {p.likeCount > 0 && <> · <span className="like-count">♥ {num(p.likeCount)}</span></>}
        {' · '}{relativeTime(p.createdAt)}
        {p.tags?.length > 0 && (
          <span className="post-row__tags">
            {p.tags.slice(0, 2).map((t) => <span key={`${t.type}-${t.id}`} className="post-row__tag">#{t.name}</span>)}
            {p.tags.length > 2 && <span className="muted">+{p.tags.length - 2}</span>}
          </span>
        )}
      </span>
    </Link>
  );
}
