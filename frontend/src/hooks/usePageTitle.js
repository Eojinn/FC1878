import { useEffect } from 'react';

/** 기본 탭 제목 (index.html 의 <title> 과 같게) */
export const DEFAULT_TITLE = 'FC1878 · 축구 팬 커뮤니티';

/**
 * 브라우저 탭 제목을 "{title} · FC1878" 로 바꿈 (title 이 없으면 기본 제목).
 * 화면을 떠나면 기본 제목으로 되돌려서, 이 훅을 안 쓰는 화면에 앞 화면 제목이 남지 않게 함.
 * 데이터를 불러오기 전에는 null 을 주면 기본 제목, 불러온 뒤 이름이 들어오면 그 이름으로 바뀜.
 */
export function usePageTitle(title) {
  useEffect(() => {
    document.title = title ? `${title} · FC1878` : DEFAULT_TITLE;
    return () => { document.title = DEFAULT_TITLE; };
  }, [title]);
}
