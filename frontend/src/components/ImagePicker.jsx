import { useRef, useState } from 'react';
import { api } from '../api/api';

/*
 * 글쓰기 이미지 첨부: 고르면 바로 서버에 올리고(미리보기 + 진행 표시), 주소 목록을 부모에게 알려 줌.
 * 최대 5장, 장당 5MB, JPG · PNG · GIF · WEBP. 순서 바꾸기(←→) · 빼기(✕)
 */

export const MAX_IMAGES = 5;
const MAX_BYTES = 5 * 1024 * 1024;
const TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'];

/** 글쓰기 이미지 첨부 (최대 5장, 장당 5MB, 순서 바꾸기, 첫 장이 대표 이미지) */
export default function ImagePicker({ urls, onChange }) {
  const [pending, setPending] = useState([]); // 올리는 중: [{ key, preview }]
  const [error, setError] = useState('');
  const inputRef = useRef(null);
  const left = MAX_IMAGES - urls.length - pending.length;

  /** 고른 파일 올리기: 형식 · 크기 · 개수를 먼저 확인하고, 올리는 동안 미리보기를 보여 줌 */
  const pick = async (fileList) => {
    setError('');
    const files = Array.from(fileList || []);
    if (!files.length) return;
    const problems = [];
    const ok = files.filter((f) => {
      if (!TYPES.includes(f.type)) { problems.push(`${f.name}: JPG · PNG · GIF · WEBP 만 올릴 수 있어요`); return false; }
      if (f.size > MAX_BYTES) { problems.push(`${f.name}: 5MB 보다 커요`); return false; }
      return true;
    });
    if (ok.length > left) problems.push(`이미지는 ${MAX_IMAGES}장까지예요. ${ok.length - left}장은 빼고 올렸어요`);
    const todo = ok.slice(0, Math.max(0, left)).map((f, i) => ({ key: `${Date.now()}-${i}`, file: f, preview: URL.createObjectURL(f) }));
    setPending((p) => [...p, ...todo]);

    // 순서대로 하나씩 올림 (고른 순서 유지)
    let next = urls;
    for (const t of todo) {
      try {
        const { url } = await api.uploadImage(t.file);
        next = [...next, url];
        onChange(next);
      } catch (e) {
        problems.push(`${t.file.name}: ${e.message}`);
      } finally {
        URL.revokeObjectURL(t.preview);
        setPending((p) => p.filter((x) => x.key !== t.key));
      }
    }
    if (problems.length) setError(problems.join('\n'));
    if (inputRef.current) inputRef.current.value = '';
  };

  /** 이미지 순서 바꾸기 (d: -1 앞으로, +1 뒤로) */
  const move = (i, d) => {
    const next = [...urls];
    [next[i], next[i + d]] = [next[i + d], next[i]];
    onChange(next);
  };

  return (
    <div className="image-picker">
      <div className="image-picker__head">
        <span>이미지 <span className="muted small">{urls.length} / {MAX_IMAGES} · 장당 5MB · JPG · PNG · GIF · WEBP</span></span>
        <label className={'btn btn--ghost btn--sm' + (left <= 0 ? ' is-disabled' : '')} aria-disabled={left <= 0}>
          + 사진 추가
          <input ref={inputRef} type="file" accept={TYPES.join(',')} multiple hidden disabled={left <= 0}
                 onChange={(e) => pick(e.target.files)} />
        </label>
      </div>
      {(urls.length > 0 || pending.length > 0) && (
        <ul className="image-picker__list">
          {urls.map((u, i) => (
            <li key={u} className="image-picker__item">
              <img src={u} alt={`첨부 이미지 ${i + 1}`} />
              {i === 0 && <span className="image-picker__cover">대표</span>}
              <div className="image-picker__tools">
                <button type="button" aria-label="앞으로" disabled={i === 0} onClick={() => move(i, -1)}>←</button>
                <button type="button" aria-label="뒤로" disabled={i === urls.length - 1} onClick={() => move(i, 1)}>→</button>
                <button type="button" aria-label="빼기" onClick={() => onChange(urls.filter((x) => x !== u))}>✕</button>
              </div>
            </li>
          ))}
          {pending.map((p) => (
            <li key={p.key} className="image-picker__item is-uploading" aria-busy="true">
              <img src={p.preview} alt="" />
              <span className="image-picker__spinner" aria-label="올리는 중" />
            </li>
          ))}
        </ul>
      )}
      {error && <p className="error-text small image-picker__error" role="alert">{error}</p>}
    </div>
  );
}
