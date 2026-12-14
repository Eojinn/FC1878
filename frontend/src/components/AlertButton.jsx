import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { enableAlerts, isFollowing, loadAlerts, permission, toggleFixture, useAlerts } from '../utils/matchAlerts';

/* 경기 상세의 "이 경기 알림 받기" (처음 누르면 브라우저 알림 권한을 물음) */

const DENIED = '브라우저에서 알림이 막혀 있어요. 주소창 왼쪽 아이콘 → 알림 → 허용으로 바꾼 뒤 다시 눌러 주세요.';

/** 경기 알림 받기 / 끄기 버튼 (처음 누르면 브라우저 알림 권한을 물어봄) */
export default function AlertButton({ fixture }) {
  const alerts = useAlerts();
  const { user } = useAuth();
  const [msg, setMsg] = useState('');
  const ready = alerts.enabled && permission() === 'granted';
  const on = ready && isFollowing(alerts, fixture.id);
  const myTeam = ready && alerts.favoriteTeam && user?.favoriteTeamId != null
    && (fixture.home.id === user.favoriteTeamId || fixture.away.id === user.favoriteTeamId);

  /** 버튼 클릭: 알림이 꺼져 있으면 먼저 켜고, 이 경기 알림을 켜거나 끔 */
  const click = async () => {
    setMsg('');
    if (!ready) {
      const p = await enableAlerts();
      if (p === 'denied') { setMsg(DENIED); return; }
      if (p === 'unsupported') { setMsg('이 브라우저는 알림을 지원하지 않아요.'); return; }
      if (p !== 'granted') return;
      if (isFollowing(loadAlerts(), fixture.id)) { setMsg('알림을 켰어요.'); return; }
    }
    const nowOn = toggleFixture(fixture);
    setMsg(nowOn ? '킥오프 10분 전 · 시작 · 골 · 종료를 알려 드릴게요.' : '이 경기 알림을 껐어요.');
  };

  return (
    <div className="alert-btn-wrap">
      {myTeam && !on ? (
        <span className="alert-btn is-on is-static">🔔 내 팀 경기라 자동으로 알려 드려요</span>
      ) : (
        <button type="button" className={'alert-btn' + (on ? ' is-on' : '')} aria-pressed={on} onClick={click}>
          {on ? '🔔 알림 받는 중' : '🔕 이 경기 알림 받기'}
        </button>
      )}
      {msg && (
        <p className="muted small" role="status">
          {msg} {msg !== DENIED && <Link to="/me/settings#alerts" className="more">알림 설정</Link>}
        </p>
      )}
    </div>
  );
}
