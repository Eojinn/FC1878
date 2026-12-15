import { useEffect, useRef, useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import Emblem from './Emblem';
import GearIcon from './GearIcon';
import HeaderSearch from './HeaderSearch';
import { LogoMark, LogoText } from './Logo';

const MENU = [
  { to: '/', label: '홈', end: true },
  { to: '/fixtures', label: '경기일정' },
  { to: '/standings', label: '순위' },
  { to: '/stats', label: '통계' },
  { to: '/predict', label: '승부예측' },
  { to: '/ranking', label: '랭킹' },
  { to: '/news', label: '뉴스' },
  { to: '/community', label: '커뮤니티' },
  { to: '/transfers', label: '이적시장' },
  { to: '/overseas', label: '해외파' },
  { to: '/tacticboard', label: '전술판' },
  { to: '/teambuilder', label: '팀빌더' },
  { to: '/dictionary', label: '축구 사전' },
];

/** 스크롤을 이만큼 내리면 "내린 상태"(그림자 · 좁은 화면에서는 윗줄 접기), 이만큼 올라오면 원래대로 */
const SCROLLED_AT = 120;
const UNSCROLLED_AT = 20;

/**
 * 맨 위 헤더 (로고, 검색, 로그인 상태, 메뉴). 스크롤해도 화면 위에 고정됨.
 * 헤더 높이를 CSS 변수 --header-h 로 알려서, 다른 고정 영역(왼쪽 리그 메뉴 등)과 #이동 위치가 헤더 아래로 오게 함
 */
export default function Header() {
  const { user, logout } = useAuth();
  const ref = useRef(null);
  const [scrolled, setScrolled] = useState(false);

  // 헤더 높이 → --header-h (화면 폭 · 로그인 상태에 따라 줄 수가 달라짐)
  useEffect(() => {
    const el = ref.current;
    const apply = () => {
      const root = document.documentElement.style;
      root.setProperty('--header-h', `${el.offsetHeight}px`);
      // 좁은 화면에서 내렸을 때 위로 밀어 올릴 길이 (메뉴 줄 위쪽 = 로고 · 검색 줄 높이)
      root.setProperty('--header-collapse', `${el.querySelector('.gnb')?.offsetTop ?? 0}px`);
    };
    apply();
    const ro = new ResizeObserver(apply);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  // 스크롤 위치에 따라 "내린 상태" (경계에서 깜빡이지 않게 내릴 때와 올릴 때 기준을 다르게)
  useEffect(() => {
    const onScroll = () => setScrolled((was) => (was ? window.scrollY > UNSCROLLED_AT : window.scrollY > SCROLLED_AT));
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  return (
    <header ref={ref} className={'header' + (scrolled ? ' is-scrolled' : '')}>
      <div className="container header__inner">
        <div className="header__top">
          <Link to="/" className="logo">
            <LogoMark size={38} />
            <LogoText />
          </Link>

          <div className="header__actions">
            <HeaderSearch />
            {user ? (
              <>
                {user.role === 'ADMIN' && <Link to="/admin" className="btn btn--ghost admin-link">관리자</Link>}
                <Link to="/me" className="user-chip">
                  {user.favoriteTeamLogo && <Emblem src={user.favoriteTeamLogo} name={user.favoriteTeamName} size={22} />}
                  <span>{user.nickname}</span>
                  <span className="user-chip__point">{user.point.toLocaleString()}P</span>
                </Link>
                <Link to="/me/settings" className="icon-btn" aria-label="설정" title="설정"><GearIcon /></Link>
                <button type="button" className="btn btn--ghost" onClick={logout}>로그아웃</button>
              </>
            ) : (
              <>
                <Link to="/signup" className="btn btn--ghost">회원가입</Link>
                <Link to="/login" className="btn btn--primary">로그인</Link>
              </>
            )}
          </div>
        </div>

        <nav className="gnb" aria-label="주 메뉴">
          {MENU.map((m) => (
            <NavLink key={m.to} to={m.to} end={m.end}
                     className={({ isActive }) => 'gnb__link' + (isActive ? ' is-active' : '')}>
              {m.label}
            </NavLink>
          ))}
        </nav>
      </div>
    </header>
  );
}
