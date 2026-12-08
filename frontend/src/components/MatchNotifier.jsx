import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api/api';
import { useAuth } from '../auth/AuthContext';
import { useLiveScores } from '../hooks/useLiveScores';
import { kstToday } from '../utils/format';
import {
  SOON_MINUTES, claim, eventsBetween, kstDate, messageFor, notify, permission, useAlerts,
} from '../utils/matchAlerts';

/*
 * 경기 알림 (화면에는 안 보임). 사이트 탭이 열려 있는 동안
 * 내 팀 경기 · 알림 받기 한 경기의 킥오프 10분 전 · 시작 · 골 · 종료를 브라우저 알림으로 보냄
 * - 실시간 스코어(/topic/live)로 받은 새 상태를 직전 상태와 비교해서 생긴 일을 찾음
 * - 직전 상태는 켤 때 · 10분마다 경기 정보를 불러와 채움
 */

const RELOAD_MS = 10 * 60 * 1000;
const SOON_CHECK_MS = 30 * 1000;

/** 화면에 보이지 않는 경기 알림 담당. 실시간 스코어를 받아 킥오프 · 골 · 종료 등을 브라우저 알림으로 띄움 */
export default function MatchNotifier() {
  const alerts = useAlerts();
  const { user } = useAuth();
  const navigate = useNavigate();
  const active = alerts.enabled && permission() === 'granted';
  const favId = alerts.favoriteTeam ? user?.favoriteTeamId ?? null : null;
  const followKey = Object.keys(alerts.fixtures).sort().join(',');

  const known = useRef(new Map());      // 경기 id → 마지막으로 본 상태
  const settings = useRef({ alerts, favId });
  useEffect(() => { settings.current = { alerts, favId }; });

  /** 알림을 받는 경기인지 (알림 켠 경기이거나 좋아하는 팀 경기) */
  const watching = (f) => {
    const { alerts: a, favId: fav } = settings.current;
    return Boolean(a.fixtures[f.id]) || (fav != null && (f.home?.id === fav || f.away?.id === fav));
  };

  /** 알림 한 번 띄우기 (같은 알림이 여러 탭에서 겹치지 않게) */
  const fire = (event, prev, f) => {
    if (!settings.current.alerts.events[event]) return;
    const key = `${f.id}:${event}:${event === 'goal' ? `${f.homeScore}-${f.awayScore}` : ''}`;
    if (!claim(key)) return;
    const msg = messageFor(event, prev, f);
    if (msg) notify(msg.title, msg.body, { tag: `fc1878-${f.id}`, onClick: () => navigate(`/fixtures/${f.id}`) });
  };

  const checkSoon = (f, now = Date.now()) => {
    if (f.status !== 'SCHEDULED' || !f.kickoffAt || !watching(f)) return;
    const left = kstDate(f.kickoffAt).getTime() - now;
    if (left > 0 && left <= SOON_MINUTES * 60 * 1000) fire('kickoffSoon', null, f);
  };

  /** 경기 변경 하나 처리: 이전 상태와 비교해 생긴 일(골 등)마다 알림 */
  const handle = (f) => {
    if (!f?.id || !watching(f)) return;
    const prev = known.current.get(f.id);
    known.current.set(f.id, f);
    eventsBetween(prev, f).forEach((e) => fire(e, prev, f));
    checkSoon(f);
  };

  // 지켜볼 경기의 지금 상태 불러오기 (내 팀 오늘 · 내일 경기 + 알림 받기 한 경기)
  useEffect(() => {
    if (!active) return undefined;
    let alive = true;
    const load = async () => {
      const list = [];
      if (favId != null) {
        for (const date of [kstToday(0), kstToday(1)]) {
          try { (await api.fixtures({ date, teamId: favId })).forEach((g) => list.push(...g.fixtures)); } catch { /* 다음에 다시 */ }
        }
      }
      for (const id of followKey ? followKey.split(',') : []) {
        try { list.push(await api.fixture(id)); } catch { /* 지워진 경기 */ }
      }
      if (alive) list.forEach(handle);
    };
    load();
    const timer = setInterval(load, RELOAD_MS);
    return () => { alive = false; clearInterval(timer); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [active, favId, followKey]);

  // 킥오프 10분 전
  useEffect(() => {
    if (!active) return undefined;
    const timer = setInterval(() => {
      const now = Date.now();
      known.current.forEach((f) => checkSoon(f, now));
    }, SOON_CHECK_MS);
    return () => clearInterval(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [active]);

  useLiveScores(handle, active);
  return null;
}
