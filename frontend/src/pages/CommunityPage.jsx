import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import PostRow from '../components/PostRow';
import StateBox from '../components/StateBox';
import { useAsync } from '../hooks/useAsync';
import { CATEGORY_LABEL } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/** 인기순 기간 (days=0 은 전체 기간) */
const PERIODS = [
  { days: 1, label: '오늘' },
  { days: 7, label: '이번 주' },
  { days: 30, label: '이번 달' },
  { days: 0, label: '전체' },
];

/** 커뮤니티 목록 (카테고리, 검색, 최신 / 인기 정렬, 기간, 페이지). 조건은 모두 주소에 저장됨 */
export default function CommunityPage() {
  usePageTitle('커뮤니티');
  const [params, setParams] = useSearchParams();
  const category = params.get('category') || '';
  const keyword = params.get('keyword') || '';
  const sort = params.get('sort') || 'latest';
  const days = params.has('days') ? Number(params.get('days')) : 7;
  const page = Number(params.get('page') || 0);
  // 팀 · 선수 태그로 거르기 (?teamId=2&tagName=토트넘)
  const teamId = params.get('teamId');
  const playerId = params.get('playerId');
  const tagName = params.get('tagName');
  const tagFilter = teamId || playerId;

  const [input, setInput] = useState(keyword);
  useEffect(() => setInput(keyword), [keyword]);

  const { data, loading, error } = useAsync(
    () => api.posts(tagFilter ? { teamId, playerId, page, size: 20 }
      : { category, keyword, sort, days: sort === 'popular' ? days : undefined, page, size: 20 }),
    [category, keyword, sort, days, page, teamId, playerId]);

  /** 목록 조건 바꾸기 (조건이 바뀌면 첫 페이지로, 기본값은 주소에서 뺌) */
  const update = (next) => {
    const merged = { category, keyword, sort, days, page: 0, ...next };
    if (merged.sort !== 'popular' || merged.days === 7) delete merged.days; // 기본값은 주소에서 생략
    Object.keys(merged).forEach((k) => (merged[k] === '' || merged[k] === 0) && k !== 'page' && k !== 'days' && delete merged[k]);
    if (merged.sort === 'latest') delete merged.sort;
    if (!merged.page) delete merged.page;
    setParams(merged);
  };
  const popular = sort === 'popular' && !keyword;

  return (
    <div className="stack page-narrow">
      <div className="section-head">
        <h1 className="h1">커뮤니티</h1>
        <div className="community-actions">
          <form className="search" role="search" onSubmit={(e) => { e.preventDefault(); update({ keyword: input.trim() }); }}>
            <span aria-hidden="true">⌕</span>
            <input value={input} onChange={(e) => setInput(e.target.value)} placeholder="게시글 검색" aria-label="게시글 검색" />
          </form>
          <Link to="/community/write" className="btn btn--primary">글쓰기</Link>
        </div>
      </div>
      {keyword && (
        <p className="muted">‘{keyword}’ 검색 결과 · <button type="button" className="link-btn" onClick={() => update({ keyword: '' })}>검색 지우기</button></p>
      )}
      {tagFilter ? (
        <div className="tag-filter">
          <span className={'tag-chip tag-chip--' + (teamId ? 'team' : 'player')}>
            <span className="tag-chip__kind">{teamId ? '팀' : '선수'}</span>{tagName || '태그'}
          </span>
          <span className="muted small">을(를) 태그한 글</span>
          <Link to={teamId ? `/teams/${teamId}` : `/players/${playerId}`} className="more">{teamId ? '팀' : '선수'} 페이지</Link>
          <button type="button" className="link-btn" onClick={() => setParams({})}>전체 글 보기</button>
        </div>
      ) : (
      <>
        <div className="chips">
          <button type="button" className={'chip' + (!category ? ' is-active' : '')} onClick={() => update({ category: '' })}>전체</button>
          {Object.entries(CATEGORY_LABEL).map(([k, v]) => (
            <button key={k} type="button" className={'chip' + (category === k ? ' is-active' : '')} onClick={() => update({ category: k })}>{v}</button>
          ))}
          <span className="grow" />
          <button type="button" className={'chip' + (sort === 'latest' ? ' is-active' : '')} onClick={() => update({ sort: 'latest' })}>최신순</button>
          <button type="button" className={'chip' + (sort === 'popular' ? ' is-active' : '')} onClick={() => update({ sort: 'popular' })}>인기순</button>
        </div>
        {popular && (
          <div className="period-chips" role="group" aria-label="인기글 기간">
            {PERIODS.map((x) => (
              <button key={x.days} type="button" className={'chip chip--sm' + (days === x.days ? ' is-active' : '')}
                      aria-pressed={days === x.days} onClick={() => update({ days: x.days })}>{x.label}</button>
            ))}
            <span className="muted small">좋아요 · 댓글 · 조회수로 매긴 순위예요</span>
          </div>
        )}

      </>
      )}

      <section className="card side-card--flush">
        <StateBox loading={loading} error={error} empty={!data?.content?.length}
                  emptyText={popular && days > 0 ? `${PERIODS.find((x) => x.days === days)?.label ?? '이 기간'} 쓴 글이 아직 없어요.` : '게시글이 없어요. 첫 글을 남겨 보세요!'}>
          {data?.content.map((p, i) => <PostRow key={p.id} p={p} rank={popular && page === 0 && i < 10 ? i + 1 : null} />)}
        </StateBox>
      </section>

      {data && data.totalPages > 1 && (
        <nav className="pager" aria-label="페이지">
          <button type="button" className="btn btn--ghost" disabled={page === 0} onClick={() => setParams({ ...Object.fromEntries(params), page: page - 1 })}>이전</button>
          <span className="muted">{page + 1} / {data.totalPages}</span>
          <button type="button" className="btn btn--ghost" disabled={data.last} onClick={() => setParams({ ...Object.fromEntries(params), page: page + 1 })}>다음</button>
        </nav>
      )}
    </div>
  );
}
