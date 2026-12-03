import { positionNumber } from '../utils/positionNumber';

/* 등번호: 실제 번호가 있으면 그 번호, 없으면 포지션 대표 번호를 흐리게 (마우스를 올리면 설명) */
export default function ShirtNo({ number, position, role }) {
  if (number != null) return <span className="shirt-no num" title="등번호">{number}</span>;
  const fallback = positionNumber(position, role);
  return (
    <span className="shirt-no num is-position" title="실제 등번호를 아직 몰라서 포지션 대표 번호를 보여 줘요">
      {fallback ?? '-'}
    </span>
  );
}
