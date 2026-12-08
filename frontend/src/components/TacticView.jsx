import { useMemo, useRef } from 'react';
import TacticPitch from './TacticPitch';

/* 읽기 전용 전술판 (공유 보기 · 게시글). 선수 · 공 · 그림을 그대로 보여 주고 아무것도 움직이지 않음 */

const COLORS = ['#FFFFFF', '#FFE45C', '#FF4D63', '#5CC8FF'];
/** 아무것도 안 하는 함수 (읽기 전용이라 바꾸는 동작이 필요 없을 때) */
const noop = () => {};

/** 전술판 읽기 전용 보기 (공유 페이지 · 게시글 · 이미지 저장용) */
export default function TacticView({ board, showNames = true, svgRef }) {
  const presentRef = useRef(board);
  presentRef.current = board;
  const history = useMemo(() => ({
    state: board, presentRef, set: noop, replace: noop, checkpoint: noop, dropCheckpointIfUnchanged: noop,
  }), [board]);
  // 그림에 쓴 색이 기본 색 밖이면 화살표 머리 표시용으로 추가
  const colors = useMemo(() => Array.from(new Set([...COLORS, ...(board?.drawings ?? []).map((d) => d.color)])), [board]);
  if (!board?.teams) return null;
  return (
    <div className="tactic-view">
      <TacticPitch ref={svgRef} board={board} tool="view" color={COLORS[0]} colors={colors}
                   showNames={showNames} selected={null} onSelect={noop} history={history} />
    </div>
  );
}
