import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useAsync } from '../hooks/useAsync';
import { kickoffLabel, num, relativeTime } from '../utils/format';
import Emblem from './Emblem';

/*
 * 홈 맨 위 배너: 몇 초마다 자동으로 넘어가며 주요 화면을 보여 줌
 * (오늘의 빅매치 승부예측 · 축구 뉴스 · 커뮤니티 인기글 · 이적시장 · 월드컵 역대 우승 · 전술판).
 * - 데이터가 없는 슬라이드는 빼고, 마우스를 올리거나 키보드로 들어오면 · 탭이 안 보이면 멈춤
 * - 아래 이름 탭 · 화살표 · 좌우 스와이프로 직접 넘길 수 있음
 */

const INTERVAL_MS = 6000;
const reducedMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

/** 슬라이드 공통 틀: 왼쪽 글(작은 제목 · 큰 제목 · 내용 · 버튼), 오른쪽 그림 */
function Slide({ tone, kicker, title, children, cta, to, visual }) {
  return (
    <div className={`hero-slide hero-slide--${tone}`}>
      <div className="hero-slide__text">
        <span className="hero-slide__kicker">{kicker}</span>
        <h2 className="hero-slide__title">{title}</h2>
        {children}
        <Link to={to} className="hero-slide__cta">{cta} <span aria-hidden="true">→</span></Link>
      </div>
      {visual && <div className="hero-slide__visual" aria-hidden="true">{visual}</div>}
    </div>
  );
}

/** 오늘의 빅매치: 두 팀 엠블럼 + 예측 비율 */
function MatchSlide({ fixture: f }) {
  const { data: s } = useAsync(() => api.predictionStats(f.id), [f.id]);
  return (
    <Slide tone="red" kicker="오늘의 빅매치 · 승부예측" title={`${f.home.name} vs ${f.away.name}`}
           to={`/fixtures/${f.id}`} cta="지금 예측하기"
           visual={(
             <div className="hero-match">
               <Emblem src={f.home.logoUrl} name={f.home.name} size={76} />
               <span className="hero-match__vs">VS</span>
               <Emblem src={f.away.logoUrl} name={f.away.name} size={76} />
             </div>
           )}>
      <p className="hero-slide__desc">{f.league.name} · {kickoffLabel(f.kickoffAt)} 킥오프</p>
      {s?.total > 0 && (
        <div className="hero-ratio" aria-label={`홈 승 ${s.homePercent}%, 무 ${s.drawPercent}%, 원정 승 ${s.awayPercent}%`}>
          <div className="hero-ratio__bar">
            <span className="ratio__home" style={{ width: `${s.homePercent}%` }} />
            <span className="ratio__draw" style={{ width: `${s.drawPercent}%` }} />
            <span className="ratio__away" style={{ width: `${s.awayPercent}%` }} />
          </div>
          <span className="hero-ratio__label">홈 {s.homePercent}% · 무 {s.drawPercent}% · 원정 {s.awayPercent}% · 참여 {num(s.total)}명</span>
        </div>
      )}
    </Slide>
  );
}

/** 목록형 슬라이드 (뉴스 · 인기글 · 이적): 제목 세 줄 */
function ListSlide({ tone, kicker, title, to, cta, items, icon }) {
  return (
    <Slide tone={tone} kicker={kicker} title={title} to={to} cta={cta} visual={<span className="hero-icon">{icon}</span>}>
      <ol className="hero-list">
        {items.map((it) => (
          <li key={it.key}>
            <span className="hero-list__title">{it.title}</span>
            {it.meta && <span className="hero-list__meta">{it.meta}</span>}
          </li>
        ))}
      </ol>
    </Slide>
  );
}

/** 홈 맨 위 자동 슬라이드 배너 (leagues: 월드컵 역대 우승 링크용) */
export default function HomeHero({ leagues = [], featured }) {
  const { data: news } = useAsync(() => api.news({ start: 1 }).catch(() => null), []);
  const { data: posts } = useAsync(() => api.posts({ sort: 'popular', days: 7, fallback: true, size: 3 }).catch(() => null), []);
  const { data: transfers } = useAsync(() => api.transfers({ sort: 'fee' }).catch(() => null), []);
  const worldCup = leagues.find((l) => l.externalId === 2000);

  const slides = [];
  if (featured) slides.push({ key: 'match', label: '빅매치', node: <MatchSlide fixture={featured} /> });
  if (news?.items?.length) {
    slides.push({
      key: 'news',
      label: '축구 뉴스',
      node: <ListSlide tone="blue" kicker="축구 뉴스" title="지금 가장 새로운 소식" to="/news" cta="뉴스 더 보기" icon="📰"
                       items={news.items.slice(0, 3).map((n) => ({ key: n.link, title: n.title, meta: [n.source, n.publishedAt && relativeTime(n.publishedAt)].filter(Boolean).join(' · ') }))} />,
    });
  }
  if (posts?.content?.length) {
    slides.push({
      key: 'posts',
      label: '인기글',
      node: <ListSlide tone="purple" kicker="커뮤니티 · 이번 주 인기글" title="팬들이 가장 많이 본 글" to="/community" cta="커뮤니티 가기" icon="💬"
                       items={posts.content.slice(0, 3).map((p) => ({ key: p.id, title: p.title, meta: `👍 ${num(p.likeCount)} · 💬 ${num(p.commentCount)}` }))} />,
    });
  }
  if (transfers?.items?.length) {
    slides.push({
      key: 'transfers',
      label: '이적시장',
      node: <ListSlide tone="green" kicker="이적시장" title="이번 이적시장 최고 이적료" to="/transfers" cta="이적시장 보기" icon="🔁"
                       items={transfers.items.slice(0, 3).map((t) => ({
                         key: t.id,
                         title: `${t.playerName} · ${t.fromClub ?? '?'} → ${t.toClub ?? '?'}`,
                         meta: t.feeMillionEur != null ? `€${t.feeMillionEur}M` : t.feeNote || t.type,
                       }))} />,
    });
  }
  if (worldCup) {
    slides.push({
      key: 'worldcup',
      label: '월드컵 역대 우승',
      node: <Slide tone="gold" kicker="월드컵 · 역대 우승" title="1930년부터 2026년까지, 우승국 한눈에" to={`/standings?league=${worldCup.id}&stage=history`}
                   cta="역대 우승 보기" visual={<span className="hero-icon">🏆</span>}>
        <p className="hero-slide__desc">브라질 5회, 독일 · 이탈리아 4회… 나라별 우승 횟수와 연도별 결승 기록</p>
      </Slide>,
    });
  }
  slides.push({
    key: 'tactics',
    label: '전술판',
    node: <Slide tone="teal" kicker="전술판" title="나만의 전술을 그리고 공유하세요" to="/tacticboard" cta="전술판 열기"
                 visual={<span className="hero-icon">📋</span>}>
      <p className="hero-slide__desc">포메이션을 고르고 선수를 끌어다 놓고, 움직임을 그려서 커뮤니티 글에 붙일 수 있어요.</p>
    </Slide>,
  });

  const count = slides.length;
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);
  const touchX = useRef(null);
  const tabsRef = useRef(null);
  const at = count ? index % count : 0;

  const go = useCallback((i) => setIndex(((i % count) + count) % count), [count]);

  // 자동 넘김 (멈춤 · 탭 숨김 · 움직임 줄이기 설정이면 안 넘김)
  useEffect(() => {
    if (paused || count < 2 || reducedMotion()) return undefined;
    const timer = setInterval(() => { if (!document.hidden) setIndex((i) => (i + 1) % count); }, INTERVAL_MS);
    return () => clearInterval(timer);
  }, [paused, count]);

  // 좁은 화면에서 탭이 가로로 넘칠 때: 지금 탭이 보이도록 탭 줄만 옆으로 (페이지는 안 움직임)
  useEffect(() => {
    const bar = tabsRef.current;
    const tab = bar?.children[at];
    if (!tab || bar.scrollWidth <= bar.clientWidth) return;
    bar.scrollTo({ left: tab.offsetLeft - (bar.clientWidth - tab.offsetWidth) / 2, behavior: reducedMotion() ? 'auto' : 'smooth' });
  }, [at]);

  if (!count) return null;
  return (
    <section className="hero" aria-roledescription="carousel" aria-label="주요 소식"
             onMouseEnter={() => setPaused(true)} onMouseLeave={() => setPaused(false)}
             // 키보드로 들어왔을 때만 멈춤 (마우스로 점을 누른 뒤에도 계속 넘어가도록)
             onFocus={(e) => { if (e.target.matches?.(':focus-visible')) setPaused(true); }}
             onBlur={(e) => { if (!e.currentTarget.contains(e.relatedTarget)) setPaused(false); }}
             onTouchStart={(e) => { touchX.current = e.touches[0].clientX; }}
             onTouchEnd={(e) => {
               if (touchX.current == null) return;
               const dx = e.changedTouches[0].clientX - touchX.current;
               if (Math.abs(dx) > 40) go(at + (dx < 0 ? 1 : -1));
               touchX.current = null;
             }}>
      <div className="hero__track" style={{ transform: `translateX(-${at * 100}%)` }}>
        {slides.map((s, i) => (
          <div key={s.key} className="hero__item" role="group" aria-roledescription="slide"
               aria-label={`${i + 1} / ${count}`} aria-hidden={i !== at} inert={i !== at}>
            {s.node}
          </div>
        ))}
      </div>
      {count > 1 && (
        <>
          <button type="button" className="hero__arrow is-prev" onClick={() => go(at - 1)} aria-label="이전 소식">‹</button>
          <button type="button" className="hero__arrow is-next" onClick={() => go(at + 1)} aria-label="다음 소식">›</button>
          {/* 아래 이름 탭: 지금 슬라이드는 밑줄이 다음으로 넘어갈 때까지 차오름 */}
          <div ref={tabsRef} className="hero__tabs" role="tablist" aria-label="소식 고르기">
            {slides.map((s, i) => (
              <button key={s.key} type="button" role="tab" aria-selected={i === at}
                      className={'hero__tab' + (i === at ? ' is-active' : '') + (paused ? ' is-paused' : '')}
                      onClick={() => go(i)}>
                {s.label}
                {i === at && <span key={`${at}-${paused}`} className="hero__progress" style={{ animationDuration: `${INTERVAL_MS}ms` }} />}
              </button>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
