/*
 * 월드컵 역대 결승 기록 (1930 ~ 2026).
 * 지난 대회 결과는 바뀌지 않으므로 직접 적어 둠. 다음 대회(2030)부터는
 * 대진표의 결승 결과로 자동으로 한 줄이 더해짐 (ChampionsHistory 참고)
 *
 * code: 국기 이미지(flagcdn.com)용 국가 코드. 서독은 독일(de)과 같은 나라로 셈
 * score: 우승 팀 기준 결승 점수. aet = 연장, pen = 승부차기
 */

/** 국가 코드 → 한글 이름 */
export const NATIONS = {
  uy: '우루과이', it: '이탈리아', de: '독일', br: '브라질', 'gb-eng': '잉글랜드', ar: '아르헨티나',
  fr: '프랑스', es: '스페인', nl: '네덜란드', hu: '헝가리', cz: '체코슬로바키아', se: '스웨덴', hr: '크로아티아',
};

/** 서독 시절 우승은 이름만 '서독'으로 표시 */
const WEST_GERMANY = '서독';

export const WORLD_CUP_FINALS = [
  { year: 2026, host: '미국 · 캐나다 · 멕시코', winner: 'es', runnerUp: 'ar', score: '1-0', aet: true },
  { year: 2022, host: '카타르', winner: 'ar', runnerUp: 'fr', score: '3-3', aet: true, pen: '4-2' },
  { year: 2018, host: '러시아', winner: 'fr', runnerUp: 'hr', score: '4-2' },
  { year: 2014, host: '브라질', winner: 'de', runnerUp: 'ar', score: '1-0', aet: true },
  { year: 2010, host: '남아프리카공화국', winner: 'es', runnerUp: 'nl', score: '1-0', aet: true },
  { year: 2006, host: '독일', winner: 'it', runnerUp: 'fr', score: '1-1', aet: true, pen: '5-3' },
  { year: 2002, host: '대한민국 · 일본', winner: 'br', runnerUp: 'de', score: '2-0' },
  { year: 1998, host: '프랑스', winner: 'fr', runnerUp: 'br', score: '3-0' },
  { year: 1994, host: '미국', winner: 'br', runnerUp: 'it', score: '0-0', aet: true, pen: '3-2' },
  { year: 1990, host: '이탈리아', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'ar', score: '1-0' },
  { year: 1986, host: '멕시코', winner: 'ar', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '3-2' },
  { year: 1982, host: '스페인', winner: 'it', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '3-1' },
  { year: 1978, host: '아르헨티나', winner: 'ar', runnerUp: 'nl', score: '3-1', aet: true },
  { year: 1974, host: '서독', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'nl', score: '2-1' },
  { year: 1970, host: '멕시코', winner: 'br', runnerUp: 'it', score: '4-1' },
  { year: 1966, host: '잉글랜드', winner: 'gb-eng', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '4-2', aet: true },
  { year: 1962, host: '칠레', winner: 'br', runnerUp: 'cz', score: '3-1' },
  { year: 1958, host: '스웨덴', winner: 'br', runnerUp: 'se', score: '5-2' },
  { year: 1954, host: '스위스', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'hu', score: '3-2' },
  // 1950년은 결승전 없이 4팀 결선 리그. 마지막 경기(사실상 결승) 결과
  { year: 1950, host: '브라질', winner: 'uy', runnerUp: 'br', score: '2-1', note: '결선 리그' },
  { year: 1938, host: '프랑스', winner: 'it', runnerUp: 'hu', score: '4-2' },
  { year: 1934, host: '이탈리아', winner: 'it', runnerUp: 'cz', score: '2-1', aet: true },
  { year: 1930, host: '우루과이', winner: 'uy', runnerUp: 'ar', score: '4-2' },
];

/** 국기 이미지 주소 */
export const flagUrl = (code) => (code ? `https://flagcdn.com/w80/${code}.png` : null);

/** 결승 결과 글자: "3-3 (연장, 승부차기 4-2)" */
export function finalScoreText(f) {
  const extra = [f.aet && '연장', f.pen && `승부차기 ${f.pen}`, f.note].filter(Boolean);
  return extra.length ? `${f.score} (${extra.join(', ')})` : f.score;
}

/**
 * 나라별 우승 횟수 (많은 순, 같으면 먼저 우승한 순).
 * @return [{ code, name, logoUrl, years:[최근 → 과거] }]
 */
export function titleCounts(finals) {
  const map = new Map();
  for (const f of finals) {
    const key = f.winner || f.winnerName;
    if (!map.has(key)) {
      map.set(key, { code: f.winner, name: NATIONS[f.winner] || f.winnerName, logoUrl: f.winnerLogo || flagUrl(f.winner), years: [] });
    }
    map.get(key).years.push(f.year);
  }
  return [...map.values()].sort((a, b) => b.years.length - a.years.length || Math.min(...a.years) - Math.min(...b.years));
}
