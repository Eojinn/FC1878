import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { relativeTime } from '../utils/format';

/* 홈의 "축구 뉴스" 카드: 국내 기사(네이버) / 해외 매체(BBC · ESPN · 가디언, AI 번역) 최신 기사 몇 개 + 뉴스 화면 링크 */

const COUNT = 6;
/** 해외 기사 번역이 끝나길 기다리며 다시 물어보는 간격 · 횟수 */
const POLL_MS = 5000;
const POLL_MAX = 4;

/** 탭별 기사 불러오기 (해외 매체는 번역 중이면 잠깐 뒤 다시) */
function useHomeNews(source) {
  const [state, setState] = useState({ items: [], loading: true, error: false });
  useEffect(() => {
    let alive = true;
    let timer;
    let tries = 0;
    setState((s) => ({ ...s, loading: true, error: false }));
    const load = () => (source === 'global' ? api.newsGlobal({ topic: 'ALL' }) : api.news({ start: 1 }))
      .then((res) => {
        if (!alive) return;
        setState({ items: (res.items || []).slice(0, COUNT), loading: false, error: false, sample: res.sample });
        if (source === 'global' && res.translating && tries++ < POLL_MAX) timer = setTimeout(load, POLL_MS);
      })
      .catch(() => alive && setState({ items: [], loading: false, error: true }));
    load();
    return () => { alive = false; clearTimeout(timer); };
  }, [source]);
  return state;
}

/** 홈 뉴스 카드 */
export default function HomeNews() {
  const [source, setSource] = useState('domestic');
  const { items, loading, error, sample } = useHomeNews(source);
  const global = source === 'global';

  return (
    <section className="stack" aria-labelledby="home-news-title">
      <div className="section-head">
        <h2 id="home-news-title" className="h2 titled titled--blue">축구 뉴스</h2>
        <Link to={global ? '/news?src=global' : '/news'} className="more">뉴스 더 보기</Link>
      </div>
      <div className="card home-news">
        <div className="home-news__tabs" role="tablist" aria-label="뉴스 출처">
          <button type="button" role="tab" aria-selected={!global} className={'chip' + (!global ? ' is-active' : '')}
                  onClick={() => setSource('domestic')}>국내 기사</button>
          <button type="button" role="tab" aria-selected={global} className={'chip' + (global ? ' is-active' : '')}
                  onClick={() => setSource('global')}>해외 매체 · 번역</button>
          {sample && !global && <span className="muted small home-news__sample">샘플 기사</span>}
        </div>
        {loading && !items.length && <p className="muted small home-news__state">불러오는 중…</p>}
        {error && <p className="muted small home-news__state">뉴스를 불러오지 못했어요.</p>}
        {!loading && !error && !items.length && <p className="muted small home-news__state">기사가 없어요.</p>}
        {items.length > 0 && (
          <ul className="home-news__list">
            {items.map((item) => (
              <li key={item.link}>
                <a href={item.link} target="_blank" rel="noopener noreferrer" className="home-news__item">
                  <span className="home-news__title">{item.title}</span>
                  <span className="home-news__meta">
                    {item.source && <strong>{item.source}</strong>}
                    {global && item.translated && <span className="home-news__ai">AI 번역</span>}
                    {item.publishedAt && <time dateTime={item.publishedAt}>{relativeTime(item.publishedAt)}</time>}
                  </span>
                </a>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  );
}
