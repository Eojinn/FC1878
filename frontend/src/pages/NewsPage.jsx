import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api/api';
import StateBox from '../components/StateBox';
import { relativeTime } from '../utils/format';
import { usePageTitle } from '../hooks/usePageTitle';

/** 기사 하나: 제목·요약·언론사·시간. 누르면 원문(새 탭) */
function NewsCard({ item }) {
  return (
    <li className="news-item">
      <a href={item.link} target="_blank" rel="noopener noreferrer" className="news-item__link">
        <strong className="news-item__title">{item.title}</strong>
        {item.summary && <p className="news-item__summary">{item.summary}</p>}
        <span className="news-item__meta muted small">
          {item.source && <span className="news-item__source">{item.source}</span>}
          {item.publishedAt && <time dateTime={item.publishedAt}>{relativeTime(item.publishedAt)}</time>}
          <span aria-hidden="true">↗</span>
        </span>
      </a>
    </li>
  );
}

/** 번역 중이면 몇 초마다 다시 물어봄 (최대 횟수) */
const POLL_MS = 4000;
const POLL_MAX = 8;

/** 해외 매체 기사 하나: 번역된 제목 · 요약 (+ 원문 제목), 매체 · 시간. showOriginal 이면 원문만 */
function GlobalNewsCard({ item, showOriginal }) {
  const title = showOriginal ? item.originalTitle : item.title;
  const summary = showOriginal ? item.originalSummary : item.summary;
  return (
    <li className="news-item">
      <a href={item.link} target="_blank" rel="noopener noreferrer" className="news-item__link" lang={showOriginal || !item.translated ? 'en' : 'ko'}>
        <strong className="news-item__title">{title}</strong>
        {!showOriginal && item.translated && <span className="news-item__original" lang="en">{item.originalTitle}</span>}
        {summary && <p className="news-item__summary">{summary}</p>}
        <span className="news-item__meta muted small">
          {item.source && <span className="news-item__source">{item.source}</span>}
          {!showOriginal && item.translated && <span className="news-item__ai">AI 번역</span>}
          {item.publishedAt && <time dateTime={item.publishedAt}>{relativeTime(item.publishedAt)}</time>}
          <span aria-hidden="true">↗</span>
        </span>
      </a>
    </li>
  );
}

/** 해외 매체 탭: 주제 칩 + 기사 목록 (번역 중이면 잠시 뒤 자동으로 한국어로 바뀜) */
function GlobalNews({ topic, onTopic }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [showOriginal, setShowOriginal] = useState(false);

  useEffect(() => {
    let alive = true;
    let timer;
    let tries = 0;
    setLoading(true);
    setError(null);
    const load = () => api.newsGlobal({ topic })
      .then((res) => {
        if (!alive) return;
        setData(res);
        // 번역 중이면 조금 뒤 다시 (번역이 끝나면 한국어 제목으로 바뀜)
        if (res.translating && tries++ < POLL_MAX) timer = setTimeout(load, POLL_MS);
      })
      .catch((e) => alive && setError(e))
      .finally(() => alive && setLoading(false));
    load();
    return () => { alive = false; clearTimeout(timer); };
  }, [topic]);

  const items = data?.items ?? [];
  return (
    <>
      <div className="news-global-bar">
        <div className="chips" role="group" aria-label="해외 뉴스 주제">
          {(data?.topics ?? [{ key: 'ALL', label: '전체' }]).map((t) => {
            const on = topic === t.key;
            return (
              <button key={t.key} type="button" className={'chip' + (on ? ' is-active' : '')} aria-pressed={on}
                      onClick={() => onTopic(t.key)}>{t.label}</button>
            );
          })}
        </div>
        {data?.translationEnabled && (
          <label className="news-original-toggle">
            <input type="checkbox" checked={showOriginal} onChange={(e) => setShowOriginal(e.target.checked)} />
            원문으로 보기
          </label>
        )}
      </div>

      {data && !data.translationEnabled && (
        <p className="notice-box">
          지금은 <strong>원문(영어)</strong>으로 보이고 있어요. AI 키(<code>GEMINI_API_KEY</code>)를 넣고 서버를 다시 시작하면 제목과 요약이 한국어로 번역돼요.
        </p>
      )}
      {data?.translating && !showOriginal && <p className="muted small news-translating">기사를 한국어로 번역하고 있어요… 잠시 뒤 자동으로 바뀌어요.</p>}

      <section className="card news-card" aria-label="해외 기사 목록">
        <StateBox loading={loading} error={error} empty={!items.length} emptyText="기사를 불러오지 못했어요. 잠시 뒤 다시 시도해 주세요.">
          <ul className="news-list">
            {items.map((item) => <GlobalNewsCard key={item.link} item={item} showOriginal={showOriginal} />)}
          </ul>
        </StateBox>
      </section>
      <p className="muted small">
        해외 기사는 BBC Sport · ESPN · The Guardian 이 공개한 RSS 에서 가져와요. 제목과 요약은 AI 가 번역해서 정확하지 않을 수 있어요.
        제목을 누르면 원문으로 이동하며, 기사의 저작권은 각 매체에 있어요.
      </p>
    </>
  );
}

/** 축구 뉴스 화면 (주제, 검색, 더 보기) */
export default function NewsPage() {
  usePageTitle('해외축구 뉴스');
  const [params, setParams] = useSearchParams();
  // src=global 이면 해외 매체 탭, 아니면 국내 기사(네이버)
  const global = params.get('src') === 'global';
  const topic = params.get('topic') || 'ALL';
  const q = params.get('q') || '';
  const [keyword, setKeyword] = useState(q);
  const [state, setState] = useState({ items: [], topics: [], start: 1, hasMore: false, sample: false });
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => setKeyword(q), [q]);

  // 주제·검색어가 바뀌면 처음부터 다시
  useEffect(() => {
    if (global) return undefined;
    let alive = true;
    setLoading(true);
    setError(null);
    api.news({ topic, q, start: 1 })
      .then((res) => alive && setState(res))
      .catch((e) => alive && setError(e))
      .finally(() => alive && setLoading(false));
    return () => { alive = false; };
  }, [global, topic, q]);

  /** 다음 기사 20개 더 불러오기 (겹치는 기사는 뺌) */
  const loadMore = async () => {
    setLoadingMore(true);
    try {
      const res = await api.news({ topic, q, start: state.start + 20 });
      setState((s) => {
        const seen = new Set(s.items.map((i) => i.link));
        return { ...res, items: [...s.items, ...res.items.filter((i) => !seen.has(i.link))] };
      });
    } catch (e) {
      setError(e);
    } finally {
      setLoadingMore(false);
    }
  };

  /** 주제 · 검색어 바꾸기 (기본값은 주소에서 뺌) */
  const update = (next) => {
    const merged = { src: global ? 'global' : '', topic, q, ...next };
    if (merged.topic === 'ALL') delete merged.topic;
    if (!merged.q) delete merged.q;
    if (merged.src !== 'global') delete merged.src;
    setParams(merged);
  };

  /** 국내 기사 / 해외 매체 바꾸기 (주제 · 검색어는 처음으로) */
  const switchSource = (toGlobal) => setParams(toGlobal ? { src: 'global' } : {});

  return (
    <div className="stack page-narrow">
      <div className="section-head">
        <div>
          <h1 className="h1">해외축구 뉴스</h1>
          <p className="muted">
            {global ? 'BBC · ESPN · 가디언의 최신 기사를 한국어로 번역해서 모았어요.' : '유럽 리그·챔피언스리그·해외파·이적 소식을 최신순으로 모았어요.'}
          </p>
        </div>
        {!global && (
          <form className="search news-search" role="search" onSubmit={(e) => { e.preventDefault(); update({ q: keyword.trim() }); }}>
            <span aria-hidden="true">⌕</span>
            <input value={keyword} maxLength={40} onChange={(e) => setKeyword(e.target.value)}
                   placeholder="선수·팀 뉴스 검색" aria-label="뉴스 검색" />
            {q && <button type="button" className="link-btn" onClick={() => update({ q: '' })}>지우기</button>}
          </form>
        )}
      </div>

      <div className="tb-tabs stage-tabs news-source-tabs" role="tablist" aria-label="기사 출처">
        <button type="button" role="tab" aria-selected={!global} className={'tb-tab' + (!global ? ' is-active' : '')}
                onClick={() => switchSource(false)}>국내 기사</button>
        <button type="button" role="tab" aria-selected={global} className={'tb-tab' + (global ? ' is-active' : '')}
                onClick={() => switchSource(true)}>해외 매체 <span className="news-source-tabs__badge">번역</span></button>
      </div>

      {global ? <GlobalNews topic={topic} onTopic={(t) => update({ topic: t })} /> : (
      <>
      <div className="chips" role="group" aria-label="뉴스 주제">
        {(state.topics.length ? state.topics : [{ key: 'ALL', label: '해외축구' }]).map((t) => {
          const on = !q && topic === t.key;
          return (
            <button key={t.key} type="button" className={'chip' + (on ? ' is-active' : '')} aria-pressed={on}
                    onClick={() => update({ topic: t.key, q: '' })}>{t.key === 'ALL' ? '전체' : t.label}</button>
          );
        })}
      </div>

      {q && <p className="muted">‘{q}’ 검색 결과</p>}
      {state.sample && !loading && (
        <p className="notice-box">
          지금은 <strong>샘플 기사</strong>가 보이고 있어요. 네이버 API 허브 키(<code>NAVER_CLIENT_ID</code>, <code>NAVER_CLIENT_SECRET</code>)를
          넣고 서버를 다시 시작하면 실제 기사가 나와요.
        </p>
      )}

      <section className="card news-card" aria-label="기사 목록">
        <StateBox loading={loading} error={error} empty={!state.items.length}
                  emptyText={q ? '검색 결과가 없어요. 다른 이름으로 찾아보세요.' : '기사가 없어요.'}>
          <ul className="news-list">
            {state.items.map((item) => <NewsCard key={item.link} item={item} />)}
          </ul>
          {state.hasMore && (
            <div className="news-more">
              <button type="button" className="btn btn--ghost" onClick={loadMore} disabled={loadingMore}>
                {loadingMore ? '불러오는 중…' : '기사 더 보기'}
              </button>
            </div>
          )}
        </StateBox>
      </section>
      <p className="muted small">
        기사 검색 결과는 네이버 뉴스 검색에서 제공돼요. 제목을 누르면 해당 언론사 기사(원문)로 이동하며, 기사의 저작권은 각 언론사에 있어요.
      </p>
      </>
      )}
    </div>
  );
}
