import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Link } from 'react-router-dom';
import { api } from '../api/api';
import { useLiveScores } from '../hooks/useLiveScores';
import { kickoffLabel } from '../utils/format';
import { setCollapsed, setPosition, unpinFixture, useMiniScore } from '../utils/miniScore';
import Emblem from './Emblem';
import { LogoMark, LogoText } from './Logo';

/*
 * 작은 스코어 창: 경기 상세에서 "작은 창으로 띄우기"를 누른 경기들을 다른 화면에서도 화면 구석에 띄워 둠.
 * - 실시간 스코어(/topic/live)로 바로 바뀌고, 골이 나면 잠깐 반짝임
 * - 제목 줄을 끌어서 옮길 수 있고, 위치 · 띄운 경기는 브라우저에 저장
 * - 크롬 · 엣지는 "항상 위" 창(Document Picture-in-Picture)으로 꺼내서 다른 프로그램 위에도 띄울 수 있음
 */

const STATUS = { SCHEDULED: '경기 전', FINISHED: '종료', POSTPONED: '연기', CANCELLED: '취소' };
/** 실시간 연결이 끊겨도 맞도록 진행 중 · 곧 시작할 경기는 1분마다 다시 확인 */
const REFRESH_MS = 60 * 1000;
const pipSupported = () => typeof window !== 'undefined' && 'documentPictureInPicture' in window;

/** 경기 하나 (엠블럼 · 점수 · 진행 시간). 누르면 경기 상세 */
function MiniMatch({ f, flash, onClose }) {
  const live = f.status === 'LIVE';
  return (
    <div className={'mini-match' + (live ? ' is-live' : '') + (flash ? ' is-goal' : '')}>
      <Link to={`/fixtures/${f.id}`} className="mini-match__body" title={`${f.home.name} vs ${f.away.name} 경기 상세`}>
        <span className="mini-match__team">
          <Emblem src={f.home.logoUrl} name={f.home.name} size={22} />
          <span className="ellipsis">{f.home.name}</span>
        </span>
        <span className="mini-match__score num">
          {f.status === 'SCHEDULED' ? 'vs' : `${f.homeScore ?? 0} : ${f.awayScore ?? 0}`}
        </span>
        <span className="mini-match__team is-away">
          <span className="ellipsis">{f.away.name}</span>
          <Emblem src={f.away.logoUrl} name={f.away.name} size={22} />
        </span>
        <span className="mini-match__state">
          {live
            ? <><span className="mini-match__dot" aria-hidden="true" />{f.elapsed != null ? `${f.elapsed}′` : 'LIVE'}</>
            : f.status === 'SCHEDULED' ? kickoffLabel(f.kickoffAt) : STATUS[f.status] ?? ''}
          {f.homePenalty != null && <span className="muted"> · 승부차기 {f.homePenalty}-{f.awayPenalty}</span>}
        </span>
      </Link>
      <button type="button" className="mini-match__close" onClick={onClose} aria-label={`${f.home.name} vs ${f.away.name} 작은 창에서 내리기`}>×</button>
    </div>
  );
}

/** 지금 페이지의 스타일을 "항상 위" 창에도 복사 (같은 모양으로 보이게) */
function copyStyles(target) {
  [...document.styleSheets].forEach((sheet) => {
    try {
      const style = target.document.createElement('style');
      style.textContent = [...sheet.cssRules].map((r) => r.cssText).join('\n');
      target.document.head.appendChild(style);
    } catch {
      if (sheet.href) {
        const link = target.document.createElement('link');
        link.rel = 'stylesheet';
        link.href = sheet.href;
        target.document.head.appendChild(link);
      }
    }
  });
}

/** 화면 구석의 작은 스코어 창 (띄운 경기가 없으면 안 보임) */
export default function MiniScoreboard() {
  const { ids, pos, collapsed } = useMiniScore();
  const [fixtures, setFixtures] = useState({});   // id → 경기
  const [flash, setFlash] = useState({});         // id → 골 반짝임
  const [pip, setPip] = useState(null);           // "항상 위" 창
  const boxRef = useRef(null);
  const idsKey = ids.join(',');

  // 띄운 경기 불러오기 (진행 중 · 경기 전이면 1분마다 다시)
  useEffect(() => {
    if (!ids.length) return undefined;
    let alive = true;
    const load = () => ids.forEach((id) => api.fixture(id)
      .then((f) => alive && setFixtures((m) => ({ ...m, [id]: f })))
      .catch((e) => { if (alive && e?.status === 404) unpinFixture(id); }));
    load();
    const timer = setInterval(load, REFRESH_MS);
    return () => { alive = false; clearInterval(timer); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [idsKey]);

  // 실시간 스코어: 띄운 경기만 반영, 점수가 바뀌면 잠깐 반짝
  const latest = useRef(fixtures);
  useEffect(() => { latest.current = fixtures; });
  useLiveScores((u) => {
    if (!ids.includes(u.id)) return;
    const prev = latest.current[u.id];
    if (prev && (prev.homeScore !== u.homeScore || prev.awayScore !== u.awayScore)) {
      setFlash((x) => ({ ...x, [u.id]: true }));
      setTimeout(() => setFlash((x) => ({ ...x, [u.id]: false })), 4000);
    }
    setFixtures((m) => ({ ...m, [u.id]: { ...m[u.id], ...u } }));
  }, ids.length > 0);

  // 띄운 경기가 없어지면 "항상 위" 창도 닫기
  useEffect(() => { if (!ids.length && pip) pip.close(); }, [ids.length, pip]);

  /** 제목 줄 끌어서 옮기기 (화면 밖으로는 못 나가게) */
  const startDrag = (e) => {
    if (e.button !== 0 || e.target.closest('button')) return;
    const box = boxRef.current.getBoundingClientRect();
    const dx = e.clientX - box.left;
    const dy = e.clientY - box.top;
    const move = (ev) => {
      const x = Math.min(Math.max(8, ev.clientX - dx), window.innerWidth - box.width - 8);
      const y = Math.min(Math.max(8, ev.clientY - dy), window.innerHeight - box.height - 8);
      boxRef.current.style.left = `${x}px`;
      boxRef.current.style.top = `${y}px`;
      boxRef.current.style.bottom = 'auto';
    };
    const up = (ev) => {
      window.removeEventListener('pointermove', move);
      window.removeEventListener('pointerup', up);
      const x = Math.min(Math.max(8, ev.clientX - dx), window.innerWidth - box.width - 8);
      const y = Math.min(Math.max(8, ev.clientY - dy), window.innerHeight - box.height - 8);
      setPosition({ x: x / window.innerWidth, y: y / window.innerHeight });
    };
    window.addEventListener('pointermove', move);
    window.addEventListener('pointerup', up);
  };

  /** "항상 위" 창으로 꺼내기 (크롬 · 엣지) */
  const openPip = async () => {
    try {
      const w = await window.documentPictureInPicture.requestWindow({ width: 360, height: 70 + ids.length * 76 });
      copyStyles(w);
      w.document.title = 'FC1878 실시간 스코어';
      w.document.body.className = 'mini-pip-body';
      w.addEventListener('pagehide', () => setPip(null));
      setPip(w);
    } catch {
      /* 사용자가 막았거나 지원하지 않음 → 그대로 페이지 안에 */
    }
  };

  if (!ids.length) return null;
  const list = ids.map((id) => fixtures[id]).filter(Boolean);
  const liveCount = list.filter((f) => f.status === 'LIVE').length;

  const content = (
    <>
      <div className="mini-score__head" onPointerDown={pip ? undefined : startDrag}>
        {/* 다른 창으로 꺼냈을 때는 어느 사이트 창인지 알 수 있게 FC1878 로고 */}
        {pip && (
          <span className="mini-score__brand">
            <LogoMark size={24} />
            <LogoText className="mini-score__brand-text" />
          </span>
        )}
        <strong>실시간 스코어</strong>
        {liveCount > 0 && <span className="mini-score__live">LIVE {liveCount}</span>}
        <span className="mini-score__tools">
          {!pip && pipSupported() && (
            <button type="button" onClick={openPip} title="다른 프로그램 위에도 보이는 작은 창으로 꺼내기" aria-label="항상 위 창으로 꺼내기">⧉</button>
          )}
          {pip && <button type="button" onClick={() => pip.close()} title="사이트 화면으로 돌려놓기" aria-label="사이트 화면으로 돌려놓기">⤓</button>}
          {!pip && (
            <button type="button" onClick={() => setCollapsed(!collapsed)} aria-expanded={!collapsed}
                    aria-label={collapsed ? '펼치기' : '접기'} title={collapsed ? '펼치기' : '접기'}>{collapsed ? '▴' : '▾'}</button>
          )}
        </span>
      </div>
      {(pip || !collapsed) && (
        <div className="mini-score__list">
          {list.length === 0 && <p className="muted small mini-score__empty">불러오는 중…</p>}
          {list.map((f) => <MiniMatch key={f.id} f={f} flash={flash[f.id]} onClose={() => unpinFixture(f.id)} />)}
        </div>
      )}
    </>
  );

  // "항상 위" 창이 열려 있으면 그 창에 그림 (사이트 화면 구석에는 안 보임)
  if (pip) return createPortal(<div className="mini-score is-pip">{content}</div>, pip.document.body);

  const style = pos ? { left: `${pos.x * 100}vw`, top: `${pos.y * 100}vh`, bottom: 'auto' } : undefined;
  return (
    <aside ref={boxRef} className={'mini-score' + (collapsed ? ' is-collapsed' : '')} style={style} aria-label="실시간 스코어 작은 창">
      {content}
    </aside>
  );
}
