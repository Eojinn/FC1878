/* 순위 화면 "통계 → 선수 기록"의 기록 종류 */

/** 기본 기록 (football-data.org 득점 순위, 지난 대회 기록도 있음) */
export const BASIC_RECORDS = [
  { key: 'goals', label: '득점' },
  { key: 'assists', label: '도움' },
  { key: 'points', label: '공격포인트' },
];

/** 세부 기록 종류 (key 는 서버 type 값) */
export const DETAIL_RECORDS = [
  { key: 'rating', label: '평점', unit: '' },
  { key: 'tackles', label: '태클', unit: '회' },
  { key: 'interceptions', label: '가로채기', unit: '회' },
  { key: 'blocks', label: '블록', unit: '회' },
  { key: 'duelsWon', label: '경합 승리', unit: '회' },
  { key: 'dribbles', label: '드리블 성공', unit: '회' },
  { key: 'keyPasses', label: '키패스', unit: '회' },
  { key: 'shotsOn', label: '유효 슈팅', unit: '회' },
  { key: 'saves', label: '선방', unit: '회' },
  { key: 'yellowCards', label: '경고', unit: '장' },
];

/** 세부 기록인지 (API-Football) */
export const isDetailRecord = (key) => DETAIL_RECORDS.some((r) => r.key === key);

/** 주소에 올 수 있는 기록 종류 전부 */
export const ALL_RECORDS = [...BASIC_RECORDS, ...DETAIL_RECORDS].map((r) => r.key);
