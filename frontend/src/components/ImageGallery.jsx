import { useCallback, useEffect, useState } from 'react';

/* 게시글 상세 이미지: 한 장이면 크게, 여러 장이면 격자. 누르면 크게 보기 (←→ · Esc) */

/** 게시글 이미지 격자. 누르면 크게 보기 (← → 로 넘기기, Esc 로 닫기) */
export default function ImageGallery({ images }) {
  const [open, setOpen] = useState(null); // 크게 보는 이미지 번호
  const close = useCallback(() => setOpen(null), []);

  useEffect(() => {
    if (open == null) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') close();
      if (e.key === 'ArrowRight') setOpen((i) => Math.min(i + 1, images.length - 1));
      if (e.key === 'ArrowLeft') setOpen((i) => Math.max(i - 1, 0));
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, images.length, close]);

  if (!images?.length) return null;
  return (
    <>
      <div className={'gallery gallery--' + Math.min(images.length, 3)}>
        {images.map((src, i) => (
          <button key={src} type="button" className="gallery__item" onClick={() => setOpen(i)} aria-label={`이미지 ${i + 1} 크게 보기`}>
            <img src={src} alt={`첨부 이미지 ${i + 1}`} loading="lazy" />
          </button>
        ))}
      </div>
      {open != null && (
        <div className="lightbox" role="dialog" aria-modal="true" aria-label="이미지 크게 보기" onClick={close}>
          <img src={images[open]} alt={`첨부 이미지 ${open + 1}`} onClick={(e) => e.stopPropagation()} />
          {images.length > 1 && (
            <>
              <button type="button" className="lightbox__nav lightbox__nav--prev" aria-label="이전 이미지" disabled={open === 0}
                      onClick={(e) => { e.stopPropagation(); setOpen(open - 1); }}>‹</button>
              <button type="button" className="lightbox__nav lightbox__nav--next" aria-label="다음 이미지" disabled={open === images.length - 1}
                      onClick={(e) => { e.stopPropagation(); setOpen(open + 1); }}>›</button>
              <span className="lightbox__count">{open + 1} / {images.length}</span>
            </>
          )}
          <button type="button" className="lightbox__close" aria-label="닫기" onClick={close}>✕</button>
        </div>
      )}
    </>
  );
}
