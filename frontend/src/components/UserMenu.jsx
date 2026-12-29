import { useEffect, useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import Emblem from './Emblem';
import MemberBadge from './MemberBadge';

/**
 * 헤더 오른쪽의 내 계정 메뉴: 닉네임 칸(내 팀 엠블럼 · 닉네임 · 단 뱃지 · 포인트 ▾)을 누르면
 * 내 정보 · 뱃지 상점 · 내 예측 기록 · 설정 · (관리자) · 로그아웃이 펼쳐짐.
 * 바깥을 누르거나 Esc · 다른 화면으로 이동하면 닫힘, 위 · 아래 화살표로 항목 사이 이동
 */
export default function UserMenu({ user, onLogout }) {
  const [open, setOpen] = useState(false);
  const wrapRef = useRef(null);
  const btnRef = useRef(null);
  const menuRef = useRef(null);
  const location = useLocation();

  // 다른 화면(또는 #뱃지 상점)으로 가면 닫기
  useEffect(() => { setOpen(false); }, [location.pathname, location.hash]);

  // 열려 있는 동안: 바깥을 누르면 닫기, 열자마자 첫 항목에 포커스
  useEffect(() => {
    if (!open) return undefined;
    const onDown = (e) => { if (wrapRef.current && !wrapRef.current.contains(e.target)) setOpen(false); };
    document.addEventListener('pointerdown', onDown);
    menuRef.current?.querySelector('[role="menuitem"]')?.focus();
    return () => document.removeEventListener('pointerdown', onDown);
  }, [open]);

  /** 메뉴 안 키보드: Esc 닫기(버튼으로 포커스 돌려줌), 위 · 아래 · Home · End 로 항목 이동 */
  const onMenuKey = (e) => {
    const items = [...(menuRef.current?.querySelectorAll('[role="menuitem"]') || [])];
    const i = items.indexOf(document.activeElement);
    const go = (n) => { e.preventDefault(); items[(n + items.length) % items.length]?.focus(); };
    if (e.key === 'Escape') { e.preventDefault(); setOpen(false); btnRef.current?.focus(); }
    else if (e.key === 'ArrowDown') go(i + 1);
    else if (e.key === 'ArrowUp') go(i - 1);
    else if (e.key === 'Home') go(0);
    else if (e.key === 'End') go(items.length - 1);
    else if (e.key === 'Tab') setOpen(false);
  };

  const wallet = user.walletPoint ?? user.point;

  return (
    <div className="user-menu" ref={wrapRef}>
      <button type="button" ref={btnRef} className={'user-chip' + (open ? ' is-open' : '')}
              aria-haspopup="menu" aria-expanded={open} aria-controls="user-menu-list"
              onClick={() => setOpen((v) => !v)}
              onKeyDown={(e) => { if (e.key === 'ArrowDown' && !open) { e.preventDefault(); setOpen(true); } }}>
        {user.favoriteTeamLogo && <Emblem src={user.favoriteTeamLogo} name={user.favoriteTeamName} size={22} />}
        <span className="user-chip__name">{user.nickname}<MemberBadge badge={user.badge} /></span>
        <span className="user-chip__point">{user.point.toLocaleString()}P</span>
        <svg className="user-chip__caret" width="12" height="12" viewBox="0 0 12 12" aria-hidden="true">
          <path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </button>

      {open && (
        <div id="user-menu-list" className="user-menu__panel" role="menu" aria-label="내 계정" ref={menuRef} onKeyDown={onMenuKey}>
          <div className="user-menu__head">
            <strong>{user.nickname}<MemberBadge badge={user.badge} /></strong>
            <span className="muted small">
              랭킹 포인트 <b className="num">{user.point.toLocaleString()}P</b> · 쓸 수 있는 <b className="num">{wallet.toLocaleString()}P</b>
            </span>
          </div>
          <Link role="menuitem" to="/me" className="user-menu__item">내 정보</Link>
          <Link role="menuitem" to="/me#badges" className="user-menu__item">
            뱃지 상점<span className="user-menu__hint">{user.badge ? user.badge.emoji : '새 뱃지'}</span>
          </Link>
          <Link role="menuitem" to="/predict/me" className="user-menu__item">내 예측 기록</Link>
          <Link role="menuitem" to="/me/settings" className="user-menu__item">설정</Link>
          {user.role === 'ADMIN' && <Link role="menuitem" to="/admin" className="user-menu__item is-admin">관리자</Link>}
          <div className="user-menu__sep" role="separator" />
          <button type="button" role="menuitem" className="user-menu__item is-logout" onClick={() => { setOpen(false); onLogout(); }}>
            로그아웃
          </button>
        </div>
      )}
    </div>
  );
}
