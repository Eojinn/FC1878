import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { kickoffLabel } from '../utils/format';
import {
  ALERT_EVENTS, enableAlerts, loadAlerts, notify, permission, saveAlerts, supported, updateAlerts, useAlerts,
} from '../utils/matchAlerts';

/* 내 정보의 "경기 알림" 설정 (이 브라우저에만 저장) */

const PERMISSION_TEXT = {
  granted: '허용됨',
  denied: '차단됨',
  default: '아직 묻지 않음',
  unsupported: '지원하지 않는 브라우저',
};

/** 마이페이지 경기 알림 설정 (전체 켜기 / 끄기, 받을 알림 종류, 알림 받는 경기 목록, 테스트 알림) */
export default function AlertSettings() {
  const alerts = useAlerts();
  const { user } = useAuth();
  const [perm, setPerm] = useState(permission());
  const [msg, setMsg] = useState('');
  const on = alerts.enabled && perm === 'granted';
  const followed = Object.entries(alerts.fixtures)
    .sort(([, a], [, b]) => (a.kickoffAt ?? '').localeCompare(b.kickoffAt ?? ''));

  /** 알림 전체 켜기 / 끄기 (켤 때 브라우저 권한 요청) */
  const toggle = async () => {
    setMsg('');
    if (on) { updateAlerts({ enabled: false }); return; }
    const p = await enableAlerts();
    setPerm(p);
    if (p === 'denied') setMsg('브라우저에서 알림이 막혀 있어요. 주소창 왼쪽 아이콘 → 알림 → 허용으로 바꾼 뒤 다시 눌러 주세요.');
  };

  /** 받을 알림 종류(킥오프 · 골 · 종료 등) 하나 켜기 / 끄기 */
  const setEvent = (key, value) => updateAlerts({ events: { ...alerts.events, [key]: value } });

  /** 알림 받는 경기 목록에서 하나 빼기 */
  const unfollow = (id) => {
    const a = loadAlerts();
    const fixtures = { ...a.fixtures };
    delete fixtures[id];
    saveAlerts({ ...a, fixtures });
  };

  /** 테스트 알림 보내기 */
  const test = () => {
    const n = notify('⚽ 골! (테스트)', '토트넘 1 - 0 아스널 · 23\'', { tag: 'fc1878-test' });
    setMsg(n ? '테스트 알림을 보냈어요. 안 보이면 컴퓨터의 알림 설정(방해 금지 모드 등)을 확인해 주세요.' : '알림을 보내지 못했어요.');
  };

  return (
    <section className="card side-card alert-settings" id="alerts">
      <div className="side-card__head">
        <h2 className="h3">경기 알림</h2>
        <button type="button" role="switch" aria-checked={on} className={'switch' + (on ? ' is-on' : '')}
                disabled={!supported()} onClick={toggle}>
          <span className="switch__knob" />
          <span className="sr-only">경기 알림</span>
        </button>
      </div>
      <p className="muted small">
        내 팀 경기와 "알림 받기" 한 경기의 킥오프 · 골 · 종료를 브라우저 알림으로 보내 드려요.
        사이트 탭이 하나라도 열려 있을 때만 오고, 경기 정보는 2분마다 갱신돼서 조금 늦을 수 있어요.
      </p>
      <p className="small">브라우저 권한: <strong className={'perm perm--' + perm}>{PERMISSION_TEXT[perm] ?? perm}</strong></p>
      {msg && <p className="muted small" role="status">{msg}</p>}

      {on && (
        <>
          <label className="check-row">
            <input type="checkbox" checked={alerts.favoriteTeam}
                   onChange={(e) => updateAlerts({ favoriteTeam: e.target.checked })} />
            <span>
              내 팀 경기 자동 알림
              {user?.favoriteTeamName ? ` (${user.favoriteTeamName})` : ' (아래에서 좋아하는 팀을 고르면 켜져요)'}
            </span>
          </label>
          <div className="check-group" role="group" aria-label="알림 받을 순간">
            {ALERT_EVENTS.map((e) => (
              <label key={e.key} className="check-chip">
                <input type="checkbox" checked={alerts.events[e.key]} onChange={(ev) => setEvent(e.key, ev.target.checked)} />
                <span>{e.label}</span>
              </label>
            ))}
          </div>

          <div className="alert-follow">
            <h3 className="small muted">알림 받는 경기 ({followed.length})</h3>
            {followed.length === 0 ? (
              <p className="muted small">경기 상세에서 "이 경기 알림 받기"를 누르면 여기에 모여요. <Link to="/fixtures" className="more">경기일정</Link></p>
            ) : (
              <ul>
                {followed.map(([id, f]) => (
                  <li key={id}>
                    <Link to={`/fixtures/${id}`}>{f.label}</Link>
                    <span className="muted small">{f.kickoffAt ? kickoffLabel(f.kickoffAt) : ''}</span>
                    <button type="button" className="link-btn" onClick={() => unfollow(id)}>끄기</button>
                  </li>
                ))}
              </ul>
            )}
          </div>
          <button type="button" className="btn btn--ghost btn--sm" onClick={test}>테스트 알림 보내기</button>
        </>
      )}
    </section>
  );
}
