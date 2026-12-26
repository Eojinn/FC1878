import { useLayoutEffect } from 'react';
import { useLocation, useNavigationType } from 'react-router-dom';

/**
 * 다른 화면으로 넘어가면 맨 위로 올려 줌 (화면은 안 그리고 스크롤만 맞춤).
 * - 주소의 경로(pathname)가 바뀔 때만: 같은 화면 안에서 탭 · 필터(?type= 등)만 바뀌면 보던 위치 그대로
 * - 뒤로 / 앞으로 가기(POP)는 브라우저가 보던 위치를 되살리게 그대로 둠
 * - #이동 주소(예: /dictionary#term-offside)는 그 화면이 직접 그 위치로 옮기므로 그대로 둠
 */
export default function ScrollToTop() {
  const { pathname, hash } = useLocation();
  const navType = useNavigationType();

  useLayoutEffect(() => {
    if (navType === 'POP' || hash) return;
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' });
    // 경로가 바뀔 때만 실행 (navType · hash 는 그 순간의 값만 보면 됨)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pathname]);

  return null;
}
