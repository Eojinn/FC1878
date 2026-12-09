/*
 * 대회별 역대 결승 기록 (월드컵 1930~2026, 챔피언스리그 1956~2026).
 * 지난 결과는 바뀌지 않으므로 직접 적어 둠. 기록에 없는 시즌의 결승이 끝나면
 * 대진표 결과로 한 줄이 자동으로 더해짐 (ChampionsHistory 참고)
 *
 * teams: 키 → { name, flag }. flag는 국기 이미지(flagcdn.com)용 국가 코드 (클럽은 소속 나라 국기)
 * finals: year(대회가 끝난 해), place(개최국 / 결승 도시), winner · runnerUp(teams 키),
 *         score(우승 팀 기준), aet(연장), pen(승부차기), note(기타), winnerName · runnerUpName(이름만 따로 표시할 때)
 */

/** 서독 시절 기록은 이름만 '서독'으로 표시 (우승 횟수는 독일에 합침) */
const WEST_GERMANY = '서독';

const WORLD_CUP = {
  unit: '나라',
  listTitle: '연도별 우승 팀',
  placeLabel: '개최국',
  yearLabel: (y) => String(y),
  seasonToYear: (season) => season,
  note: '서독(1954 ~ 1990)의 우승은 독일 횟수에 포함했어요. 1950년은 결승전 없이 결선 리그로 치러져, 우승을 가른 마지막 경기 결과예요.',
  teams: {
    uy: { name: '우루과이', flag: 'uy' }, it: { name: '이탈리아', flag: 'it' }, de: { name: '독일', flag: 'de' },
    br: { name: '브라질', flag: 'br' }, 'gb-eng': { name: '잉글랜드', flag: 'gb-eng' }, ar: { name: '아르헨티나', flag: 'ar' },
    fr: { name: '프랑스', flag: 'fr' }, es: { name: '스페인', flag: 'es' }, nl: { name: '네덜란드', flag: 'nl' },
    hu: { name: '헝가리', flag: 'hu' }, cz: { name: '체코슬로바키아', flag: 'cz' }, se: { name: '스웨덴', flag: 'se' },
    hr: { name: '크로아티아', flag: 'hr' },
  },
  finals: [
    { year: 2026, place: '미국 · 캐나다 · 멕시코', winner: 'es', runnerUp: 'ar', score: '1-0', aet: true },
    { year: 2022, place: '카타르', winner: 'ar', runnerUp: 'fr', score: '3-3', aet: true, pen: '4-2' },
    { year: 2018, place: '러시아', winner: 'fr', runnerUp: 'hr', score: '4-2' },
    { year: 2014, place: '브라질', winner: 'de', runnerUp: 'ar', score: '1-0', aet: true },
    { year: 2010, place: '남아프리카공화국', winner: 'es', runnerUp: 'nl', score: '1-0', aet: true },
    { year: 2006, place: '독일', winner: 'it', runnerUp: 'fr', score: '1-1', aet: true, pen: '5-3' },
    { year: 2002, place: '대한민국 · 일본', winner: 'br', runnerUp: 'de', score: '2-0' },
    { year: 1998, place: '프랑스', winner: 'fr', runnerUp: 'br', score: '3-0' },
    { year: 1994, place: '미국', winner: 'br', runnerUp: 'it', score: '0-0', aet: true, pen: '3-2' },
    { year: 1990, place: '이탈리아', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'ar', score: '1-0' },
    { year: 1986, place: '멕시코', winner: 'ar', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '3-2' },
    { year: 1982, place: '스페인', winner: 'it', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '3-1' },
    { year: 1978, place: '아르헨티나', winner: 'ar', runnerUp: 'nl', score: '3-1', aet: true },
    { year: 1974, place: '서독', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'nl', score: '2-1' },
    { year: 1970, place: '멕시코', winner: 'br', runnerUp: 'it', score: '4-1' },
    { year: 1966, place: '잉글랜드', winner: 'gb-eng', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '4-2', aet: true },
    { year: 1962, place: '칠레', winner: 'br', runnerUp: 'cz', score: '3-1' },
    { year: 1958, place: '스웨덴', winner: 'br', runnerUp: 'se', score: '5-2' },
    { year: 1954, place: '스위스', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'hu', score: '3-2' },
    { year: 1950, place: '브라질', winner: 'uy', runnerUp: 'br', score: '2-1', note: '결선 리그' },
    { year: 1938, place: '프랑스', winner: 'it', runnerUp: 'hu', score: '4-2' },
    { year: 1934, place: '이탈리아', winner: 'it', runnerUp: 'cz', score: '2-1', aet: true },
    { year: 1930, place: '우루과이', winner: 'uy', runnerUp: 'ar', score: '4-2' },
  ],
};

const CHAMPIONS_LEAGUE = {
  unit: '클럽',
  listTitle: '시즌별 우승 팀',
  placeLabel: '결승 장소',
  // 1955-56 시즌처럼 두 해에 걸쳐서 표시 (year는 결승이 열린 해)
  yearLabel: (y) => `${y - 1}-${String(y).slice(2)}`,
  // football-data의 시즌 번호는 시작한 해 (2025 = 2025-26 시즌)
  seasonToYear: (season) => season + 1,
  note: '1991-92 시즌까지는 유러피언컵, 1992-93 시즌부터 챔피언스리그로 치러졌어요. 1973-74 결승은 1-1 무승부 뒤 재경기 결과예요.',
  teams: {
    rma: { name: '레알 마드리드', flag: 'es' }, bar: { name: '바르셀로나', flag: 'es' }, atm: { name: '아틀레티코 마드리드', flag: 'es' },
    val: { name: '발렌시아', flag: 'es' },
    mil: { name: 'AC 밀란', flag: 'it' }, int: { name: '인테르', flag: 'it' }, juv: { name: '유벤투스', flag: 'it' },
    fio: { name: '피오렌티나', flag: 'it' }, rom: { name: 'AS 로마', flag: 'it' }, sam: { name: '삼프도리아', flag: 'it' },
    bay: { name: '바이에른 뮌헨', flag: 'de' }, bvb: { name: '도르트문트', flag: 'de' }, ham: { name: '함부르크', flag: 'de' },
    ein: { name: '프랑크푸르트', flag: 'de' }, bmg: { name: '묀헨글라트바흐', flag: 'de' }, lev: { name: '레버쿠젠', flag: 'de' },
    liv: { name: '리버풀', flag: 'gb-eng' }, mun: { name: '맨체스터 유나이티드', flag: 'gb-eng' }, che: { name: '첼시', flag: 'gb-eng' },
    mci: { name: '맨체스터 시티', flag: 'gb-eng' }, nfo: { name: '노팅엄 포레스트', flag: 'gb-eng' }, avl: { name: '아스톤 빌라', flag: 'gb-eng' },
    lee: { name: '리즈 유나이티드', flag: 'gb-eng' }, ars: { name: '아스널', flag: 'gb-eng' }, tot: { name: '토트넘', flag: 'gb-eng' },
    cel: { name: '셀틱', flag: 'gb-sct' },
    aja: { name: '아약스', flag: 'nl' }, fey: { name: '페예노르트', flag: 'nl' }, psv: { name: 'PSV', flag: 'nl' },
    ben: { name: '벤피카', flag: 'pt' }, por: { name: '포르투', flag: 'pt' },
    psg: { name: '파리 생제르맹', flag: 'fr' }, mar: { name: '마르세유', flag: 'fr' }, rei: { name: '랭스', flag: 'fr' },
    ase: { name: '생테티엔', flag: 'fr' }, mon: { name: 'AS 모나코', flag: 'mc' },
    ste: { name: '스테아우아 부쿠레슈티', flag: 'ro' }, rsb: { name: '츠르베나 즈베즈다', flag: 'rs' }, par: { name: '파르티잔', flag: 'rs' },
    pan: { name: '파나티나이코스', flag: 'gr' }, bru: { name: '클럽 브뤼허', flag: 'be' }, mal: { name: '말뫼', flag: 'se' },
  },
  finals: [
    { year: 2026, place: '부다페스트', winner: 'psg', runnerUp: 'ars', score: '1-1', aet: true, pen: '4-3' },
    { year: 2025, place: '뮌헨', winner: 'psg', runnerUp: 'int', score: '5-0' },
    { year: 2024, place: '런던', winner: 'rma', runnerUp: 'bvb', score: '2-0' },
    { year: 2023, place: '이스탄불', winner: 'mci', runnerUp: 'int', score: '1-0' },
    { year: 2022, place: '생드니', winner: 'rma', runnerUp: 'liv', score: '1-0' },
    { year: 2021, place: '포르투', winner: 'che', runnerUp: 'mci', score: '1-0' },
    { year: 2020, place: '리스본', winner: 'bay', runnerUp: 'psg', score: '1-0' },
    { year: 2019, place: '마드리드', winner: 'liv', runnerUp: 'tot', score: '2-0' },
    { year: 2018, place: '키이우', winner: 'rma', runnerUp: 'liv', score: '3-1' },
    { year: 2017, place: '카디프', winner: 'rma', runnerUp: 'juv', score: '4-1' },
    { year: 2016, place: '밀라노', winner: 'rma', runnerUp: 'atm', score: '1-1', aet: true, pen: '5-3' },
    { year: 2015, place: '베를린', winner: 'bar', runnerUp: 'juv', score: '3-1' },
    { year: 2014, place: '리스본', winner: 'rma', runnerUp: 'atm', score: '4-1', aet: true },
    { year: 2013, place: '런던', winner: 'bay', runnerUp: 'bvb', score: '2-1' },
    { year: 2012, place: '뮌헨', winner: 'che', runnerUp: 'bay', score: '1-1', aet: true, pen: '4-3' },
    { year: 2011, place: '런던', winner: 'bar', runnerUp: 'mun', score: '3-1' },
    { year: 2010, place: '마드리드', winner: 'int', runnerUp: 'bay', score: '2-0' },
    { year: 2009, place: '로마', winner: 'bar', runnerUp: 'mun', score: '2-0' },
    { year: 2008, place: '모스크바', winner: 'mun', runnerUp: 'che', score: '1-1', aet: true, pen: '6-5' },
    { year: 2007, place: '아테네', winner: 'mil', runnerUp: 'liv', score: '2-1' },
    { year: 2006, place: '파리', winner: 'bar', runnerUp: 'ars', score: '2-1' },
    { year: 2005, place: '이스탄불', winner: 'liv', runnerUp: 'mil', score: '3-3', aet: true, pen: '3-2' },
    { year: 2004, place: '겔젠키르헨', winner: 'por', runnerUp: 'mon', score: '3-0' },
    { year: 2003, place: '맨체스터', winner: 'mil', runnerUp: 'juv', score: '0-0', aet: true, pen: '3-2' },
    { year: 2002, place: '글래스고', winner: 'rma', runnerUp: 'lev', score: '2-1' },
    { year: 2001, place: '밀라노', winner: 'bay', runnerUp: 'val', score: '1-1', aet: true, pen: '5-4' },
    { year: 2000, place: '파리', winner: 'rma', runnerUp: 'val', score: '3-0' },
    { year: 1999, place: '바르셀로나', winner: 'mun', runnerUp: 'bay', score: '2-1' },
    { year: 1998, place: '암스테르담', winner: 'rma', runnerUp: 'juv', score: '1-0' },
    { year: 1997, place: '뮌헨', winner: 'bvb', runnerUp: 'juv', score: '3-1' },
    { year: 1996, place: '로마', winner: 'juv', runnerUp: 'aja', score: '1-1', aet: true, pen: '4-2' },
    { year: 1995, place: '빈', winner: 'aja', runnerUp: 'mil', score: '1-0' },
    { year: 1994, place: '아테네', winner: 'mil', runnerUp: 'bar', score: '4-0' },
    { year: 1993, place: '뮌헨', winner: 'mar', runnerUp: 'mil', score: '1-0' },
    { year: 1992, place: '런던', winner: 'bar', runnerUp: 'sam', score: '1-0', aet: true },
    { year: 1991, place: '바리', winner: 'rsb', runnerUp: 'mar', score: '0-0', aet: true, pen: '5-3' },
    { year: 1990, place: '빈', winner: 'mil', runnerUp: 'ben', score: '1-0' },
    { year: 1989, place: '바르셀로나', winner: 'mil', runnerUp: 'ste', score: '4-0' },
    { year: 1988, place: '슈투트가르트', winner: 'psv', runnerUp: 'ben', score: '0-0', aet: true, pen: '6-5' },
    { year: 1987, place: '빈', winner: 'por', runnerUp: 'bay', score: '2-1' },
    { year: 1986, place: '세비야', winner: 'ste', runnerUp: 'bar', score: '0-0', aet: true, pen: '2-0' },
    { year: 1985, place: '브뤼셀', winner: 'juv', runnerUp: 'liv', score: '1-0' },
    { year: 1984, place: '로마', winner: 'liv', runnerUp: 'rom', score: '1-1', aet: true, pen: '4-2' },
    { year: 1983, place: '아테네', winner: 'ham', runnerUp: 'juv', score: '1-0' },
    { year: 1982, place: '로테르담', winner: 'avl', runnerUp: 'bay', score: '1-0' },
    { year: 1981, place: '파리', winner: 'liv', runnerUp: 'rma', score: '1-0' },
    { year: 1980, place: '마드리드', winner: 'nfo', runnerUp: 'ham', score: '1-0' },
    { year: 1979, place: '뮌헨', winner: 'nfo', runnerUp: 'mal', score: '1-0' },
    { year: 1978, place: '런던', winner: 'liv', runnerUp: 'bru', score: '1-0' },
    { year: 1977, place: '로마', winner: 'liv', runnerUp: 'bmg', score: '3-1' },
    { year: 1976, place: '글래스고', winner: 'bay', runnerUp: 'ase', score: '1-0' },
    { year: 1975, place: '파리', winner: 'bay', runnerUp: 'lee', score: '2-0' },
    { year: 1974, place: '브뤼셀', winner: 'bay', runnerUp: 'atm', score: '4-0', note: '재경기' },
    { year: 1973, place: '베오그라드', winner: 'aja', runnerUp: 'juv', score: '1-0' },
    { year: 1972, place: '로테르담', winner: 'aja', runnerUp: 'int', score: '2-0' },
    { year: 1971, place: '런던', winner: 'aja', runnerUp: 'pan', score: '2-0' },
    { year: 1970, place: '밀라노', winner: 'fey', runnerUp: 'cel', score: '2-1', aet: true },
    { year: 1969, place: '마드리드', winner: 'mil', runnerUp: 'aja', score: '4-1' },
    { year: 1968, place: '런던', winner: 'mun', runnerUp: 'ben', score: '4-1', aet: true },
    { year: 1967, place: '리스본', winner: 'cel', runnerUp: 'int', score: '2-1' },
    { year: 1966, place: '브뤼셀', winner: 'rma', runnerUp: 'par', score: '2-1' },
    { year: 1965, place: '밀라노', winner: 'int', runnerUp: 'ben', score: '1-0' },
    { year: 1964, place: '빈', winner: 'int', runnerUp: 'rma', score: '3-1' },
    { year: 1963, place: '런던', winner: 'mil', runnerUp: 'ben', score: '2-1' },
    { year: 1962, place: '암스테르담', winner: 'ben', runnerUp: 'rma', score: '5-3' },
    { year: 1961, place: '베른', winner: 'ben', runnerUp: 'bar', score: '3-2' },
    { year: 1960, place: '글래스고', winner: 'rma', runnerUp: 'ein', score: '7-3' },
    { year: 1959, place: '슈투트가르트', winner: 'rma', runnerUp: 'rei', score: '2-0' },
    { year: 1958, place: '브뤼셀', winner: 'rma', runnerUp: 'mil', score: '3-2', aet: true },
    { year: 1957, place: '마드리드', winner: 'rma', runnerUp: 'fio', score: '2-0' },
    { year: 1956, place: '파리', winner: 'rma', runnerUp: 'rei', score: '4-3' },
  ],
};

/** 역대 우승 기록이 있는 대회 (football-data 외부 ID → 기록) */
export const CHAMPIONS_HISTORY = { 2000: WORLD_CUP, 2001: CHAMPIONS_LEAGUE };

/** 국기 이미지 주소 */
export const flagUrl = (code) => (code ? `https://flagcdn.com/w80/${code}.png` : null);

/** 결승 결과 글자: "3-3 (연장, 승부차기 4-2)" */
export function finalScoreText(f) {
  const extra = [f.aet && '연장', f.pen && `승부차기 ${f.pen}`, f.note].filter(Boolean);
  return extra.length ? `${f.score} (${extra.join(', ')})` : f.score;
}

/** 결승 한 줄의 우승 / 준우승 팀 표시용 정보 { name, logoUrl } */
export function sideOf(history, f, role) {
  const key = f[role];
  const team = history.teams[key];
  return {
    name: f[`${role}Name`] || team?.name || key,
    logoUrl: f[`${role}Logo`] || flagUrl(team?.flag),
  };
}

/**
 * 팀별 우승 횟수 (많은 순, 같으면 먼저 우승한 순).
 * @return [{ key, name, logoUrl, years:[...] }]
 */
export function titleCounts(history, finals) {
  const map = new Map();
  for (const f of finals) {
    const key = f.winner || f.winnerName;
    if (!map.has(key)) {
      const team = history.teams[f.winner];
      map.set(key, { key, name: team?.name || f.winnerName, logoUrl: f.winnerLogo || flagUrl(team?.flag), years: [] });
    }
    map.get(key).years.push(f.year);
  }
  return [...map.values()].sort((a, b) => b.years.length - a.years.length || Math.min(...a.years) - Math.min(...b.years));
}
