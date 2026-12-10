import { MAX_PINNED, pinFixture, unpinFixture, useMiniScore } from '../utils/miniScore';

/** 경기 상세의 "작은 창으로 띄우기" (다른 화면에서도 화면 구석에 이 경기 스코어가 보임) */
export default function MiniScoreButton({ fixture }) {
  const { ids } = useMiniScore();
  const on = ids.includes(fixture.id);
  return (
    <button type="button" className={'alert-btn' + (on ? ' is-on' : '')} aria-pressed={on}
            title={on ? '작은 스코어 창에서 내리기' : `다른 화면에서도 스코어를 보이게 (최대 ${MAX_PINNED}경기)`}
            onClick={() => (on ? unpinFixture(fixture.id) : pinFixture(fixture.id))}>
      {on ? '📌 작은 창에 띄우는 중' : '📌 작은 창으로 띄우기'}
    </button>
  );
}
