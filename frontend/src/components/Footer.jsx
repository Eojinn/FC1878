import { Link } from 'react-router-dom';
import { LogoMark, LogoText } from './Logo';

/** 맨 아래 푸터 (사이트 이름, 서비스 소개 · 약관 · 개인정보처리방침 · 버그 제보 링크, 데이터 출처) */
export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer__inner">
        <div className="footer__brand">
          <span className="logo footer__logo"><LogoMark size={28} /><LogoText /></span>
          <span>축구 팬을 위한 올인원 커뮤니티 · Since 1878</span>
        </div>
        <nav className="footer__links" aria-label="서비스 정보">
          <Link to="/about">서비스 소개</Link>
          <Link to="/terms">이용약관</Link>
          <Link to="/privacy" className="is-strong">개인정보처리방침</Link>
          <Link to="/bug-report">버그 제보</Link>
        </nav>
        <small className="footer__copy">© 2026 FC1878. Football data provided by the Football-Data.org API</small>
      </div>
    </footer>
  );
}
