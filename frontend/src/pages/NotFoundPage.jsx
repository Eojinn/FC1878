import { Link } from 'react-router-dom';
import { usePageTitle } from '../hooks/usePageTitle';

/** 없는 주소로 들어왔을 때 (잘못 친 주소 · 지운 게시글 링크 등): 이유와 갈 곳을 안내 */
export default function NotFoundPage() {
  usePageTitle('페이지를 찾을 수 없어요');
  return (
    <section className="card not-found page-narrow">
      <h1 className="h1">페이지를 찾을 수 없어요</h1>
      <p className="muted">주소가 바뀌었거나 삭제된 페이지일 수 있어요. 주소를 다시 확인하거나 아래에서 이동해 주세요.</p>
      <div className="not-found__actions">
        <Link to="/" className="btn btn--primary">홈으로</Link>
        <Link to="/fixtures" className="btn btn--ghost">경기일정</Link>
        <Link to="/search" className="btn btn--ghost">검색</Link>
      </div>
    </section>
  );
}
