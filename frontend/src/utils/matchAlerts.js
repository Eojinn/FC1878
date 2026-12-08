import { useSyncExternalStore } from 'react';

/*
 * 경기 알림 (브라우저 알림) 설정 · 보낸 알림 기록. 이 브라우저(localStorage)에만 저장
 * - 내 팀 경기 + 직접 "알림 받기" 한 경기
 * - 사이트 탭이 하나라도 열려 있을 때만 알림이 옴 (서버 푸시가 아니라 실시간 스코어 연결로 받음)
 */

const KEY = 'fc1878.alerts.v1';
const SENT_KEY = 'fc1878.alerts.sent.v1';
const CHANGE = 'fc1878:alerts';
const MAX_SENT = 300;
const KEEP_FOLLOW_MS = 2 * 86400 * 1000;   // 킥오프 이틀 지난 경기는 목록에서 정리
export const MAX_FOLLOW = 30;
export const SOON_MINUTES = 10;

export const ALERT_EVENTS = [
  { key: 'kickoffSoon', label: `킥오프 ${SOON_MINUTES}분 전` },
  { key: 'kickoff', label: '경기 시작' },
  { key: 'goal', label: '골' },
  { key: 'final', label: '경기 종료' },
];

const DEFAULTS = {
  enabled: false,
  favoriteTeam: true,
  events: { kickoffSoon: true, kickoff: true, goal: true, final: true },
  fixtures: {},            // { [id]: { label, kickoffAt } }
};

/** 서버 시각(한국 시간, 시간대 없음) → Date */
export const kstDate = (dt) => new Date(dt.length <= 16 ? `${dt}:00+09:00` : `${dt.slice(0, 19)}+09:00`);

/** 이 브라우저가 알림을 지원하는지 */
export const supported = () => typeof window !== 'undefined' && 'Notification' in window;
/** 알림 권한 상태 (granted 허용 / denied 거부 / default 아직 안 물음) */
export const permission = () => (supported() ? Notification.permission : 'unsupported');

/** 저장된 알림 설정 원문 읽기 */
function read() {
  try { return localStorage.getItem(KEY); } catch { return null; }
}

/** 알림 설정 원문을 객체로 (지난 경기 알림은 정리, 빠진 값은 기본값) */
function parse(raw) {
  let v = null;
  try { v = raw ? JSON.parse(raw) : null; } catch { v = null; }
  const now = Date.now();
  const fixtures = Object.fromEntries(Object.entries(v?.fixtures ?? {})
    .filter(([, f]) => !f?.kickoffAt || kstDate(f.kickoffAt).getTime() > now - KEEP_FOLLOW_MS));
  return { ...DEFAULTS, ...v, events: { ...DEFAULTS.events, ...v?.events }, fixtures };
}

let cache = { raw: undefined, value: DEFAULTS };
/** 알림 설정 불러오기 (원문이 그대로면 캐시 사용) */
export function loadAlerts() {
  const raw = read();
  if (raw !== cache.raw) cache = { raw, value: parse(raw) };
  return cache.value;
}

/** 알림 설정 저장하고 이 탭의 화면들에게 바뀌었다고 알림 */
export function saveAlerts(next) {
  try { localStorage.setItem(KEY, JSON.stringify(next)); } catch { /* 저장 공간이 막힌 브라우저 */ }
  window.dispatchEvent(new Event(CHANGE));
}

/** 알림 설정 일부만 바꾸기 */
export const updateAlerts = (patch) => saveAlerts({ ...loadAlerts(), ...patch });

/** 알림 설정이 바뀌면 onChange 실행 (같은 탭 · 다른 탭 모두). 구독을 끊는 함수를 돌려줌 */
function subscribe(onChange) {
  /** 다른 탭에서 알림 설정을 바꿨을 때 */
  const onStorage = (e) => { if (e.key === KEY) onChange(); };
  window.addEventListener(CHANGE, onChange);
  window.addEventListener('storage', onStorage);   // 다른 탭에서 바꾼 것도 반영
  return () => { window.removeEventListener(CHANGE, onChange); window.removeEventListener('storage', onStorage); };
}

/** 알림 설정 (바뀌면 다시 그림) */
export const useAlerts = () => useSyncExternalStore(subscribe, loadAlerts, () => DEFAULTS);

/** 알림 켜기: 브라우저 권한을 묻고 허용되면 켬. @return 'granted' | 'denied' | 'default' | 'unsupported' */
export async function enableAlerts() {
  if (!supported()) return 'unsupported';
  let p = Notification.permission;
  if (p === 'default') p = await Notification.requestPermission();
  if (p === 'granted') updateAlerts({ enabled: true });
  return p;
}

/** 알림에 쓸 경기 이름 ("토트넘 vs 아스널") */
export const fixtureLabel = (f) => `${f.home.name} vs ${f.away.name}`;

/** 이 경기 알림을 켰는지 */
export const isFollowing = (alerts, id) => Boolean(alerts.fixtures[id]);

/** 경기 알림 받기 / 끄기. @return 켜졌으면 true */
export function toggleFixture(f) {
  const a = loadAlerts();
  const fixtures = { ...a.fixtures };
  if (fixtures[f.id]) {
    delete fixtures[f.id];
    saveAlerts({ ...a, fixtures });
    return false;
  }
  const ids = Object.keys(fixtures);
  if (ids.length >= MAX_FOLLOW) delete fixtures[ids[0]];
  fixtures[f.id] = { label: fixtureLabel(f), kickoffAt: f.kickoffAt };
  saveAlerts({ ...a, fixtures });
  return true;
}

// ===== 보낸 알림 기록 (새로고침 · 여러 탭에서 같은 알림이 두 번 오지 않게) =====

/** 이미 보낸 알림 기록 (여러 탭이 같은 알림을 두 번 띄우지 않게) */
function sentList() {
  try { return JSON.parse(localStorage.getItem(SENT_KEY)) ?? []; } catch { return []; }
}

/** 처음 보내는 알림이면 기록하고 true */
export function claim(key) {
  const list = sentList();
  if (list.includes(key)) return false;
  list.push(key);
  try { localStorage.setItem(SENT_KEY, JSON.stringify(list.slice(-MAX_SENT))); } catch { /* ignore */ }
  return true;
}

/** 브라우저 알림 띄우기. 누르면 onClick (같은 tag 는 새 알림으로 바뀜) */
export function notify(title, body, { tag, onClick } = {}) {
  if (permission() !== 'granted') return null;
  try {
    const n = new Notification(title, { body, tag, icon: '/favicon-32.png', badge: '/favicon-32.png' });
    n.onclick = () => { window.focus(); onClick?.(); n.close(); };
    return n;
  } catch {
    return null;   // 일부 모바일 브라우저는 페이지에서 바로 알림을 만들 수 없음
  }
}

/** 이전 상태 → 새 상태에서 생긴 일 (kickoff · goal · final). 처음 본 경기(prev 없음)는 없음 */
export function eventsBetween(prev, next) {
  if (!prev) return [];
  const out = [];
  if (prev.status === 'SCHEDULED' && next.status === 'LIVE') out.push('kickoff');
  const before = (prev.homeScore ?? 0) + (prev.awayScore ?? 0);
  const after = (next.homeScore ?? 0) + (next.awayScore ?? 0);
  const finished = prev.status !== 'FINISHED' && next.status === 'FINISHED';
  // 끝나면서 들어온 골은 종료 알림의 스코어로 (알림 두 개가 겹치지 않게)
  if (next.status === 'LIVE' && after > before) out.push('goal');
  if (finished) out.push('final');
  return out;
}

/** "토트넘 1 - 0 아스널" 같은 스코어 글자 */
const score = (f) => `${f.home.name} ${f.homeScore ?? 0} - ${f.awayScore ?? 0} ${f.away.name}`;

/** 알림 문구 */
export function messageFor(event, prev, f) {
  switch (event) {
    case 'kickoffSoon': {
      const min = Math.max(1, Math.round((kstDate(f.kickoffAt).getTime() - Date.now()) / 60000));
      return { title: `⏰ ${min}분 뒤 킥오프`, body: `${fixtureLabel(f)}${f.league?.name ? ` · ${f.league.name}` : ''}` };
    }
    case 'kickoff':
      return { title: '🟢 킥오프!', body: `${fixtureLabel(f)} 경기가 시작됐어요` };
    case 'goal': {
      const homeGoal = (f.homeScore ?? 0) > (prev?.homeScore ?? 0);
      const awayGoal = (f.awayScore ?? 0) > (prev?.awayScore ?? 0);
      const who = homeGoal && !awayGoal ? f.home.name : awayGoal && !homeGoal ? f.away.name : '';
      return { title: `⚽ 골!${who ? ` ${who}` : ''}`, body: `${score(f)}${f.elapsed ? ` · ${f.elapsed}'` : ''}` };
    }
    case 'final':
      return { title: '🏁 경기 종료', body: score(f) };
    default:
      return null;
  }
}
