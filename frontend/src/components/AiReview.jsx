import { useEffect, useRef, useState } from 'react';
import { api } from '../api/api';

/*
 * 경기 상세의 AI 경기 리뷰 (팬 평점 + 경기 결과로 Gemini 가 쓴 글)
 * - 서버가 "쓰는 중(GENERATING)"이면 4초마다 다시 물어봄 (최대 1분)
 * - version 이 바뀌면(내 평점 저장) 다시 불러옴
 */

const POLL_MS = 4000;
const MAX_POLLS = 15;

/** "2026-12-05T23:10" → "12.05 23:10" */
function writtenLabel(dt) {
  if (!dt) return '';
  return `${dt.slice(5, 7)}.${dt.slice(8, 10)} ${dt.slice(11, 16)}`;
}

/** 경기 상세의 AI 리뷰 카드. 리뷰를 쓰는 중이면 잠시 뒤 다시 확인함 */
export default function AiReview({ fixtureId, version = 0, onGoRatings }) {
  const [data, setData] = useState(null);
  const polls = useRef(0);

  useEffect(() => {
    let alive = true;
    let timer = null;
    polls.current = 0;
    const load = () => {
      api.review(fixtureId).then((d) => {
        if (!alive) return;
        setData(d);
        const waiting = d.status === 'GENERATING' || d.refreshing;
        if (waiting && polls.current < MAX_POLLS) {
          polls.current += 1;
          timer = setTimeout(load, POLL_MS);
        }
      }).catch(() => alive && setData(null));
    };
    load();
    return () => { alive = false; clearTimeout(timer); };
  }, [fixtureId, version]);

  if (!data || data.status === 'NOT_FINISHED' || data.status === 'DISABLED') return null;

  if (data.status === 'NEED_RATINGS') {
    const left = Math.max(0, data.minRatings - data.participants);
    return (
      <section className="card ai-review ai-review--empty" aria-label="AI 경기 리뷰">
        <span className="ai-badge">AI 경기 리뷰</span>
        <p>
          팬 평점이 <strong>{data.minRatings}명</strong> 이상 모이면 AI가 이 경기 리뷰를 써 줘요.
          {' '}지금 {data.participants}명, <strong>{left}명</strong> 더 필요해요.
        </p>
        {onGoRatings && <button type="button" className="btn btn--ghost btn--sm" onClick={onGoRatings}>평점 남기러 가기</button>}
      </section>
    );
  }

  if (data.status === 'GENERATING') {
    return (
      <section className="card ai-review ai-review--empty" aria-label="AI 경기 리뷰" aria-busy="true">
        <span className="ai-badge">AI 경기 리뷰</span>
        <p className="ai-review__writing"><span className="ai-dots" aria-hidden="true"><i /><i /><i /></span>AI가 팬 평점을 읽고 리뷰를 쓰는 중이에요…</p>
      </section>
    );
  }

  if (data.status === 'FAILED') {
    return (
      <section className="card ai-review ai-review--empty" aria-label="AI 경기 리뷰">
        <span className="ai-badge">AI 경기 리뷰</span>
        <p className="muted">AI가 지금 바빠서 리뷰를 쓰지 못했어요. 잠시 뒤 다시 열어 주세요.</p>
      </section>
    );
  }

  const paragraphs = (data.body || '').split(/\n\s*\n/).map((p) => p.trim()).filter(Boolean);
  return (
    <section className="card ai-review" aria-labelledby="ai-review-title">
      <div className="ai-review__head">
        <span className="ai-badge">AI 경기 리뷰</span>
        {data.refreshing && <span className="muted small">평점이 늘어서 새로 쓰는 중…</span>}
      </div>
      <h2 id="ai-review-title" className="ai-review__title">{data.title}</h2>
      {paragraphs.map((p, i) => <p key={i} className="ai-review__body">{p}</p>)}
      <p className="ai-review__foot muted small">
        팬 평점 {data.ratingCount}명 기준 · {writtenLabel(data.writtenAt)} 작성 ·
        {' '}경기 결과와 팬 평점만 보고 AI(Gemini)가 쓴 글이라 실제 경기 내용과 다를 수 있어요.
      </p>
    </section>
  );
}
