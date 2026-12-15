import { CLUB_TEAMS, flagUrl } from './championsHistory';

/*
 * 지난 대회 기록 (조별리그 · 결선 토너먼트). football-data.org 무료 플랜은 이번 시즌만 주므로 직접 적어 둠 (출처: FBref).
 * 순위 화면에서 연도를 고르거나, 이번 대회 경기가 아직 없을 때 대신 보여 줌.
 *
 * groups:   조마다 order(공식 최종 순위, 동점 규칙 반영) · advanced(다음 라운드 진출) · matches [날짜, 홈, 원정, 홈 골, 원정 골]
 * knockout: [라운드, 날짜, 홈, 원정, 홈 골, 원정 골, { aet: 연장, pen: [홈, 원정] 승부차기 }]
 * leaders:  득점 · 도움 순위 { source, goals: { min, rows }, assists: { min, rows }, koreans }
 *           rows: [영문 이름, 한글 이름, 국기 코드(챔스는 클럽 키), 경기 수(모르면 null), 골 또는 도움] — min 개 이상인 선수 전부 (같은 기록은 출처 순서)
 * 팀은 국기 코드(flagcdn.com)로 적고, 이름은 TEAM_NAMES 에서
 */

/** 국기 코드 → 한글 이름 */
const TEAM_NAMES = {
  ar: '아르헨티나', au: '호주', be: '벨기에', br: '브라질', ca: '캐나다', ch: '스위스', cm: '카메룬', co: '콜롬비아',
  cr: '코스타리카', de: '독일', dk: '덴마크', ec: '에콰도르', eg: '이집트', es: '스페인', fr: '프랑스', 'gb-eng': '잉글랜드',
  'gb-wls': '웨일스', gh: '가나', hr: '크로아티아', ir: '이란', is: '아이슬란드', jp: '일본', kr: '대한민국', ma: '모로코',
  mx: '멕시코', ng: '나이지리아', nl: '네덜란드', pa: '파나마', pe: '페루', pl: '폴란드', pt: '포르투갈', qa: '카타르',
  rs: '세르비아', ru: '러시아', sa: '사우디아라비아', se: '스웨덴', sn: '세네갈', tn: '튀니지', us: '미국', uy: '우루과이',
  it: '이탈리아', sk: '슬로바키아', ge: '조지아', si: '슬로베니아', ro: '루마니아', at: '오스트리아', tr: '튀르키예',
  'gb-sct': '스코틀랜드', hu: '헝가리', al: '알바니아', ua: '우크라이나', cz: '체코',
  fi: '핀란드', mk: '북마케도니아', 'gb-nir': '북아일랜드', ie: '아일랜드',
};

const g = (name, order, advanced, matches) => ({ name, order, advanced, matches });

// ===== 유로 2024 (독일): 각 조 1 · 2위 + 3위 중 상위 4팀이 16강 =====
const EURO_2024 = {
  year: 2024, title: '유로 2024 (독일)',
  leaders: {
    source: 'ESPN',
    goals: { min: 2, rows: [
      ['Harry Kane', '해리 케인', 'gb-eng', 7, 3], ['Cody Gakpo', '코디 학포', 'nl', 6, 3], ['Dani Olmo', '다니 올모', 'es', 6, 3],
      ['Jamal Musiala', '자말 무시알라', 'de', 5, 3], ['Georges Mikautadze', '게오르게스 미카우타제', 'ge', 4, 3],
      ['Ivan Schranz', '이반 슈란츠', 'sk', 4, 3],
      ['Jude Bellingham', '주드 벨링엄', 'gb-eng', 7, 2], ['Fabián Ruiz', '파비안 루이스', 'es', 6, 2], ['Nico Williams', '니코 윌리엄스', 'es', 6, 2],
      ['Kai Havertz', '카이 하베르츠', 'de', 5, 2], ['Breel Embolo', '브릴 엠볼로', 'ch', 5, 2], ['Florian Wirtz', '플로리안 비르츠', 'de', 5, 2],
      ['Niclas Füllkrug', '니클라스 퓔크루크', 'de', 5, 2], ['Răzvan Marin', '러즈반 마린', 'ro', 4, 2], ['Merih Demiral', '메리흐 데미랄', 'tr', 4, 2],
      ['Donyell Malen', '도녤 말런', 'nl', 4, 2],
    ] },
    assists: { min: 2, rows: [
      ['Lamine Yamal', '라민 야말', 'es', 7, 4], ['Xavi Simons', '사비 시몬스', 'nl', 6, 3],
      ['Fabián Ruiz', '파비안 루이스', 'es', 6, 2], ['Dani Olmo', '다니 올모', 'es', 6, 2], ['Joshua Kimmich', '요주아 키미히', 'de', 5, 2],
      ['Michel Aebischer', '미셸 에비셔', 'ch', 5, 2], ['Remo Freuler', '레모 프로일러', 'ch', 5, 2], ['Arda Güler', '아르다 귈레르', 'tr', 5, 2],
      ['Dennis Man', '데니스 만', 'ro', 4, 2], ['Orkun Kökçü', '오르쿤 쾨크취', 'tr', 4, 2],
    ] },
  },
  advanceNote: '각 조 1 · 2위와 3위 6팀 중 성적이 좋은 4팀이 16강에 올랐어요.',
  groups: [
    g('A', ['de', 'ch', 'hu', 'gb-sct'], ['de', 'ch'], [
      ['2024-06-14', 'de', 'gb-sct', 5, 1], ['2024-06-15', 'hu', 'ch', 1, 3], ['2024-06-19', 'de', 'hu', 2, 0],
      ['2024-06-19', 'gb-sct', 'ch', 1, 1], ['2024-06-23', 'ch', 'de', 1, 1], ['2024-06-23', 'gb-sct', 'hu', 0, 1]]),
    g('B', ['es', 'it', 'hr', 'al'], ['es', 'it'], [
      ['2024-06-15', 'es', 'hr', 3, 0], ['2024-06-15', 'it', 'al', 2, 1], ['2024-06-19', 'hr', 'al', 2, 2],
      ['2024-06-20', 'es', 'it', 1, 0], ['2024-06-24', 'al', 'es', 0, 1], ['2024-06-24', 'hr', 'it', 1, 1]]),
    g('C', ['gb-eng', 'dk', 'si', 'rs'], ['gb-eng', 'dk', 'si'], [
      ['2024-06-16', 'si', 'dk', 1, 1], ['2024-06-16', 'rs', 'gb-eng', 0, 1], ['2024-06-20', 'si', 'rs', 1, 1],
      ['2024-06-20', 'dk', 'gb-eng', 1, 1], ['2024-06-25', 'gb-eng', 'si', 0, 0], ['2024-06-25', 'dk', 'rs', 0, 0]]),
    g('D', ['at', 'fr', 'nl', 'pl'], ['at', 'fr', 'nl'], [
      ['2024-06-16', 'pl', 'nl', 1, 2], ['2024-06-17', 'at', 'fr', 0, 1], ['2024-06-21', 'pl', 'at', 1, 3],
      ['2024-06-21', 'nl', 'fr', 0, 0], ['2024-06-25', 'nl', 'at', 2, 3], ['2024-06-25', 'fr', 'pl', 1, 1]]),
    g('E', ['ro', 'be', 'sk', 'ua'], ['ro', 'be', 'sk'], [
      ['2024-06-17', 'ro', 'ua', 3, 0], ['2024-06-17', 'be', 'sk', 0, 1], ['2024-06-21', 'sk', 'ua', 1, 2],
      ['2024-06-22', 'be', 'ro', 2, 0], ['2024-06-26', 'sk', 'ro', 1, 1], ['2024-06-26', 'ua', 'be', 0, 0]]),
    g('F', ['pt', 'tr', 'ge', 'cz'], ['pt', 'tr', 'ge'], [
      ['2024-06-18', 'tr', 'ge', 3, 1], ['2024-06-18', 'pt', 'cz', 2, 1], ['2024-06-22', 'ge', 'cz', 1, 1],
      ['2024-06-22', 'tr', 'pt', 0, 3], ['2024-06-26', 'ge', 'pt', 2, 0], ['2024-06-26', 'cz', 'tr', 1, 2]]),
  ],
  knockout: [
    ['16강', '2024-06-29', 'ch', 'it', 2, 0], ['16강', '2024-06-29', 'de', 'dk', 2, 0],
    ['16강', '2024-06-30', 'gb-eng', 'sk', 2, 1, { aet: true }], ['16강', '2024-06-30', 'es', 'ge', 4, 1],
    ['16강', '2024-07-01', 'fr', 'be', 1, 0], ['16강', '2024-07-01', 'pt', 'si', 0, 0, { aet: true, pen: [3, 0] }],
    ['16강', '2024-07-02', 'ro', 'nl', 0, 3], ['16강', '2024-07-02', 'at', 'tr', 1, 2],
    ['8강', '2024-07-05', 'es', 'de', 2, 1, { aet: true }], ['8강', '2024-07-05', 'pt', 'fr', 0, 0, { aet: true, pen: [3, 5] }],
    ['8강', '2024-07-06', 'gb-eng', 'ch', 1, 1, { aet: true, pen: [5, 3] }], ['8강', '2024-07-06', 'nl', 'tr', 2, 1],
    ['4강', '2024-07-09', 'es', 'fr', 2, 1], ['4강', '2024-07-10', 'nl', 'gb-eng', 1, 2],
    ['결승', '2024-07-14', 'es', 'gb-eng', 2, 1],
  ],
};

// ===== 유로 2020 (2021년 유럽 11개 도시): 각 조 1 · 2위 + 3위 중 상위 4팀이 16강 =====
const EURO_2020 = {
  year: 2020, title: '유로 2020 (유럽 11개 도시 · 2021년 개최)',
  leaders: {
    source: 'ESPN',
    goals: { min: 3, rows: [
      ['Patrik Schick', '파트리크 시크', 'cz', 5, 5], ['Cristiano Ronaldo', '크리스티아누 호날두', 'pt', 4, 5],
      ['Harry Kane', '해리 케인', 'gb-eng', 7, 4], ['Romelu Lukaku', '로멜루 루카쿠', 'be', 5, 4],
      ['Emil Forsberg', '에밀 포르스베리', 'se', 4, 4], ['Karim Benzema', '카림 벤제마', 'fr', 4, 4],
      ['Raheem Sterling', '라힘 스털링', 'gb-eng', 7, 3], ['Álvaro Morata', '알바로 모라타', 'es', 6, 3],
      ['Haris Seferović', '하리스 세페로비치', 'ch', 5, 3], ['Xherdan Shaqiri', '제르단 샤키리', 'ch', 5, 3],
      ['Georginio Wijnaldum', '조르지니오 베이날뒴', 'nl', 4, 3], ['Kasper Dolberg', '카스페르 돌베르', 'dk', 4, 3],
      ['Robert Lewandowski', '로베르트 레반도프스키', 'pl', 3, 3],
    ] },
    assists: { min: 2, rows: [
      ['Steven Zuber', '스티븐 추버', 'ch', 4, 4],
      ['Luke Shaw', '루크 쇼', 'gb-eng', 6, 3], ['Pierre-Emile Højbjerg', '피에르에밀 호이비에르', 'dk', 6, 3],
      ['Dani Olmo', '다니 올모', 'es', 5, 3], ['David Alaba', '다비드 알라바', 'at', 4, 3],
      ['Nicolò Barella', '니콜로 바렐라', 'it', 6, 2], ['Ciro Immobile', '치로 임모빌레', 'it', 6, 2],
      ['Vladimír Coufal', '블라디미르 초우팔', 'cz', 5, 2], ['Andriy Yarmolenko', '안드리 야르몰렌코', 'ua', 5, 2],
      ['Marco Verratti', '마르코 베라티', 'it', 5, 2], ['Thomas Meunier', '토마 뫼니에', 'be', 5, 2],
      ['Gerard Moreno', '제라르드 모레노', 'es', 5, 2], ['Jack Grealish', '잭 그릴리시', 'gb-eng', 5, 2],
      ['Gareth Bale', '개러스 베일', 'gb-wls', 4, 2], ['Alexander Isak', '알렉산데르 이사크', 'se', 4, 2],
      ['Robin Gosens', '로빈 고젠스', 'de', 4, 2], ['Kevin De Bruyne', '케빈 더브라위너', 'be', 4, 2],
      ['Donyell Malen', '도녤 말런', 'nl', 4, 2], ['Roland Sallai', '롤란드 살라이', 'hu', 3, 2],
      ['Dejan Kulusevski', '데얀 쿨루세브스키', 'se', 2, 2],
    ] },
  },
  advanceNote: '각 조 1 · 2위와 3위 6팀 중 성적이 좋은 4팀이 16강에 올랐어요. 코로나19로 1년 미뤄져 2021년에 열렸어요.',
  groups: [
    g('A', ['it', 'gb-wls', 'ch', 'tr'], ['it', 'gb-wls', 'ch'], [
      ['2021-06-11', 'tr', 'it', 0, 3], ['2021-06-12', 'gb-wls', 'ch', 1, 1], ['2021-06-16', 'tr', 'gb-wls', 0, 2],
      ['2021-06-16', 'it', 'ch', 3, 0], ['2021-06-20', 'it', 'gb-wls', 1, 0], ['2021-06-20', 'ch', 'tr', 3, 1]]),
    g('B', ['be', 'dk', 'fi', 'ru'], ['be', 'dk'], [
      ['2021-06-12', 'dk', 'fi', 0, 1], ['2021-06-12', 'be', 'ru', 3, 0], ['2021-06-16', 'fi', 'ru', 0, 1],
      ['2021-06-17', 'dk', 'be', 1, 2], ['2021-06-21', 'ru', 'dk', 1, 4], ['2021-06-21', 'fi', 'be', 0, 2]]),
    g('C', ['nl', 'at', 'ua', 'mk'], ['nl', 'at', 'ua'], [
      ['2021-06-13', 'at', 'mk', 3, 1], ['2021-06-13', 'nl', 'ua', 3, 2], ['2021-06-17', 'ua', 'mk', 2, 1],
      ['2021-06-17', 'nl', 'at', 2, 0], ['2021-06-21', 'mk', 'nl', 0, 3], ['2021-06-21', 'ua', 'at', 0, 1]]),
    g('D', ['gb-eng', 'hr', 'cz', 'gb-sct'], ['gb-eng', 'hr', 'cz'], [
      ['2021-06-13', 'gb-eng', 'hr', 1, 0], ['2021-06-14', 'gb-sct', 'cz', 0, 2], ['2021-06-18', 'hr', 'cz', 1, 1],
      ['2021-06-18', 'gb-eng', 'gb-sct', 0, 0], ['2021-06-22', 'hr', 'gb-sct', 3, 1], ['2021-06-22', 'cz', 'gb-eng', 0, 1]]),
    g('E', ['se', 'es', 'sk', 'pl'], ['se', 'es'], [
      ['2021-06-14', 'pl', 'sk', 1, 2], ['2021-06-14', 'es', 'se', 0, 0], ['2021-06-18', 'se', 'sk', 1, 0],
      ['2021-06-19', 'es', 'pl', 1, 1], ['2021-06-23', 'se', 'pl', 3, 2], ['2021-06-23', 'sk', 'es', 0, 5]]),
    g('F', ['fr', 'de', 'pt', 'hu'], ['fr', 'de', 'pt'], [
      ['2021-06-15', 'hu', 'pt', 0, 3], ['2021-06-15', 'fr', 'de', 1, 0], ['2021-06-19', 'hu', 'fr', 1, 2],
      ['2021-06-19', 'pt', 'de', 2, 4], ['2021-06-23', 'pt', 'fr', 2, 2], ['2021-06-23', 'de', 'hu', 2, 2]]),
  ],
  knockout: [
    ['16강', '2021-06-26', 'gb-wls', 'dk', 0, 4], ['16강', '2021-06-26', 'it', 'at', 2, 1, { aet: true }],
    ['16강', '2021-06-27', 'nl', 'cz', 0, 2], ['16강', '2021-06-27', 'be', 'pt', 1, 0],
    ['16강', '2021-06-28', 'hr', 'es', 3, 5, { aet: true }], ['16강', '2021-06-28', 'fr', 'ch', 3, 3, { aet: true, pen: [4, 5] }],
    ['16강', '2021-06-29', 'gb-eng', 'de', 2, 0], ['16강', '2021-06-29', 'se', 'ua', 1, 2, { aet: true }],
    ['8강', '2021-07-02', 'ch', 'es', 1, 1, { aet: true, pen: [1, 3] }], ['8강', '2021-07-02', 'be', 'it', 1, 2],
    ['8강', '2021-07-03', 'cz', 'dk', 1, 2], ['8강', '2021-07-03', 'ua', 'gb-eng', 0, 4],
    ['4강', '2021-07-06', 'it', 'es', 1, 1, { aet: true, pen: [4, 2] }], ['4강', '2021-07-07', 'gb-eng', 'dk', 2, 1, { aet: true }],
    ['결승', '2021-07-11', 'it', 'gb-eng', 1, 1, { aet: true, pen: [3, 2] }],
  ],
};

// ===== 유로 2016 (프랑스): 각 조 1 · 2위 + 3위 중 상위 4팀이 16강 =====
const EURO_2016 = {
  year: 2016, title: '유로 2016 (프랑스)',
  // 2016 은 UEFA 공식 기록 (경기 수는 발표되지 않아 비움)
  leaders: {
    source: 'UEFA',
    goals: { min: 3, rows: [
      ['Antoine Griezmann', '앙투안 그리즈만', 'fr', null, 6],
      ['Cristiano Ronaldo', '크리스티아누 호날두', 'pt', null, 3], ['Álvaro Morata', '알바로 모라타', 'es', null, 3],
      ['Olivier Giroud', '올리비에 지루', 'fr', null, 3], ['Dimitri Payet', '디미트리 파예', 'fr', null, 3],
      ['Gareth Bale', '개러스 베일', 'gb-wls', null, 3], ['Nani', '나니', 'pt', null, 3],
    ] },
    assists: { min: 3, rows: [
      ['Eden Hazard', '에덴 아자르', 'be', null, 4], ['Aaron Ramsey', '에런 램지', 'gb-wls', null, 4],
      ['Cristiano Ronaldo', '크리스티아누 호날두', 'pt', null, 3],
    ] },
  },
  advanceNote: '각 조 1 · 2위와 3위 6팀 중 성적이 좋은 4팀이 16강에 올랐어요.',
  groups: [
    g('A', ['fr', 'ch', 'al', 'ro'], ['fr', 'ch'], [
      ['2016-06-10', 'fr', 'ro', 2, 1], ['2016-06-11', 'al', 'ch', 0, 1], ['2016-06-15', 'ro', 'ch', 1, 1],
      ['2016-06-15', 'fr', 'al', 2, 0], ['2016-06-19', 'ch', 'fr', 0, 0], ['2016-06-19', 'ro', 'al', 0, 1]]),
    g('B', ['gb-wls', 'gb-eng', 'sk', 'ru'], ['gb-wls', 'gb-eng', 'sk'], [
      ['2016-06-11', 'gb-wls', 'sk', 2, 1], ['2016-06-11', 'gb-eng', 'ru', 1, 1], ['2016-06-15', 'ru', 'sk', 1, 2],
      ['2016-06-16', 'gb-eng', 'gb-wls', 2, 1], ['2016-06-20', 'ru', 'gb-wls', 0, 3], ['2016-06-20', 'sk', 'gb-eng', 0, 0]]),
    g('C', ['de', 'pl', 'gb-nir', 'ua'], ['de', 'pl', 'gb-nir'], [
      ['2016-06-12', 'pl', 'gb-nir', 1, 0], ['2016-06-12', 'de', 'ua', 2, 0], ['2016-06-16', 'ua', 'gb-nir', 0, 2],
      ['2016-06-16', 'de', 'pl', 0, 0], ['2016-06-21', 'ua', 'pl', 0, 1], ['2016-06-21', 'gb-nir', 'de', 0, 1]]),
    g('D', ['hr', 'es', 'tr', 'cz'], ['hr', 'es'], [
      ['2016-06-12', 'tr', 'hr', 0, 1], ['2016-06-13', 'es', 'cz', 1, 0], ['2016-06-17', 'cz', 'hr', 2, 2],
      ['2016-06-17', 'es', 'tr', 3, 0], ['2016-06-21', 'cz', 'tr', 0, 2], ['2016-06-21', 'hr', 'es', 2, 1]]),
    g('E', ['it', 'be', 'ie', 'se'], ['it', 'be', 'ie'], [
      ['2016-06-13', 'ie', 'se', 1, 1], ['2016-06-13', 'be', 'it', 0, 2], ['2016-06-17', 'it', 'se', 1, 0],
      ['2016-06-18', 'be', 'ie', 3, 0], ['2016-06-22', 'it', 'ie', 0, 1], ['2016-06-22', 'se', 'be', 0, 1]]),
    g('F', ['hu', 'is', 'pt', 'at'], ['hu', 'is', 'pt'], [
      ['2016-06-14', 'at', 'hu', 0, 2], ['2016-06-14', 'pt', 'is', 1, 1], ['2016-06-18', 'is', 'hu', 1, 1],
      ['2016-06-18', 'pt', 'at', 0, 0], ['2016-06-22', 'hu', 'pt', 3, 3], ['2016-06-22', 'is', 'at', 2, 1]]),
  ],
  knockout: [
    ['16강', '2016-06-25', 'ch', 'pl', 1, 1, { aet: true, pen: [4, 5] }], ['16강', '2016-06-25', 'gb-wls', 'gb-nir', 1, 0],
    ['16강', '2016-06-25', 'hr', 'pt', 0, 1, { aet: true }], ['16강', '2016-06-26', 'fr', 'ie', 2, 1],
    ['16강', '2016-06-26', 'de', 'sk', 3, 0], ['16강', '2016-06-26', 'hu', 'be', 0, 4],
    ['16강', '2016-06-27', 'it', 'es', 2, 0], ['16강', '2016-06-27', 'gb-eng', 'is', 1, 2],
    ['8강', '2016-06-30', 'pl', 'pt', 1, 1, { aet: true, pen: [3, 5] }], ['8강', '2016-07-01', 'gb-wls', 'be', 3, 1],
    ['8강', '2016-07-02', 'de', 'it', 1, 1, { aet: true, pen: [6, 5] }], ['8강', '2016-07-03', 'fr', 'is', 5, 2],
    ['4강', '2016-07-06', 'pt', 'gb-wls', 2, 0], ['4강', '2016-07-07', 'de', 'fr', 0, 2],
    ['결승', '2016-07-10', 'pt', 'fr', 1, 0, { aet: true }],
  ],
};

// ===== 2022 카타르 월드컵: 각 조 1 · 2위가 16강 =====
const WORLD_CUP_2022 = {
  year: 2022, title: '2022 카타르 월드컵',
  leaders: {
    source: 'ESPN',
    goals: { min: 3, rows: [
      ['Kylian Mbappé', '킬리안 음바페', 'fr', 7, 8], ['Lionel Messi', '리오넬 메시', 'ar', 7, 7],
      ['Julián Álvarez', '훌리안 알바레스', 'ar', 7, 4], ['Olivier Giroud', '올리비에 지루', 'fr', 6, 4],
      ['Cody Gakpo', '코디 학포', 'nl', 5, 3], ['Marcus Rashford', '마커스 래시포드', 'gb-eng', 5, 3],
      ['Richarlison', '히샤를리송', 'br', 4, 3], ['Bukayo Saka', '부카요 사카', 'gb-eng', 4, 3],
      ['Álvaro Morata', '알바로 모라타', 'es', 4, 3], ['Gonçalo Ramos', '곤살루 하무스', 'pt', 4, 3],
      ['Enner Valencia', '에네르 발렌시아', 'ec', 3, 3],
    ] },
    assists: { min: 2, rows: [
      ['Lionel Messi', '리오넬 메시', 'ar', 7, 3], ['Ivan Perišić', '이반 페리시치', 'hr', 7, 3],
      ['Antoine Griezmann', '앙투안 그리즈만', 'fr', 7, 3], ['Harry Kane', '해리 케인', 'gb-eng', 5, 3],
      ['Bruno Fernandes', '브루노 페르난데스', 'pt', 4, 3],
      ['Kylian Mbappé', '킬리안 음바페', 'fr', 7, 2], ['Ousmane Dembélé', '우스만 뎀벨레', 'fr', 7, 2],
      ['Theo Hernández', '테오 에르난데스', 'fr', 6, 2], ['Mislav Oršić', '미슬라브 오르시치', 'hr', 6, 2],
      ['Denzel Dumfries', '덴젤 둠프리스', 'nl', 5, 2], ['Marcus Thuram', '마르퀴스 튀랑', 'fr', 5, 2],
      ['João Félix', '주앙 펠릭스', 'pt', 4, 2], ['Christian Pulisic', '크리스천 풀리식', 'us', 4, 2],
      ['Vinícius Júnior', '비니시우스 주니오르', 'br', 4, 2], ['Raphaël Guerreiro', '하파엘 게헤이루', 'pt', 4, 2],
      ['Jordi Alba', '조르디 알바', 'es', 4, 2], ['Phil Foden', '필 포든', 'gb-eng', 4, 2],
      ['Davy Klaassen', '데이비 클라선', 'nl', 4, 2], ['Félix Torres', '펠릭스 토레스', 'ec', 3, 2],
      ['Serge Gnabry', '세르주 그나브리', 'de', 3, 2], ['Diogo Dalot', '디오구 달로', 'pt', 3, 2],
      ['Dušan Tadić', '두샨 타디치', 'rs', 3, 2], ['Andrija Živković', '안드리야 지브코비치', 'rs', 3, 2],
    ] },
    // 표 밖 한국 선수 (득점): 조규성 가나전 2골
    koreans: { goals: [['Cho Gue-sung', '조규성', 'kr', 4, 2]] },
  },
  advanceNote: '각 조 1 · 2위가 16강에 올랐어요.',
  groups: [
    g('A', ['nl', 'sn', 'ec', 'qa'], ['nl', 'sn'], [
      ['2022-11-20', 'qa', 'ec', 0, 2], ['2022-11-21', 'sn', 'nl', 0, 2], ['2022-11-25', 'qa', 'sn', 1, 3],
      ['2022-11-25', 'nl', 'ec', 1, 1], ['2022-11-29', 'nl', 'qa', 2, 0], ['2022-11-29', 'ec', 'sn', 1, 2]]),
    g('B', ['gb-eng', 'us', 'ir', 'gb-wls'], ['gb-eng', 'us'], [
      ['2022-11-21', 'gb-eng', 'ir', 6, 2], ['2022-11-21', 'us', 'gb-wls', 1, 1], ['2022-11-25', 'gb-wls', 'ir', 0, 2],
      ['2022-11-25', 'gb-eng', 'us', 0, 0], ['2022-11-29', 'gb-wls', 'gb-eng', 0, 3], ['2022-11-29', 'ir', 'us', 0, 1]]),
    g('C', ['ar', 'pl', 'mx', 'sa'], ['ar', 'pl'], [
      ['2022-11-22', 'ar', 'sa', 1, 2], ['2022-11-22', 'mx', 'pl', 0, 0], ['2022-11-26', 'pl', 'sa', 2, 0],
      ['2022-11-26', 'ar', 'mx', 2, 0], ['2022-11-30', 'sa', 'mx', 1, 2], ['2022-11-30', 'pl', 'ar', 0, 2]]),
    g('D', ['fr', 'au', 'tn', 'dk'], ['fr', 'au'], [
      ['2022-11-22', 'dk', 'tn', 0, 0], ['2022-11-22', 'fr', 'au', 4, 1], ['2022-11-26', 'tn', 'au', 0, 1],
      ['2022-11-26', 'fr', 'dk', 2, 1], ['2022-11-30', 'tn', 'fr', 1, 0], ['2022-11-30', 'au', 'dk', 1, 0]]),
    g('E', ['jp', 'es', 'de', 'cr'], ['jp', 'es'], [
      ['2022-11-23', 'de', 'jp', 1, 2], ['2022-11-23', 'es', 'cr', 7, 0], ['2022-11-27', 'jp', 'cr', 0, 1],
      ['2022-11-27', 'es', 'de', 1, 1], ['2022-12-01', 'jp', 'es', 2, 1], ['2022-12-01', 'cr', 'de', 2, 4]]),
    g('F', ['ma', 'hr', 'be', 'ca'], ['ma', 'hr'], [
      ['2022-11-23', 'ma', 'hr', 0, 0], ['2022-11-23', 'be', 'ca', 1, 0], ['2022-11-27', 'be', 'ma', 0, 2],
      ['2022-11-27', 'hr', 'ca', 4, 1], ['2022-12-01', 'ca', 'ma', 1, 2], ['2022-12-01', 'hr', 'be', 0, 0]]),
    g('G', ['br', 'ch', 'cm', 'rs'], ['br', 'ch'], [
      ['2022-11-24', 'ch', 'cm', 1, 0], ['2022-11-24', 'br', 'rs', 2, 0], ['2022-11-28', 'cm', 'rs', 3, 3],
      ['2022-11-28', 'br', 'ch', 1, 0], ['2022-12-02', 'rs', 'ch', 2, 3], ['2022-12-02', 'cm', 'br', 1, 0]]),
    g('H', ['pt', 'kr', 'uy', 'gh'], ['pt', 'kr'], [
      ['2022-11-24', 'uy', 'kr', 0, 0], ['2022-11-24', 'pt', 'gh', 3, 2], ['2022-11-28', 'kr', 'gh', 2, 3],
      ['2022-11-28', 'pt', 'uy', 2, 0], ['2022-12-02', 'kr', 'pt', 2, 1], ['2022-12-02', 'gh', 'uy', 0, 2]]),
  ],
  knockout: [
    ['16강', '2022-12-03', 'nl', 'us', 3, 1], ['16강', '2022-12-03', 'ar', 'au', 2, 1],
    ['16강', '2022-12-04', 'fr', 'pl', 3, 1], ['16강', '2022-12-04', 'gb-eng', 'sn', 3, 0],
    ['16강', '2022-12-05', 'jp', 'hr', 1, 1, { aet: true, pen: [1, 3] }], ['16강', '2022-12-05', 'br', 'kr', 4, 1],
    ['16강', '2022-12-06', 'ma', 'es', 0, 0, { aet: true, pen: [3, 0] }], ['16강', '2022-12-06', 'pt', 'ch', 6, 1],
    ['8강', '2022-12-09', 'hr', 'br', 1, 1, { aet: true, pen: [4, 2] }], ['8강', '2022-12-09', 'nl', 'ar', 2, 2, { aet: true, pen: [3, 4] }],
    ['8강', '2022-12-10', 'ma', 'pt', 1, 0], ['8강', '2022-12-10', 'gb-eng', 'fr', 1, 2],
    ['4강', '2022-12-13', 'ar', 'hr', 3, 0], ['4강', '2022-12-14', 'fr', 'ma', 2, 0],
    ['3·4위전', '2022-12-17', 'hr', 'ma', 2, 1],
    ['결승', '2022-12-18', 'ar', 'fr', 3, 3, { aet: true, pen: [4, 2] }],
  ],
};

// ===== 2018 러시아 월드컵: 각 조 1 · 2위가 16강 =====
const WORLD_CUP_2018 = {
  year: 2018, title: '2018 러시아 월드컵',
  leaders: {
    source: 'ESPN',
    goals: { min: 3, rows: [
      ['Harry Kane', '해리 케인', 'gb-eng', 6, 6],
      ['Antoine Griezmann', '앙투안 그리즈만', 'fr', 7, 4], ['Kylian Mbappé', '킬리안 음바페', 'fr', 7, 4],
      ['Romelu Lukaku', '로멜루 루카쿠', 'be', 6, 4], ['Denis Cheryshev', '데니스 체리셰프', 'ru', 5, 4],
      ['Cristiano Ronaldo', '크리스티아누 호날두', 'pt', 4, 4],
      ['Ivan Perišić', '이반 페리시치', 'hr', 7, 3], ['Mario Mandžukić', '마리오 만주키치', 'hr', 6, 3],
      ['Eden Hazard', '에덴 아자르', 'be', 6, 3], ['Artem Dzyuba', '아르툠 주바', 'ru', 5, 3],
      ['Edinson Cavani', '에딘손 카바니', 'uy', 4, 3], ['Diego Costa', '디에구 코스타', 'es', 4, 3],
      ['Yerry Mina', '예리 미나', 'co', 3, 3],
    ] },
    assists: { min: 2, rows: [
      ['Lucas Hernández', '뤼카 에르난데스', 'fr', 7, 2], ['Antoine Griezmann', '앙투안 그리즈만', 'fr', 7, 2],
      ['Kevin De Bruyne', '케빈 더브라위너', 'be', 6, 2], ['Eden Hazard', '에덴 아자르', 'be', 6, 2],
      ['Thomas Meunier', '토마 뫼니에', 'be', 5, 2], ['Philippe Coutinho', '필리피 쿠티뉴', 'br', 5, 2],
      ['Viktor Claesson', '빅토르 클라에손', 'se', 5, 2], ['Artem Dzyuba', '아르툠 주바', 'ru', 5, 2],
      ['Aleksandr Golovin', '알렉산드르 골로빈', 'ru', 4, 2], ['Lionel Messi', '리오넬 메시', 'ar', 4, 2],
      ['Juan Fernando Quintero', '후안 페르난도 킨테로', 'co', 4, 2], ['Youri Tielemans', '유리 틸레만스', 'be', 4, 2],
      ['Wahbi Khazri', '와흐비 카즈리', 'tn', 3, 2], ['Éver Banega', '에베르 바네가', 'ar', 3, 2],
      ['James Rodríguez', '하메스 로드리게스', 'co', 3, 2], ['Carlos Sánchez', '카를로스 산체스', 'uy', 3, 2],
    ] },
    // 표 밖 한국 선수 (득점): 손흥민 멕시코전 · 독일전 1골씩
    koreans: { goals: [['Son Heung-min', '손흥민', 'kr', 3, 2]] },
  },
  advanceNote: '각 조 1 · 2위가 16강에 올랐어요. H조 일본은 세네갈과 승점 · 득실 · 다득점이 같아 페어플레이 점수로 2위를 했어요.',
  groups: [
    g('A', ['uy', 'ru', 'sa', 'eg'], ['uy', 'ru'], [
      ['2018-06-14', 'ru', 'sa', 5, 0], ['2018-06-15', 'eg', 'uy', 0, 1], ['2018-06-19', 'ru', 'eg', 3, 1],
      ['2018-06-20', 'uy', 'sa', 1, 0], ['2018-06-25', 'sa', 'eg', 2, 1], ['2018-06-25', 'uy', 'ru', 3, 0]]),
    g('B', ['es', 'pt', 'ir', 'ma'], ['es', 'pt'], [
      ['2018-06-15', 'ma', 'ir', 0, 1], ['2018-06-15', 'pt', 'es', 3, 3], ['2018-06-20', 'pt', 'ma', 1, 0],
      ['2018-06-20', 'ir', 'es', 0, 1], ['2018-06-25', 'es', 'ma', 2, 2], ['2018-06-25', 'ir', 'pt', 1, 1]]),
    g('C', ['fr', 'dk', 'pe', 'au'], ['fr', 'dk'], [
      ['2018-06-16', 'fr', 'au', 2, 1], ['2018-06-16', 'pe', 'dk', 0, 1], ['2018-06-21', 'dk', 'au', 1, 1],
      ['2018-06-21', 'fr', 'pe', 1, 0], ['2018-06-26', 'dk', 'fr', 0, 0], ['2018-06-26', 'au', 'pe', 0, 2]]),
    g('D', ['hr', 'ar', 'ng', 'is'], ['hr', 'ar'], [
      ['2018-06-16', 'ar', 'is', 1, 1], ['2018-06-16', 'hr', 'ng', 2, 0], ['2018-06-21', 'ar', 'hr', 0, 3],
      ['2018-06-22', 'ng', 'is', 2, 0], ['2018-06-26', 'is', 'hr', 1, 2], ['2018-06-26', 'ng', 'ar', 1, 2]]),
    g('E', ['br', 'ch', 'rs', 'cr'], ['br', 'ch'], [
      ['2018-06-17', 'cr', 'rs', 0, 1], ['2018-06-17', 'br', 'ch', 1, 1], ['2018-06-22', 'br', 'cr', 2, 0],
      ['2018-06-22', 'rs', 'ch', 1, 2], ['2018-06-27', 'ch', 'cr', 2, 2], ['2018-06-27', 'rs', 'br', 0, 2]]),
    g('F', ['se', 'mx', 'kr', 'de'], ['se', 'mx'], [
      ['2018-06-17', 'de', 'mx', 0, 1], ['2018-06-18', 'se', 'kr', 1, 0], ['2018-06-23', 'kr', 'mx', 1, 2],
      ['2018-06-23', 'de', 'se', 2, 1], ['2018-06-27', 'kr', 'de', 2, 0], ['2018-06-27', 'mx', 'se', 0, 3]]),
    g('G', ['be', 'gb-eng', 'tn', 'pa'], ['be', 'gb-eng'], [
      ['2018-06-18', 'be', 'pa', 3, 0], ['2018-06-18', 'tn', 'gb-eng', 1, 2], ['2018-06-23', 'be', 'tn', 5, 2],
      ['2018-06-24', 'gb-eng', 'pa', 6, 1], ['2018-06-28', 'gb-eng', 'be', 0, 1], ['2018-06-28', 'pa', 'tn', 1, 2]]),
    g('H', ['co', 'jp', 'sn', 'pl'], ['co', 'jp'], [
      ['2018-06-19', 'co', 'jp', 1, 2], ['2018-06-19', 'pl', 'sn', 1, 2], ['2018-06-24', 'jp', 'sn', 2, 2],
      ['2018-06-24', 'pl', 'co', 0, 3], ['2018-06-28', 'jp', 'pl', 0, 1], ['2018-06-28', 'sn', 'co', 0, 1]]),
  ],
  knockout: [
    ['16강', '2018-06-30', 'fr', 'ar', 4, 3], ['16강', '2018-06-30', 'uy', 'pt', 2, 1],
    ['16강', '2018-07-01', 'es', 'ru', 1, 1, { aet: true, pen: [3, 4] }], ['16강', '2018-07-01', 'hr', 'dk', 1, 1, { aet: true, pen: [3, 2] }],
    ['16강', '2018-07-02', 'br', 'mx', 2, 0], ['16강', '2018-07-02', 'be', 'jp', 3, 2],
    ['16강', '2018-07-03', 'se', 'ch', 1, 0], ['16강', '2018-07-03', 'co', 'gb-eng', 1, 1, { aet: true, pen: [3, 4] }],
    ['8강', '2018-07-06', 'uy', 'fr', 0, 2], ['8강', '2018-07-06', 'br', 'be', 1, 2],
    ['8강', '2018-07-07', 'se', 'gb-eng', 0, 2], ['8강', '2018-07-07', 'ru', 'hr', 2, 2, { aet: true, pen: [3, 4] }],
    ['4강', '2018-07-10', 'fr', 'be', 1, 0], ['4강', '2018-07-11', 'hr', 'gb-eng', 2, 1, { aet: true }],
    ['3·4위전', '2018-07-14', 'be', 'gb-eng', 2, 0],
    ['결승', '2018-07-15', 'fr', 'hr', 4, 2],
  ],
};

// ===== 챔피언스리그 (클럽): 리그 페이즈 최종 순위 + 플레이오프 ~ 결승 (출처: Wikipedia · UEFA · worldfootball.net) =====

/** 역대 우승 기록에 없는 클럽 (키 → { name, en: 엠블럼을 찾을 영문 이름들 }) */
const MORE_CLUBS = {
  lil: { name: '릴', en: ['Lille', 'Lille OSC'] }, bre: { name: '브레스트', en: ['Brest', 'Stade Brestois 29'] },
  spo: { name: '스포르팅', en: ['Sporting CP', 'Sporting Clube de Portugal'] }, din: { name: '디나모 자그레브', en: ['Dinamo Zagreb', 'GNK Dinamo Zagreb'] },
  stu: { name: '슈투트가르트', en: ['Stuttgart', 'VfB Stuttgart'] }, sha: { name: '샤흐타르 도네츠크', en: ['Shakhtar Donetsk', 'FC Shakhtar Donetsk'] },
  bol: { name: '볼로냐', en: ['Bologna', 'Bologna FC 1909'] }, stg: { name: '슈투름 그라츠', en: ['Sturm Graz', 'SK Sturm Graz'] },
  spa: { name: '스파르타 프라하', en: ['Sparta Prague', 'AC Sparta Praha'] }, rbl: { name: 'RB 라이프치히', en: ['RB Leipzig', 'RasenBallsport Leipzig'] },
  gir: { name: '지로나', en: ['Girona', 'Girona FC'] }, rbs: { name: '잘츠부르크', en: ['Salzburg', 'FC Red Bull Salzburg'] },
  slo: { name: '슬로반 브라티슬라바', en: ['Slovan Bratislava', 'ŠK Slovan Bratislava'] }, yb: { name: '영 보이스', en: ['Young Boys', 'BSC Young Boys'] },
  new: { name: '뉴캐슬', en: ['Newcastle', 'Newcastle United FC'] }, oly: { name: '올림피아코스', en: ['Olympiacos', 'PAE Olympiakos SFP'] },
  gal: { name: '갈라타사라이', en: ['Galatasaray', 'Galatasaray SK'] }, qar: { name: '카라바흐', en: ['Qarabağ', 'Qarabağ Ağdam FK'] },
  bod: { name: '보되/글림트', en: ['Bodø/Glimt', 'FK Bodø/Glimt'] }, paf: { name: '파포스', en: ['Pafos', 'Pafos FC'] },
  usg: { name: '위니옹 생질루아즈', en: ['Union SG', 'Royale Union Saint-Gilloise'] }, ath: { name: '아틀레틱 클루브', en: ['Athletic Club', 'Athletic Bilbao'] },
  nap: { name: '나폴리', en: ['Napoli', 'SSC Napoli'] }, cop: { name: '코펜하겐', en: ['Copenhagen', 'FC København'] },
  sla: { name: '슬라비아 프라하', en: ['Slavia Prague', 'SK Slavia Praha'] }, vil: { name: '비야레알', en: ['Villarreal', 'Villarreal CF'] },
  kai: { name: '카이라트', en: ['Kairat', 'FC Kairat'] }, ata: { name: '아탈란타', en: ['Atalanta', 'Atalanta BC'] },
};
const CLUBS = { ...CLUB_TEAMS, ...MORE_CLUBS };

// 리그 페이즈 줄: [클럽, 경기, 승, 무, 패, 득점, 실점, 승점] (공식 순위 순서)
const CL_2024_25 = {
  year: 2025, season: 2024, label: '2024-25', title: '2024-25 챔피언스리그', clubs: true,
  leaders: {
    source: 'ESPN',
    goals: { min: 6, rows: [
      ['Raphinha', '하피냐', 'bar', 14, 13], ['Serhou Guirassy', '세루 기라시', 'bvb', 14, 13],
      ['Harry Kane', '해리 케인', 'bay', 13, 11], ['Robert Lewandowski', '로베르트 레반도프스키', 'bar', 13, 11],
      ['Lautaro Martínez', '라우타로 마르티네스', 'int', 14, 9],
      ['Ousmane Dembélé', '우스만 뎀벨레', 'psg', 15, 8], ['Vinícius Júnior', '비니시우스 주니오르', 'rma', 12, 8],
      ['Erling Haaland', '엘링 홀란', 'mci', 9, 8],
      ['Kylian Mbappé', '킬리안 음바페', 'rma', 14, 7], ['Vangelis Pavlidis', '반겔리스 파블리디스', 'ben', 12, 7],
      ['Julián Álvarez', '훌리안 알바레스', 'atm', 10, 7], ['Jonathan David', '조너선 데이비드', 'lil', 10, 7],
      ['Antoine Griezmann', '앙투안 그리즈만', 'atm', 10, 6], ['Florian Wirtz', '플로리안 비르츠', 'lev', 9, 6],
      ['Bukayo Saka', '부카요 사카', 'ars', 9, 6], ['Viktor Gyökeres', '빅토르 요케레스', 'spo', 8, 6],
      ['Santiago Giménez', '산티아고 히메네스', 'mil', 7, 6],
    ] },
    assists: { min: 4, rows: [
      ['Raphinha', '하피냐', 'bar', 14, 8], ['Ousmane Dembélé', '우스만 뎀벨레', 'psg', 15, 6],
      ['Achraf Hakimi', '아슈라프 하키미', 'psg', 17, 5], ['Julian Brandt', '율리안 브란트', 'bvb', 13, 5],
      ['Charles De Ketelaere', '샤를 더케텔라러', 'ata', 10, 5], ['Davide Zappacosta', '다비데 차파코스타', 'ata', 9, 5],
      ['Fabián Ruiz', '파비안 루이스', 'psg', 17, 4], ['Bradley Barcola', '브래들리 바르콜라', 'psg', 17, 4],
      ['Joshua Kimmich', '요주아 키미히', 'bay', 14, 4], ['Serhou Guirassy', '세루 기라시', 'bvb', 14, 4],
      ['Ollie Watkins', '올리 왓킨스', 'avl', 12, 4], ['Igor Paixão', '이고르 파이상', 'fey', 11, 4],
      ['Mohamed Salah', '모하메드 살라', 'liv', 9, 4], ['Marcos Llorente', '마르코스 요렌테', 'atm', 8, 4],
    ] },
  },
  leaguePhase: [
    ['liv', 8, 7, 0, 1, 17, 5, 21], ['bar', 8, 6, 1, 1, 28, 13, 19], ['ars', 8, 6, 1, 1, 16, 3, 19], ['int', 8, 6, 1, 1, 11, 1, 19],
    ['atm', 8, 6, 0, 2, 20, 12, 18], ['lev', 8, 5, 1, 2, 15, 7, 16], ['lil', 8, 5, 1, 2, 17, 10, 16], ['avl', 8, 5, 1, 2, 13, 6, 16],
    ['ata', 8, 4, 3, 1, 20, 6, 15], ['bvb', 8, 5, 0, 3, 22, 12, 15], ['rma', 8, 5, 0, 3, 20, 12, 15], ['bay', 8, 5, 0, 3, 20, 12, 15],
    ['mil', 8, 5, 0, 3, 14, 11, 15], ['psv', 8, 4, 2, 2, 16, 12, 14], ['psg', 8, 4, 1, 3, 14, 9, 13], ['ben', 8, 4, 1, 3, 16, 12, 13],
    ['mon', 8, 4, 1, 3, 13, 13, 13], ['bre', 8, 4, 1, 3, 10, 11, 13], ['fey', 8, 4, 1, 3, 18, 21, 13], ['juv', 8, 3, 3, 2, 9, 7, 12],
    ['cel', 8, 3, 3, 2, 13, 14, 12], ['mci', 8, 3, 2, 3, 18, 14, 11], ['spo', 8, 3, 2, 3, 13, 12, 11], ['bru', 8, 3, 2, 3, 7, 11, 11],
    ['din', 8, 3, 2, 3, 12, 19, 11], ['stu', 8, 3, 1, 4, 13, 17, 10], ['sha', 8, 2, 1, 5, 8, 16, 7], ['bol', 8, 1, 3, 4, 4, 9, 6],
    ['rsb', 8, 2, 0, 6, 13, 22, 6], ['stg', 8, 2, 0, 6, 5, 14, 6], ['spa', 8, 1, 1, 6, 7, 21, 4], ['rbl', 8, 1, 0, 7, 8, 15, 3],
    ['gir', 8, 1, 0, 7, 5, 13, 3], ['rbs', 8, 1, 0, 7, 5, 27, 3], ['slo', 8, 0, 0, 8, 7, 27, 0], ['yb', 8, 0, 0, 8, 3, 24, 0],
  ],
  knockout: [
    ['플레이오프', '2025-02-11', 'bre', 'psg', 0, 3], ['플레이오프', '2025-02-11', 'mci', 'rma', 2, 3],
    ['플레이오프', '2025-02-11', 'juv', 'psv', 2, 1], ['플레이오프', '2025-02-11', 'spo', 'bvb', 0, 3],
    ['플레이오프', '2025-02-12', 'bru', 'ata', 2, 1], ['플레이오프', '2025-02-12', 'mon', 'ben', 0, 1],
    ['플레이오프', '2025-02-12', 'cel', 'bay', 1, 2], ['플레이오프', '2025-02-12', 'fey', 'mil', 1, 0],
    ['플레이오프', '2025-02-18', 'mil', 'fey', 1, 1], ['플레이오프', '2025-02-18', 'ata', 'bru', 1, 3],
    ['플레이오프', '2025-02-18', 'ben', 'mon', 3, 3], ['플레이오프', '2025-02-18', 'bay', 'cel', 1, 1],
    ['플레이오프', '2025-02-19', 'bvb', 'spo', 0, 0], ['플레이오프', '2025-02-19', 'psv', 'juv', 3, 1, { aet: true }],
    ['플레이오프', '2025-02-19', 'psg', 'bre', 7, 0], ['플레이오프', '2025-02-19', 'rma', 'mci', 3, 1],
    ['16강', '2025-03-04', 'bru', 'avl', 1, 3], ['16강', '2025-03-04', 'rma', 'atm', 2, 1],
    ['16강', '2025-03-04', 'psv', 'ars', 1, 7], ['16강', '2025-03-04', 'bvb', 'lil', 1, 1],
    ['16강', '2025-03-05', 'fey', 'int', 0, 2], ['16강', '2025-03-05', 'psg', 'liv', 0, 1],
    ['16강', '2025-03-05', 'bay', 'lev', 3, 0], ['16강', '2025-03-05', 'ben', 'bar', 0, 1],
    ['16강', '2025-03-11', 'bar', 'ben', 3, 1], ['16강', '2025-03-11', 'int', 'fey', 2, 1],
    ['16강', '2025-03-11', 'lev', 'bay', 0, 2], ['16강', '2025-03-11', 'liv', 'psg', 0, 1, { aet: true, pen: [1, 4] }],
    ['16강', '2025-03-12', 'lil', 'bvb', 1, 2], ['16강', '2025-03-12', 'avl', 'bru', 3, 0],
    ['16강', '2025-03-12', 'atm', 'rma', 1, 0, { aet: true, pen: [2, 4] }], ['16강', '2025-03-12', 'ars', 'psv', 2, 2],
    ['8강', '2025-04-08', 'ars', 'rma', 3, 0], ['8강', '2025-04-08', 'bay', 'int', 1, 2],
    ['8강', '2025-04-09', 'psg', 'avl', 3, 1], ['8강', '2025-04-09', 'bar', 'bvb', 4, 0],
    ['8강', '2025-04-15', 'bvb', 'bar', 3, 1], ['8강', '2025-04-15', 'avl', 'psg', 3, 2],
    ['8강', '2025-04-16', 'int', 'bay', 2, 2], ['8강', '2025-04-16', 'rma', 'ars', 1, 2],
    ['4강', '2025-04-29', 'ars', 'psg', 0, 1], ['4강', '2025-04-30', 'bar', 'int', 3, 3],
    ['4강', '2025-05-06', 'int', 'bar', 4, 3, { aet: true }], ['4강', '2025-05-07', 'psg', 'ars', 2, 1],
    ['결승', '2025-05-31', 'psg', 'int', 5, 0],
  ],
};

const CL_2025_26 = {
  year: 2026, season: 2025, label: '2025-26', title: '2025-26 챔피언스리그', clubs: true,
  // 2025-26 은 UEFA 공식 기록 (경기 수는 발표된 음바페만)
  leaders: {
    source: 'UEFA',
    goals: { min: 8, rows: [
      ['Kylian Mbappé', '킬리안 음바페', 'rma', 11, 15], ['Harry Kane', '해리 케인', 'bay', null, 14],
      ['Julián Álvarez', '훌리안 알바레스', 'atm', null, 10], ['Anthony Gordon', '앤서니 고든', 'new', null, 10],
      ['Khvicha Kvaratskhelia', '흐비차 크바라츠헬리아', 'psg', null, 10],
      ['Ousmane Dembélé', '우스만 뎀벨레', 'psg', null, 8], ['Erling Haaland', '엘링 홀란', 'mci', null, 8],
    ] },
    assists: { min: 5, rows: [
      ['Michael Olise', '마이클 올리세', 'bay', null, 8], ['Vinícius Júnior', '비니시우스 주니오르', 'rma', null, 8],
      ['Achraf Hakimi', '아슈라프 하키미', 'psg', null, 6], ['Khvicha Kvaratskhelia', '흐비차 크바라츠헬리아', 'psg', null, 6],
      ['Pierre-Emerick Aubameyang', '피에르에메릭 오바메양', 'mar', null, 5], ['Antoine Griezmann', '앙투안 그리즈만', 'atm', null, 5],
      ['Leandro Trossard', '레안드로 트로사르', 'ars', null, 5],
    ] },
  },
  leaguePhase: [
    ['ars', 8, 8, 0, 0, 23, 4, 24], ['bay', 8, 7, 0, 1, 22, 8, 21], ['liv', 8, 6, 0, 2, 20, 8, 18], ['tot', 8, 5, 2, 1, 17, 7, 17],
    ['bar', 8, 5, 1, 2, 22, 14, 16], ['che', 8, 5, 1, 2, 17, 10, 16], ['spo', 8, 5, 1, 2, 17, 11, 16], ['mci', 8, 5, 1, 2, 15, 9, 16],
    ['rma', 8, 5, 0, 3, 21, 12, 15], ['int', 8, 5, 0, 3, 15, 7, 15], ['psg', 8, 4, 2, 2, 21, 11, 14], ['new', 8, 4, 2, 2, 17, 7, 14],
    ['juv', 8, 3, 4, 1, 14, 10, 13], ['atm', 8, 4, 1, 3, 17, 15, 13], ['ata', 8, 4, 1, 3, 10, 10, 13], ['lev', 8, 3, 3, 2, 13, 14, 12],
    ['bvb', 8, 3, 2, 3, 19, 17, 11], ['oly', 8, 3, 2, 3, 10, 14, 11], ['bru', 8, 3, 1, 4, 15, 17, 10], ['gal', 8, 3, 1, 4, 9, 11, 10],
    ['mon', 8, 2, 4, 2, 8, 14, 10], ['qar', 8, 3, 1, 4, 13, 21, 10], ['bod', 8, 2, 3, 3, 14, 15, 9], ['ben', 8, 3, 0, 5, 10, 12, 9],
    ['mar', 8, 3, 0, 5, 11, 14, 9], ['paf', 8, 2, 3, 3, 8, 11, 9], ['usg', 8, 3, 0, 5, 8, 17, 9], ['psv', 8, 2, 2, 4, 16, 16, 8],
    ['ath', 8, 2, 2, 4, 9, 14, 8], ['nap', 8, 2, 2, 4, 9, 15, 8], ['cop', 8, 2, 2, 4, 12, 21, 8], ['aja', 8, 2, 0, 6, 8, 21, 6],
    ['ein', 8, 1, 1, 6, 10, 21, 4], ['sla', 8, 0, 3, 5, 5, 19, 3], ['vil', 8, 0, 1, 7, 5, 18, 1], ['kai', 8, 0, 1, 7, 7, 22, 1],
  ],
  knockout: [
    ['플레이오프', '2026-02-17', 'gal', 'juv', 5, 2], ['플레이오프', '2026-02-17', 'mon', 'psg', 2, 3],
    ['플레이오프', '2026-02-17', 'bvb', 'ata', 2, 0], ['플레이오프', '2026-02-17', 'ben', 'rma', 0, 1],
    ['플레이오프', '2026-02-18', 'qar', 'new', 1, 6], ['플레이오프', '2026-02-18', 'bru', 'atm', 3, 3],
    ['플레이오프', '2026-02-18', 'bod', 'int', 3, 1], ['플레이오프', '2026-02-18', 'oly', 'lev', 0, 2],
    ['플레이오프', '2026-02-24', 'atm', 'bru', 4, 1], ['플레이오프', '2026-02-24', 'lev', 'oly', 0, 0],
    ['플레이오프', '2026-02-24', 'int', 'bod', 1, 2], ['플레이오프', '2026-02-24', 'new', 'qar', 3, 2],
    ['플레이오프', '2026-02-25', 'ata', 'bvb', 4, 1], ['플레이오프', '2026-02-25', 'juv', 'gal', 3, 2, { aet: true }],
    ['플레이오프', '2026-02-25', 'psg', 'mon', 2, 2], ['플레이오프', '2026-02-25', 'rma', 'ben', 2, 1],
    ['16강', '2026-03-10', 'gal', 'liv', 1, 0], ['16강', '2026-03-10', 'ata', 'bay', 1, 6],
    ['16강', '2026-03-10', 'atm', 'tot', 5, 2], ['16강', '2026-03-10', 'new', 'bar', 1, 1],
    ['16강', '2026-03-11', 'lev', 'ars', 1, 1], ['16강', '2026-03-11', 'bod', 'spo', 3, 0],
    ['16강', '2026-03-11', 'psg', 'che', 5, 2], ['16강', '2026-03-11', 'rma', 'mci', 3, 0],
    ['16강', '2026-03-17', 'spo', 'bod', 5, 0, { aet: true }], ['16강', '2026-03-17', 'ars', 'lev', 2, 0],
    ['16강', '2026-03-17', 'che', 'psg', 0, 3], ['16강', '2026-03-17', 'mci', 'rma', 1, 2],
    ['16강', '2026-03-18', 'bar', 'new', 7, 2], ['16강', '2026-03-18', 'bay', 'ata', 4, 1],
    ['16강', '2026-03-18', 'liv', 'gal', 4, 0], ['16강', '2026-03-18', 'tot', 'atm', 3, 2],
    ['8강', '2026-04-07', 'spo', 'ars', 0, 1], ['8강', '2026-04-07', 'rma', 'bay', 1, 2],
    ['8강', '2026-04-08', 'bar', 'atm', 0, 2], ['8강', '2026-04-08', 'psg', 'liv', 2, 0],
    ['8강', '2026-04-14', 'atm', 'bar', 1, 2], ['8강', '2026-04-14', 'liv', 'psg', 0, 2],
    ['8강', '2026-04-15', 'ars', 'spo', 0, 0], ['8강', '2026-04-15', 'bay', 'rma', 4, 3],
    ['4강', '2026-04-28', 'psg', 'bay', 5, 4], ['4강', '2026-04-29', 'atm', 'ars', 1, 1],
    ['4강', '2026-05-05', 'ars', 'atm', 1, 0], ['4강', '2026-05-06', 'bay', 'psg', 1, 1],
    ['결승', '2026-05-30', 'psg', 'ars', 1, 1, { aet: true, pen: [4, 3] }],
  ],
};

/** 대회(외부 ID) → 지난 대회들 (최근 대회부터) */
const PAST = {
  2000: [WORLD_CUP_2022, WORLD_CUP_2018], // 월드컵
  2018: [EURO_2024, EURO_2020, EURO_2016], // 유로
  2001: [CL_2025_26, CL_2024_25],         // 챔피언스리그 (year = 결승이 열린 해, season = football-data 시즌 번호)
};

/** 이 대회의 지난 대회 연도들 [{ year, title }] (최근부터, 없으면 빈 배열). leaders: true 면 득점 · 도움 기록이 있는 대회만 */
export const pastYears = (externalId, { leaders = false } = {}) => (PAST[externalId] || [])
  .filter((e) => !leaders || e.leaders)
  .map(({ year, title, season, label }) => ({ year, title, season: season ?? year, label: label ?? String(year) }));

/**
 * 지난 대회 득점 · 도움 순위 (type: 'goals' | 'assists'). 없으면 null.
 * @return { title, min, rows: [{ rank, name, koreanName, team, played, goals | assists, korean }], koreans: [...같은 모양] }
 *         rank 는 같은 기록이면 같은 순위 (1, 2, 3, 3, 5 …)
 */
export function pastLeaders(externalId, year, type) {
  const e = (PAST[externalId] || []).find((x) => x.year === year);
  const board = e?.leaders?.[type];
  if (!board) return null;
  // 팀: 나라는 국기, 클럽은 엠블럼을 나중에 영문 이름으로 찾음 (id 는 링크가 안 생기게 null)
  const teamOf = (code) => (e.clubs ? { ...club(code), id: null } : { id: null, name: TEAM_NAMES[code] || code, logoUrl: flagUrl(code) });
  const row = ([name, koreanName, code, played, value], rank) => ({
    rank, name, koreanName, team: teamOf(code),
    played, [type]: value, korean: code === 'kr', playerId: null,
  });
  const rows = board.rows.map((r, i) => {
    const rank = 1 + board.rows.filter((x) => x[4] > r[4]).length;
    return row(r, rank);
  });
  // 표 밖 한국 선수: 순위 = 기록이 더 좋은 선수 수 + 1 (표에 없는 같은 기록 선수는 몰라서 "N위권"으로 봄)
  const koreans = (e.leaders.koreans?.[type] || []).map((r) => row(r, 1 + rows.filter((x) => x[type] > r[4]).length));
  return { title: e.title, min: board.min, source: e.leaders.source, clubs: !!e.clubs, rows, koreans };
}

/** 국기 코드 → 대진표용 팀 (숫자 id 는 음수: DB 팀과 안 겹치게, 코드 목록 순서로 고정) */
const CODES = Object.keys(TEAM_NAMES);
const team = (code) => ({ id: -(CODES.indexOf(code) + 1), name: TEAM_NAMES[code] || code, logoUrl: flagUrl(code) });

/** 클럽 키 → 대진표용 팀 (엠블럼은 나중에 서버에서 영문 이름으로 찾아 채움: withCrests) */
const CLUB_CODES = Object.keys(CLUBS);
const club = (code) => ({ id: -(1000 + CLUB_CODES.indexOf(code)), name: CLUBS[code]?.name || code, logoUrl: null, en: CLUBS[code]?.en || [] });

/** 경기 한 줄 → 서버 경기 응답과 같은 모양 (경기 상세가 없어서 id: null) */
const fixture = ({ round, matchday, date, home, away, hs, as, extra = {} }, make = team) => ({
  id: null, round, matchday, status: 'FINISHED', kickoffAt: `${date}T21:00:00`,
  home: make(home), away: make(away), homeScore: hs, awayScore: as, aet: !!extra.aet,
  homePenalty: extra.pen?.[0] ?? null, awayPenalty: extra.pen?.[1] ?? null,
});

/**
 * 지난 대회 하나 (year 를 안 주면 가장 최근 대회). 없으면 null.
 * @return { year, title, advanceNote,
 *           groups: [{ name, table: [{ rank, team, played, won, draw, lost, goalsFor, goalsAgainst, points, advanced }], fixtures }],
 *           knockout: [{ round, fixtures }] }  — 순위표의 승 · 무 · 패 · 득실 · 승점은 경기 결과로 계산, 순서는 공식 순위
 */
export function pastEdition(externalId, year) {
  const list = PAST[externalId] || [];
  const e = year == null ? list[0] : list.find((x) => x.year === year);
  if (!e) return null;
  const make = e.clubs ? club : team;
  const groups = (e.groups || []).map((grp) => {
    const rows = Object.fromEntries(grp.order.map((code) => [code, {
      team: team(code), played: 0, won: 0, draw: 0, lost: 0, goalsFor: 0, goalsAgainst: 0, points: 0,
      advanced: grp.advanced.includes(code),
    }]));
    const add = (code, gf, ga) => {
      const r = rows[code];
      r.played += 1; r.goalsFor += gf; r.goalsAgainst += ga;
      if (gf > ga) { r.won += 1; r.points += 3; } else if (gf === ga) { r.draw += 1; r.points += 1; } else r.lost += 1;
    };
    const fixtures = grp.matches.map(([date, home, away, hs, as], i) => {
      add(home, hs, as);
      add(away, as, hs);
      return fixture({ round: `조별리그 ${grp.name}조`, matchday: Math.floor(i / 2) + 1, date, home, away, hs, as });
    });
    return { name: grp.name, table: grp.order.map((code, i) => ({ rank: i + 1, ...rows[code] })), fixtures };
  });
  const rounds = new Map();
  for (const [round, date, home, away, hs, as, extra] of e.knockout) {
    if (!rounds.has(round)) rounds.set(round, []);
    rounds.get(round).push(fixture({ round, date, home, away, hs, as, extra }, make));
  }
  // 챔스 리그 페이즈 순위표 (조 대신 36팀 한 표)
  const leaguePhase = e.leaguePhase?.map(([code, played, won, draw, lost, goalsFor, goalsAgainst, points], i) => ({
    rank: i + 1, team: make(code), played, won, draw, lost, goalsFor, goalsAgainst, points,
  })) ?? null;
  return {
    year: e.year, title: e.title, advanceNote: e.advanceNote, groups, leaguePhase, clubs: !!e.clubs,
    knockout: [...rounds].map(([round, fixtures]) => ({ round, fixtures })),
  };
}

/** 클럽 기록에 나오는 영문 이름 전부 (엠블럼 찾기용) */
export function crestNamesOf(edition) {
  if (!edition?.clubs) return [];
  const names = new Set();
  const add = (t) => t?.en?.forEach((n) => names.add(n));
  edition.leaguePhase?.forEach((r) => add(r.team));
  edition.knockout.forEach((r) => r.fixtures.forEach((f) => { add(f.home); add(f.away); }));
  return [...names];
}

/** 서버에서 찾은 엠블럼(영문 이름 → 주소)을 팀에 채운 새 기록 (못 찾은 팀은 이름 약자 원) */
export function withCrests(edition, logos) {
  if (!edition?.clubs || !logos) return edition;
  const fill = (t) => (t?.en ? { ...t, logoUrl: t.en.map((n) => logos[n]).find(Boolean) || null } : t);
  return {
    ...edition,
    leaguePhase: edition.leaguePhase?.map((r) => ({ ...r, team: fill(r.team) })) ?? null,
    knockout: edition.knockout.map((r) => ({ ...r, fixtures: r.fixtures.map((f) => ({ ...f, home: fill(f.home), away: fill(f.away) })) })),
  };
}
