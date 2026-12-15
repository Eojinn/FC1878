/*
 * 대회별 역대 결승 기록 (월드컵 1930~2026, 유로 1960~2024, 챔피언스리그 1956~2026).
 * 지난 결과는 바뀌지 않으므로 직접 적어 둠. 기록에 없는 시즌의 결승이 끝나면
 * 대진표 결과로 한 줄이 자동으로 더해짐 (ChampionsHistory 참고)
 *
 * teams: 키 → { name, flag | en }. flag는 국기 이미지(flagcdn.com)용 국가 코드, en은 클럽 엠블럼을 찾을 영문 이름들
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
  // 클럽은 국기 대신 팀 엠블럼 (en: football-data 영문 이름. 서버 DB 에서 엠블럼을 찾음, 없으면 이름 약자 원)
  crests: true,
  note: '1991-92 시즌까지는 유러피언컵, 1992-93 시즌부터 챔피언스리그로 치러졌어요. 1973-74 결승은 1-1 무승부 뒤 재경기 결과예요.',
  teams: {
    rma: { name: '레알 마드리드', en: ['Real Madrid', 'Real Madrid CF'] }, bar: { name: '바르셀로나', en: ['Barcelona', 'FC Barcelona', 'Barça'] }, atm: { name: '아틀레티코 마드리드', en: ['Atleti', 'Atletico Madrid', 'Club Atlético de Madrid'] },
    val: { name: '발렌시아', en: ['Valencia', 'Valencia CF'] },
    mil: { name: 'AC 밀란', en: ['Milan', 'AC Milan'] }, int: { name: '인테르', en: ['Inter', 'FC Internazionale Milano', 'Inter Milan'] }, juv: { name: '유벤투스', en: ['Juventus', 'Juventus FC'] },
    fio: { name: '피오렌티나', en: ['Fiorentina', 'ACF Fiorentina'] }, rom: { name: 'AS 로마', en: ['Roma', 'AS Roma'] }, sam: { name: '삼프도리아', en: ['Sampdoria', 'UC Sampdoria'] },
    bay: { name: '바이에른 뮌헨', en: ['Bayern', 'FC Bayern München', 'Bayern Munich'] }, bvb: { name: '도르트문트', en: ['Dortmund', 'Borussia Dortmund'] }, ham: { name: '함부르크', en: ['HSV', 'Hamburger SV'] },
    ein: { name: '프랑크푸르트', en: ['Frankfurt', 'Eintracht Frankfurt'] }, bmg: { name: '묀헨글라트바흐', en: ["M'gladbach", 'Borussia Mönchengladbach'] }, lev: { name: '레버쿠젠', en: ['Leverkusen', 'Bayer 04 Leverkusen'] },
    liv: { name: '리버풀', en: ['Liverpool', 'Liverpool FC'] }, mun: { name: '맨체스터 유나이티드', en: ['Man United', 'Manchester United FC'] }, che: { name: '첼시', en: ['Chelsea', 'Chelsea FC'] },
    mci: { name: '맨체스터 시티', en: ['Man City', 'Manchester City FC'] }, nfo: { name: '노팅엄 포레스트', en: ['Nottingham', 'Nottingham Forest FC', 'Nottingham Forest'] }, avl: { name: '아스톤 빌라', en: ['Aston Villa', 'Aston Villa FC'] },
    lee: { name: '리즈 유나이티드', en: ['Leeds United', 'Leeds United FC'] }, ars: { name: '아스널', en: ['Arsenal', 'Arsenal FC'] }, tot: { name: '토트넘', en: ['Tottenham', 'Tottenham Hotspur FC'] },
    cel: { name: '셀틱', en: ['Celtic', 'Celtic FC'] },
    aja: { name: '아약스', en: ['Ajax', 'AFC Ajax'] }, fey: { name: '페예노르트', en: ['Feyenoord', 'Feyenoord Rotterdam'] }, psv: { name: 'PSV', en: ['PSV', 'PSV Eindhoven'] },
    ben: { name: '벤피카', en: ['Benfica', 'SL Benfica'] }, por: { name: '포르투', en: ['Porto', 'FC Porto'] },
    psg: { name: '파리 생제르맹', en: ['PSG', 'Paris Saint-Germain FC'] }, mar: { name: '마르세유', en: ['Marseille', 'Olympique de Marseille'] }, rei: { name: '랭스', en: ['Reims', 'Stade de Reims'] },
    ase: { name: '생테티엔', en: ['Saint-Étienne', 'AS Saint-Étienne'] }, mon: { name: 'AS 모나코', en: ['Monaco', 'AS Monaco FC'] },
    ste: { name: '스테아우아 부쿠레슈티', en: ['FCSB', 'Steaua Bucuresti'] }, rsb: { name: '츠르베나 즈베즈다', en: ['Crvena Zvezda', 'FK Crvena Zvezda'] }, par: { name: '파르티잔', en: ['Partizan', 'FK Partizan'] },
    pan: { name: '파나티나이코스', en: ['Panathinaikos', 'Panathinaikos FC'] }, bru: { name: '클럽 브뤼허', en: ['Club Brugge', 'Club Brugge KV'] }, mal: { name: '말뫼', en: ['Malmö FF', 'Malmo FF'] },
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

const EURO = {
  unit: '나라',
  listTitle: '연도별 우승 팀',
  placeLabel: '개최국',
  yearLabel: (y) => String(y),
  seasonToYear: (season) => season,
  note: '서독(1960 ~ 1988)의 우승은 독일 횟수에 포함했어요. 1968년은 1-1로 비긴 뒤 다시 치른 재경기 결과이고, '
    + '1996 · 2000년은 연장 골든골로 끝났어요. 유로 2020은 코로나19로 1년 미뤄져 2021년에 열렸어요.',
  teams: {
    su: { name: '소련', flag: null }, yu: { name: '유고슬라비아', flag: null }, es: { name: '스페인', flag: 'es' },
    it: { name: '이탈리아', flag: 'it' }, de: { name: '독일', flag: 'de' }, cs: { name: '체코슬로바키아', flag: 'cz' },
    be: { name: '벨기에', flag: 'be' }, fr: { name: '프랑스', flag: 'fr' }, nl: { name: '네덜란드', flag: 'nl' },
    dk: { name: '덴마크', flag: 'dk' }, cz: { name: '체코', flag: 'cz' }, gr: { name: '그리스', flag: 'gr' },
    pt: { name: '포르투갈', flag: 'pt' }, 'gb-eng': { name: '잉글랜드', flag: 'gb-eng' },
  },
  finals: [
    { year: 2024, place: '독일', winner: 'es', runnerUp: 'gb-eng', score: '2-1' },
    { year: 2020, place: '유럽 11개 도시', winner: 'it', runnerUp: 'gb-eng', score: '1-1', aet: true, pen: '3-2' },
    { year: 2016, place: '프랑스', winner: 'pt', runnerUp: 'fr', score: '1-0', aet: true },
    { year: 2012, place: '폴란드 · 우크라이나', winner: 'es', runnerUp: 'it', score: '4-0' },
    { year: 2008, place: '오스트리아 · 스위스', winner: 'es', runnerUp: 'de', score: '1-0' },
    { year: 2004, place: '포르투갈', winner: 'gr', runnerUp: 'pt', score: '1-0' },
    { year: 2000, place: '벨기에 · 네덜란드', winner: 'fr', runnerUp: 'it', score: '2-1', aet: true, note: '골든골' },
    { year: 1996, place: '잉글랜드', winner: 'de', runnerUp: 'cz', score: '2-1', aet: true, note: '골든골' },
    { year: 1992, place: '스웨덴', winner: 'dk', runnerUp: 'de', score: '2-0' },
    { year: 1988, place: '서독', winner: 'nl', runnerUp: 'su', score: '2-0' },
    { year: 1984, place: '프랑스', winner: 'fr', runnerUp: 'es', score: '2-0' },
    { year: 1980, place: '이탈리아', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'be', score: '2-1' },
    { year: 1976, place: '유고슬라비아', winner: 'cs', runnerUp: 'de', runnerUpName: WEST_GERMANY, score: '2-2', aet: true, pen: '5-3' },
    { year: 1972, place: '벨기에', winner: 'de', winnerName: WEST_GERMANY, runnerUp: 'su', score: '3-0' },
    { year: 1968, place: '이탈리아', winner: 'it', runnerUp: 'yu', score: '2-0', note: '재경기' },
    { year: 1964, place: '스페인', winner: 'es', runnerUp: 'su', score: '2-1' },
    { year: 1960, place: '프랑스', winner: 'su', runnerUp: 'yu', score: '2-1', aet: true },
  ],
};

/** 역대 우승 기록이 있는 대회 (football-data 외부 ID → 기록) */
export const CHAMPIONS_HISTORY = { 2000: WORLD_CUP, 2018: EURO, 2001: CHAMPIONS_LEAGUE };

/*
 * 지난 대회 결선 토너먼트 (서버에 이번 대회 토너먼트 경기가 아직 없을 때 대신 보여 줌).
 * 경기: [라운드, 날짜, 홈, 원정, 홈 골, 원정 골, { aet: 연장, pen: [홈, 원정] 승부차기 }]
 */
const EURO_2024_KNOCKOUT = [
  ['16강', '2024-06-29', 'ch', 'it', 2, 0], ['16강', '2024-06-29', 'de', 'dk', 2, 0],
  ['16강', '2024-06-30', 'gb-eng', 'sk', 2, 1, { aet: true }], ['16강', '2024-06-30', 'es', 'ge', 4, 1],
  ['16강', '2024-07-01', 'fr', 'be', 1, 0], ['16강', '2024-07-01', 'pt', 'si', 0, 0, { aet: true, pen: [3, 0] }],
  ['16강', '2024-07-02', 'ro', 'nl', 0, 3], ['16강', '2024-07-02', 'at', 'tr', 1, 2],
  ['8강', '2024-07-05', 'es', 'de', 2, 1, { aet: true }], ['8강', '2024-07-05', 'pt', 'fr', 0, 0, { aet: true, pen: [3, 5] }],
  ['8강', '2024-07-06', 'gb-eng', 'ch', 1, 1, { aet: true, pen: [5, 3] }], ['8강', '2024-07-06', 'nl', 'tr', 2, 1],
  ['4강', '2024-07-09', 'es', 'fr', 2, 1], ['4강', '2024-07-10', 'nl', 'gb-eng', 1, 2],
  ['결승', '2024-07-14', 'es', 'gb-eng', 2, 1],
];

const EURO_2024_TEAMS = {
  ch: '스위스', it: '이탈리아', de: '독일', dk: '덴마크', 'gb-eng': '잉글랜드', sk: '슬로바키아', es: '스페인', ge: '조지아',
  fr: '프랑스', be: '벨기에', pt: '포르투갈', si: '슬로베니아', ro: '루마니아', nl: '네덜란드', at: '오스트리아', tr: '튀르키예',
  'gb-sct': '스코틀랜드', hu: '헝가리', hr: '크로아티아', al: '알바니아', rs: '세르비아', pl: '폴란드', ua: '우크라이나', cz: '체코',
};

/*
 * 유로 2024 조별리그: 조마다 최종 순위(공식 순위, 동점 규칙 반영) · 16강에 오른 팀 · 경기 [날짜, 홈, 원정, 홈 골, 원정 골]
 * 각 조 1 · 2위와 3위 중 성적이 좋은 4팀이 16강
 */
const EURO_2024_GROUPS = [
  { name: 'A', order: ['de', 'ch', 'hu', 'gb-sct'], advanced: ['de', 'ch'], matches: [
    ['2024-06-14', 'de', 'gb-sct', 5, 1], ['2024-06-15', 'hu', 'ch', 1, 3], ['2024-06-19', 'de', 'hu', 2, 0],
    ['2024-06-19', 'gb-sct', 'ch', 1, 1], ['2024-06-23', 'ch', 'de', 1, 1], ['2024-06-23', 'gb-sct', 'hu', 0, 1]] },
  { name: 'B', order: ['es', 'it', 'hr', 'al'], advanced: ['es', 'it'], matches: [
    ['2024-06-15', 'es', 'hr', 3, 0], ['2024-06-15', 'it', 'al', 2, 1], ['2024-06-19', 'hr', 'al', 2, 2],
    ['2024-06-20', 'es', 'it', 1, 0], ['2024-06-24', 'al', 'es', 0, 1], ['2024-06-24', 'hr', 'it', 1, 1]] },
  { name: 'C', order: ['gb-eng', 'dk', 'si', 'rs'], advanced: ['gb-eng', 'dk', 'si'], matches: [
    ['2024-06-16', 'si', 'dk', 1, 1], ['2024-06-16', 'rs', 'gb-eng', 0, 1], ['2024-06-20', 'si', 'rs', 1, 1],
    ['2024-06-20', 'dk', 'gb-eng', 1, 1], ['2024-06-25', 'gb-eng', 'si', 0, 0], ['2024-06-25', 'dk', 'rs', 0, 0]] },
  { name: 'D', order: ['at', 'fr', 'nl', 'pl'], advanced: ['at', 'fr', 'nl'], matches: [
    ['2024-06-16', 'pl', 'nl', 1, 2], ['2024-06-17', 'at', 'fr', 0, 1], ['2024-06-21', 'pl', 'at', 1, 3],
    ['2024-06-21', 'nl', 'fr', 0, 0], ['2024-06-25', 'nl', 'at', 2, 3], ['2024-06-25', 'fr', 'pl', 1, 1]] },
  { name: 'E', order: ['ro', 'be', 'sk', 'ua'], advanced: ['ro', 'be', 'sk'], matches: [
    ['2024-06-17', 'ro', 'ua', 3, 0], ['2024-06-17', 'be', 'sk', 0, 1], ['2024-06-21', 'sk', 'ua', 1, 2],
    ['2024-06-22', 'be', 'ro', 2, 0], ['2024-06-26', 'sk', 'ro', 1, 1], ['2024-06-26', 'ua', 'be', 0, 0]] },
  { name: 'F', order: ['pt', 'tr', 'ge', 'cz'], advanced: ['pt', 'tr', 'ge'], matches: [
    ['2024-06-18', 'tr', 'ge', 3, 1], ['2024-06-18', 'pt', 'cz', 2, 1], ['2024-06-22', 'ge', 'cz', 1, 1],
    ['2024-06-22', 'tr', 'pt', 0, 3], ['2024-06-26', 'ge', 'pt', 2, 0], ['2024-06-26', 'cz', 'tr', 1, 2]] },
];

const PAST_BRACKETS = {
  2018: { title: '지난 대회 · 유로 2024 (독일)', rows: EURO_2024_KNOCKOUT, names: EURO_2024_TEAMS, groups: EURO_2024_GROUPS },
};

/** 팀 코드들에 대진표용 숫자 id (음수: DB 팀과 안 겹치게) · 이름 · 국기 */
function teamMaker(names) {
  const ids = Object.fromEntries(Object.keys(names).map((code, i) => [code, -(i + 1)]));
  return (code) => ({ id: ids[code], name: names[code], logoUrl: flagUrl(code) });
}

/**
 * 지난 대회 조별리그 { title, groups: [{ name, table, fixtures }] } (없으면 null).
 * table: 순위표 줄 [{ rank, team, played, won, draw, lost, goalsFor, goalsAgainst, points, advanced }] — 경기 결과로 계산, 순서는 공식 순위
 */
export function pastGroupStage(externalId) {
  const b = PAST_BRACKETS[externalId];
  if (!b?.groups) return null;
  const team = teamMaker(b.names);
  const groups = b.groups.map((g) => {
    const rows = Object.fromEntries(g.order.map((code) => [code, {
      team: team(code), played: 0, won: 0, draw: 0, lost: 0, goalsFor: 0, goalsAgainst: 0, points: 0,
      advanced: g.advanced.includes(code),
    }]));
    const add = (code, gf, ga) => {
      const r = rows[code];
      r.played += 1; r.goalsFor += gf; r.goalsAgainst += ga;
      if (gf > ga) { r.won += 1; r.points += 3; } else if (gf === ga) { r.draw += 1; r.points += 1; } else r.lost += 1;
    };
    const fixtures = g.matches.map(([date, home, away, hs, as], i) => {
      add(home, hs, as);
      add(away, as, hs);
      return {
        id: null, matchday: Math.floor(i / 2) + 1, status: 'FINISHED', kickoffAt: `${date}T21:00:00`,
        home: team(home), away: team(away), homeScore: hs, awayScore: as, homePenalty: null, awayPenalty: null,
      };
    });
    return { name: g.name, table: g.order.map((code, i) => ({ rank: i + 1, ...rows[code] })), fixtures };
  });
  return { title: b.title, groups };
}

/** 지난 대회 대진표 { title, knockout } (없으면 null) */
export function pastBracket(externalId) {
  const b = PAST_BRACKETS[externalId];
  return b?.rows ? { title: b.title, knockout: toKnockout(b.rows, b.names) } : null;
}

/** 적어 둔 경기 목록을 서버 토너먼트 응답(knockout: [{ round, fixtures }])과 같은 모양으로 (경기 상세 링크는 없음, id: null) */
function toKnockout(rows, names) {
  const team = teamMaker(names);
  const rounds = new Map();
  rows.forEach(([round, date, home, away, hs, as, extra = {}]) => {
    if (!rounds.has(round)) rounds.set(round, []);
    rounds.get(round).push({
      id: null, round, status: 'FINISHED', kickoffAt: `${date}T21:00:00`,
      home: team(home), away: team(away), homeScore: hs, awayScore: as, aet: !!extra.aet,
      homePenalty: extra.pen?.[0] ?? null, awayPenalty: extra.pen?.[1] ?? null,
    });
  });
  return [...rounds].map(([round, fixtures]) => ({ round, fixtures }));
}

/** 국기 이미지 주소 */
export const flagUrl = (code) => (code ? `https://flagcdn.com/w80/${code}.png` : null);

/** 결승 결과 글자: "3-3 (연장, 승부차기 4-2)" */
export function finalScoreText(f) {
  const extra = [f.aet && '연장', f.pen && `승부차기 ${f.pen}`, f.note].filter(Boolean);
  return extra.length ? `${f.score} (${extra.join(', ')})` : f.score;
}

/** 기록에 있는 팀의 로고: 클럽은 서버에서 찾은 엠블럼(logos: 영문 이름 → 주소), 나라는 국기 */
export function logoOf(team, logos = {}) {
  if (!team) return null;
  if (team.en) return team.en.map((n) => logos[n]).find(Boolean) || null;
  return flagUrl(team.flag);
}

/** 엠블럼을 찾을 영문 이름 전부 (클럽 기록만) */
export const crestNames = (history) => Object.values(history.teams).flatMap((t) => t.en || []);

/** 결승 한 줄의 우승 / 준우승 팀 표시용 정보 { name, logoUrl } */
export function sideOf(history, f, role, logos) {
  const key = f[role];
  const team = history.teams[key];
  return {
    name: f[`${role}Name`] || team?.name || key,
    logoUrl: f[`${role}Logo`] || logoOf(team, logos),
  };
}

/**
 * 팀별 우승 횟수 (많은 순, 같으면 먼저 우승한 순).
 * @return [{ key, name, logoUrl, years:[...] }]
 */
export function titleCounts(history, finals, logos) {
  const map = new Map();
  for (const f of finals) {
    const key = f.winner || f.winnerName;
    if (!map.has(key)) {
      const team = history.teams[f.winner];
      map.set(key, { key, name: team?.name || f.winnerName, logoUrl: f.winnerLogo || logoOf(team, logos), years: [] });
    }
    map.get(key).years.push(f.year);
  }
  return [...map.values()].sort((a, b) => b.years.length - a.years.length || Math.min(...a.years) - Math.min(...b.years));
}
