/*
 * 축구 사전 데이터 (용어 · 더비/라이벌 매치).
 * 새 항목은 배열에 객체 하나를 추가하면 화면에 바로 나와요.
 * - 용어: { id, ko, en, category, desc, see?: [관련 용어 id] }
 * - 더비: { id, name, en, country, teams: [{ ko, en: [영문 이름들] }, …], since?, summary, origin: [문단], points: [한 줄 사실], terms?: [용어 id] }
 *   teams.en 에 football-data.org 팀 이름(짧은 이름·정식 이름)을 적으면 우리 사이트 팀 페이지로 연결돼요.
 */

export const TERM_CATEGORIES = [
  { key: 'rule', label: '경기 규칙' },
  { key: 'tactic', label: '전술' },
  { key: 'position', label: '포지션' },
  { key: 'stat', label: '기록 · 통계' },
  { key: 'competition', label: '대회 · 리그' },
  { key: 'transfer', label: '이적 · 계약' },
  { key: 'culture', label: '팬 문화' },
];

export const TERMS = [
  // ── 경기 규칙 ──
  { id: 'offside', ko: '오프사이드', en: 'Offside', category: 'rule',
    desc: '공이 패스되는 순간, 공격수가 공과 상대 팀 끝에서 두 번째 선수(보통 마지막 수비수)보다 상대 골라인에 더 가까이 있으면서 플레이에 관여하면 반칙이에요. 자기 진영에 있거나 스로인·골킥·코너킥을 받을 때는 오프사이드가 아니에요.',
    see: ['var', 'offside-trap'] },
  { id: 'var', ko: 'VAR', en: 'Video Assistant Referee', category: 'rule',
    desc: '비디오 판독 심판. 득점, 페널티킥, 퇴장, 선수 착오 같은 경기 결과를 바꾸는 장면에서 주심의 "명백하고 분명한 실수"를 영상으로 확인해 알려 줘요. 최종 판정은 주심이 내려요.', see: ['offside'] },
  { id: 'penalty', ko: '페널티킥 (PK)', en: 'Penalty Kick', category: 'rule',
    desc: '수비 팀이 자기 페널티 지역 안에서 직접 프리킥에 해당하는 반칙을 하면, 골문에서 11m 떨어진 페널티 마크에서 키커와 골키퍼만 맞서 차는 킥이에요.', see: ['shootout'] },
  { id: 'shootout', ko: '승부차기', en: 'Penalty Shoot-out', category: 'rule',
    desc: '토너먼트에서 연장전까지 비기면 양 팀이 번갈아 5명씩 페널티킥을 차서 승자를 정해요. 5명 뒤에도 같으면 한 명씩 더 차는 서든데스로 가요. 기록상 경기 결과는 무승부예요.', see: ['penalty'] },
  { id: 'advantage', ko: '어드밴티지', en: 'Advantage', category: 'rule',
    desc: '반칙이 있었지만 반칙당한 팀이 계속 공격하는 게 더 유리할 때 주심이 휘슬을 불지 않고 경기를 이어 가는 것. 두 팔을 앞으로 뻗는 신호로 알려요.' },
  { id: 'cards', ko: '옐로카드 · 레드카드', en: 'Yellow / Red Card', category: 'rule',
    desc: '옐로카드는 경고, 레드카드는 퇴장이에요. 한 경기에서 경고를 두 장 받으면 퇴장이고, 퇴장당한 팀은 남은 시간을 한 명 적게 뛰어요. 리그마다 누적 경고가 쌓이면 다음 경기에 못 나와요.' },
  { id: 'handball', ko: '핸드볼 반칙', en: 'Handball', category: 'rule',
    desc: '선수가 손이나 팔(어깨 아래)로 일부러 공을 건드리거나, 팔을 부자연스럽게 크게 벌려 몸을 키운 상태에서 공에 맞으면 반칙이에요. 골키퍼는 자기 페널티 지역 안에서만 손을 쓸 수 있어요.' },
  { id: 'added-time', ko: '추가 시간', en: 'Added Time / Stoppage Time', category: 'rule',
    desc: '전반·후반 45분이 끝난 뒤 교체, 부상 치료, VAR 확인 등으로 흘려보낸 시간을 더해 주는 시간이에요. 대기심이 전광판으로 최소 추가 시간을 알려요.' },
  { id: 'own-goal', ko: '자책골', en: 'Own Goal', category: 'rule',
    desc: '수비하는 팀 선수 몸에 맞고 자기 골문으로 들어간 골. 상대 팀 득점으로 기록돼요.' },
  { id: 'free-kick', ko: '직접 · 간접 프리킥', en: 'Direct / Indirect Free Kick', category: 'rule',
    desc: '직접 프리킥은 바로 골문을 노릴 수 있고, 간접 프리킥은 다른 선수가 한 번 더 공을 건드려야 골로 인정돼요. 간접 프리킥 때 주심은 한 팔을 위로 들어 알려요.' },

  // ── 전술 ──
  { id: 'gegenpressing', ko: '게겐프레싱', en: 'Gegenpressing', category: 'tactic',
    desc: '"역압박"이라는 뜻의 독일어. 공을 빼앗긴 직후 바로 여러 명이 달려들어 다시 빼앗는 전술이에요. 위르겐 클롭 감독이 도르트문트·리버풀에서 유행시켰어요.', see: ['high-press'] },
  { id: 'high-press', ko: '전방 압박 (하이 프레스)', en: 'High Press', category: 'tactic',
    desc: '상대 진영 깊숙한 곳에서부터 공을 가진 선수를 압박해 빌드업을 방해하는 수비 방식. 공을 높은 위치에서 빼앗으면 곧바로 득점 기회가 생겨요.', see: ['gegenpressing', 'build-up'] },
  { id: 'build-up', ko: '빌드업', en: 'Build-up', category: 'tactic',
    desc: '골키퍼와 수비수부터 짧은 패스로 공을 차근차근 앞으로 전개하는 과정. 압박을 풀어내는 능력이 좋은 팀일수록 빌드업이 안정적이에요.' },
  { id: 'tiki-taka', ko: '티키타카', en: 'Tiki-taka', category: 'tactic',
    desc: '짧은 패스를 빠르게 주고받으며 점유율을 높게 가져가는 스타일. 2000년대 후반~2010년대 초 과르디올라의 바르셀로나와 스페인 대표팀이 상징이에요.', see: ['possession'] },
  { id: 'counter', ko: '역습 (카운터어택)', en: 'Counter-attack', category: 'tactic',
    desc: '상대 공격을 막아 낸 뒤, 상대 수비가 정비되기 전에 빠르게 공격으로 전환해 골을 노리는 것.' },
  { id: 'park-the-bus', ko: '텐백 (버스 세우기)', en: 'Park the Bus', category: 'tactic',
    desc: '거의 모든 선수가 자기 진영으로 내려와 수비에만 집중하는 극단적인 수비 전술을 놀리듯 부르는 말. "골문 앞에 버스를 세웠다"는 표현에서 왔어요.' },
  { id: 'offside-trap', ko: '오프사이드 트랩', en: 'Offside Trap', category: 'tactic',
    desc: '상대가 패스하는 순간 수비 라인을 일제히 앞으로 올려 공격수를 오프사이드 위치에 두는 수비 기술. 타이밍이 어긋나면 일대일 위기를 맞아요.', see: ['offside'] },
  { id: 'half-space', ko: '하프 스페이스', en: 'Half-space', category: 'tactic',
    desc: '경기장을 세로로 다섯 칸으로 나눴을 때 중앙과 측면 사이의 두 칸. 수비가 누가 막을지 애매해서 공격 전개에 유리한 공간으로 꼽혀요.' },
  { id: 'inverted', ko: '인버티드 윙어 · 인버티드 풀백', en: 'Inverted Winger / Full-back', category: 'tactic',
    desc: '인버티드 윙어는 주발과 반대쪽 측면에 서서(예: 왼발잡이가 오른쪽) 안으로 파고들어 슛을 노리는 윙어예요. 인버티드 풀백은 공격할 때 측면이 아니라 중앙 미드필더 자리로 들어가는 풀백이에요.' },
  { id: 'false-nine', ko: '펄스 나인 (가짜 9번)', en: 'False Nine', category: 'tactic',
    desc: '최전방 공격수(9번) 자리에 서지만 미드필드로 내려와 공을 받고 동료에게 공간을 만들어 주는 공격수. 센터백이 따라 나오면 그 뒷공간을 다른 선수가 파고들어요.', see: ['striker'] },
  { id: 'possession', ko: '점유율', en: 'Possession', category: 'tactic',
    desc: '경기 중 한 팀이 공을 가지고 있던 시간의 비율. 점유율이 높다고 꼭 이기는 건 아니어서 역습 위주 팀은 일부러 낮게 가져가기도 해요.' },

  // ── 포지션 ──
  { id: 'gk', ko: '골키퍼 (GK)', en: 'Goalkeeper', category: 'position',
    desc: '골문을 지키는 선수. 자기 페널티 지역 안에서는 손을 쓸 수 있어요. 요즘은 발로 빌드업에 참여하는 "스위퍼 키퍼"도 많아요.', see: ['clean-sheet'] },
  { id: 'cb', ko: '센터백 (CB)', en: 'Centre-back', category: 'position',
    desc: '수비 라인 가운데에 서는 중앙 수비수. 공중볼 경합, 상대 공격수 마킹, 빌드업 첫 패스를 맡아요.' },
  { id: 'fullback', ko: '풀백 · 윙백', en: 'Full-back / Wing-back', category: 'position',
    desc: '풀백은 포백의 양쪽 측면 수비수, 윙백은 스리백 전술에서 측면 전체를 오르내리는 더 공격적인 측면 선수예요.', see: ['inverted'] },
  { id: 'dm', ko: '수비형 미드필더 (DM · 6번)', en: 'Defensive Midfielder', category: 'position',
    desc: '수비 라인 바로 앞에서 상대 공격을 끊고 공을 배급하는 미드필더. 수비 보호 역할이 강하면 "홀딩 미드필더", 패스 배급이 강하면 "레지스타"라고도 불러요.' },
  { id: 'am', ko: '공격형 미드필더 (AM · 10번)', en: 'Attacking Midfielder', category: 'position',
    desc: '공격진 바로 뒤에서 결정적인 패스와 슛을 만드는 창의적인 선수. 등번호 10번이 상징이에요.' },
  { id: 'winger', ko: '윙어', en: 'Winger', category: 'position',
    desc: '측면 공격수. 빠른 드리블로 측면을 돌파해 크로스를 올리거나 안으로 파고들어 슛을 노려요.', see: ['inverted'] },
  { id: 'striker', ko: '스트라이커 (ST · 9번)', en: 'Striker / Centre-forward', category: 'position',
    desc: '최전방 중앙 공격수. 득점이 가장 큰 임무예요. 몸싸움으로 공을 지켜 주는 "타깃맨", 수비 뒷공간을 노리는 "침투형" 등으로 나눠 불러요.', see: ['false-nine'] },

  // ── 기록 · 통계 ──
  { id: 'xg', ko: '기대 득점 (xG)', en: 'Expected Goals', category: 'stat',
    desc: '슈팅 위치·각도·상황을 바탕으로 그 슈팅이 골이 될 확률을 0~1 사이로 매긴 값. 한 경기 xG 합계는 "들어갈 만했던 골 수"로 볼 수 있어요.' },
  { id: 'clean-sheet', ko: '클린시트', en: 'Clean Sheet', category: 'stat',
    desc: '한 경기 동안 한 골도 내주지 않은 것. 골키퍼와 수비진의 대표 기록이에요.' },
  { id: 'hat-trick', ko: '해트트릭', en: 'Hat-trick', category: 'stat',
    desc: '한 선수가 한 경기에서 세 골을 넣는 것. 왼발·오른발·헤더로 한 골씩 넣으면 "퍼펙트 해트트릭"이라고 불러요.' },
  { id: 'brace', ko: '멀티골 (브레이스)', en: 'Brace', category: 'stat',
    desc: '한 선수가 한 경기에서 두 골을 넣는 것. 영어로는 브레이스(brace)라고 해요.' },
  { id: 'assist', ko: '도움 (어시스트)', en: 'Assist', category: 'stat',
    desc: '골을 넣은 선수에게 마지막 패스를 준 것. 대회마다 인정 기준이 조금씩 달라요.' },
  { id: 'goal-diff', ko: '골득실', en: 'Goal Difference', category: 'stat',
    desc: '넣은 골에서 내준 골을 뺀 값. 리그에서 승점이 같을 때 순위를 가리는 대표적인 기준이에요. (대회에 따라 상대 전적을 먼저 보기도 해요)' },

  // ── 대회 · 리그 ──
  { id: 'big-five', ko: '5대 리그', en: 'Big Five Leagues', category: 'competition',
    desc: '잉글랜드 프리미어리그, 스페인 라리가, 이탈리아 세리에 A, 독일 분데스리가, 프랑스 리그 1. 유럽에서 가장 수준과 규모가 큰 다섯 리그를 말해요.' },
  { id: 'ucl', ko: '챔피언스리그 (UCL)', en: 'UEFA Champions League', category: 'competition',
    desc: '유럽 각국 리그 상위 팀이 모여 겨루는 최고 권위의 클럽 대회. 리그 페이즈를 거쳐 토너먼트로 우승팀을 가려요.' },
  { id: 'treble', ko: '트레블', en: 'Treble', category: 'competition',
    desc: '한 시즌에 자국 리그, 자국 컵 대회, 챔피언스리그 세 개를 모두 우승하는 것. 유럽에서도 몇 팀만 해낸 대기록이에요.' },
  { id: 'relegation', ko: '승격 · 강등', en: 'Promotion / Relegation', category: 'competition',
    desc: '리그 하위 팀은 다음 시즌 아래 리그로 내려가고(강등), 아래 리그 상위 팀은 올라오는(승격) 제도. 유럽 축구 리그의 기본 구조예요.' },
  { id: 'matchday', ko: '라운드 (매치데이)', en: 'Matchday', category: 'competition',
    desc: '리그에서 모든 팀이 한 경기씩 치르는 단위. 20개 팀 리그는 홈·원정을 한 번씩 해서 38라운드까지 치러요.' },

  // ── 이적 · 계약 ──
  { id: 'transfer-window', ko: '이적시장', en: 'Transfer Window', category: 'transfer',
    desc: '선수를 사고팔 수 있도록 정해 둔 기간. 유럽은 보통 여름(시즌 사이)과 겨울(1월) 두 번 열려요.' },
  { id: 'loan', ko: '임대', en: 'Loan', category: 'transfer',
    desc: '소속은 원래 팀에 둔 채 정해진 기간 동안 다른 팀에서 뛰는 것. 임대 뒤에 완전 이적할 수 있는 "완전 이적 옵션"을 붙이기도 해요.' },
  { id: 'free-transfer', ko: '자유 이적 (FA)', en: 'Free Transfer', category: 'transfer',
    desc: '계약이 끝난 선수가 이적료 없이 새 팀으로 옮기는 것. 계약이 6개월 이하로 남으면 다른 나라 리그 팀과 미리 이적 협상을 할 수 있어요.' },
  { id: 'release-clause', ko: '바이아웃 (방출 조항)', en: 'Release Clause', category: 'transfer',
    desc: '계약서에 정해 둔 금액을 내면 원소속 팀 동의 없이도 선수를 데려갈 수 있는 조항. 스페인 리그는 모든 계약에 반드시 넣어야 해요.' },
  { id: 'here-we-go', ko: 'Here we go', en: 'Here we go', category: 'transfer',
    desc: '이적 전문 기자 파브리치오 로마노가 이적이 사실상 확정됐을 때 쓰는 말. 팬들 사이에서 "이적 확정"을 뜻하는 유행어가 됐어요.' },

  // ── 팬 문화 ──
  { id: 'derby', ko: '더비', en: 'Derby', category: 'culture',
    desc: '같은 도시나 지역 팀끼리의 경기. 영국 더비셔 지방의 오래된 민속 축구에서 왔다는 설이 널리 알려져 있어요. 요즘은 지역과 상관없는 큰 라이벌전도 더비라고 불러요.' },
  { id: 'clasico', ko: '클라시코', en: 'Clásico', category: 'culture',
    desc: '스페인어로 "고전". 오래되고 의미가 큰 라이벌전을 부르는 말로, 레알 마드리드와 바르셀로나의 엘 클라시코가 대표적이에요. 독일 "데어 클라시커", 프랑스 "르 클라시크"처럼 다른 나라에서도 따라 쓰여요.' },
  { id: 'ultras', ko: '울트라스', en: 'Ultras', category: 'culture',
    desc: '경기장에서 응원을 이끄는 열성 서포터 단체. 대형 현수막(티포), 홍염, 응원가로 분위기를 만들어요.' },
  { id: 'tifo', ko: '티포', en: 'Tifo', category: 'culture',
    desc: '경기 시작 전 관중석 전체를 덮는 대형 카드 섹션이나 현수막 퍼포먼스. 이탈리아어 "응원(tifo)"에서 온 말이에요.' },
  { id: 'twelfth-man', ko: '12번째 선수', en: 'The 12th Man', category: 'culture',
    desc: '경기장의 팬을 뜻하는 말. 열한 명의 선수와 함께 뛰는 열두 번째 선수라는 뜻으로, 일부 팀은 등번호 12번을 팬에게 바치고 비워 둬요.' },
];

export const DERBIES = [
  {
    id: 'roses', name: '로즈 더비', en: 'Roses Derby (Roses Rivalry)', country: '잉글랜드',
    teams: [{ ko: '맨체스터 유나이티드', en: ['Man United', 'Manchester United FC'] }, { ko: '리즈 유나이티드', en: ['Leeds United', 'Leeds United FC'] }],
    summary: '랭커셔(맨체스터)와 요크셔(리즈) 두 지방의 오래된 앙숙 관계가 축구로 이어진 라이벌전.',
    origin: [
      '이름은 15세기 영국의 왕위 다툼인 "장미 전쟁"에서 왔어요. 붉은 장미를 문장으로 쓴 랭커스터 가문과 흰 장미를 쓴 요크 가문이 30년 넘게 싸웠는데, 맨체스터는 랭커셔, 리즈는 요크셔에 속해 있어요.',
      '산업혁명 시기에는 랭커셔의 면직 산업과 요크셔의 모직 산업이 경쟁하면서 두 지역의 경쟁 의식이 이어졌어요.',
      '축구에서는 1960~70년대 맷 버스비 감독의 맨유와 돈 레비(Don Revie) 감독의 리즈가 잉글랜드 최강을 다투며 라이벌 관계가 뜨거워졌어요.',
    ],
    points: [
      '1992년 에릭 칸토나가 리즈에서 맨유로 이적하면서 리즈 팬들의 분노가 커졌어요.',
      '리즈가 하부 리그로 내려간 기간이 길어 맞대결이 드물었지만, 만나면 지금도 가장 뜨거운 경기 중 하나예요.',
    ],
    terms: ['derby'],
  },
  {
    id: 'north-west', name: '노스웨스트 더비', en: 'North West Derby', country: '잉글랜드',
    teams: [{ ko: '리버풀', en: ['Liverpool', 'Liverpool FC'] }, { ko: '맨체스터 유나이티드', en: ['Man United', 'Manchester United FC'] }],
    summary: '잉글랜드 북서부의 두 대도시, 그리고 잉글랜드에서 가장 많은 우승을 다퉈 온 두 명문의 맞대결.',
    origin: [
      '두 도시는 50km 남짓 떨어진 이웃이지만 산업혁명 때부터 경쟁 관계였어요. 리버풀은 항구 도시, 맨체스터는 공업 도시였는데, 1894년 맨체스터 선박 운하가 열리면서 맨체스터가 리버풀 항구를 거치지 않고 바다와 연결돼 두 도시의 감정이 크게 나빠졌어요.',
      '축구에서는 1960~80년대 리버풀이, 1990~2000년대 맨유가 잉글랜드 축구를 지배하며 "누가 최고 명문인가"를 두고 다퉜어요.',
    ],
    points: ['두 팀은 잉글랜드 1부 리그 최다 우승 기록을 놓고 오랫동안 엎치락뒤치락해 왔어요.'],
    terms: ['derby'],
  },
  {
    id: 'north-london', name: '노스런던 더비', en: 'North London Derby', country: '잉글랜드',
    teams: [{ ko: '아스널', en: ['Arsenal', 'Arsenal FC'] }, { ko: '토트넘 홋스퍼', en: ['Tottenham', 'Tottenham Hotspur FC'] }],
    summary: '런던 북부에서 이웃한 아스널과 토트넘의 라이벌전.',
    origin: [
      '아스널은 원래 템스강 남쪽 울리치에 있던 팀이었는데, 1913년 북런던 하이버리로 옮겨 오면서 토트넘의 "옆집"이 됐어요. 토트넘 팬들은 자기 지역에 들어온 팀을 반기지 않았어요.',
      '1919년 1부 리그 팀 수를 늘릴 때, 2부 6위였던 아스널이 투표로 1부에 올라가고 1부 꼴찌였던 토트넘은 2부로 내려가는 일이 생기면서 감정이 더 깊어졌어요.',
    ],
    points: ['손흥민이 토트넘에서 뛰며 한국 팬들에게도 가장 익숙한 더비가 됐어요.'],
    terms: ['derby'],
  },
  {
    id: 'manchester', name: '맨체스터 더비', en: 'Manchester Derby', country: '잉글랜드',
    teams: [{ ko: '맨체스터 시티', en: ['Man City', 'Manchester City FC'] }, { ko: '맨체스터 유나이티드', en: ['Man United', 'Manchester United FC'] }],
    since: 1881,
    summary: '같은 도시 맨체스터를 나눠 쓰는 두 팀의 맞대결.',
    origin: [
      '1881년 두 팀의 전신인 세인트 마크스(웨스트 고턴, 지금의 맨시티)와 뉴턴 히스(지금의 맨유)가 처음 맞붙은 것이 시작이에요.',
      '오랫동안 맨유가 앞서 "시끄러운 이웃"이라는 말까지 나왔지만, 2008년 맨시티가 새 구단주를 맞은 뒤 우승을 다투는 대등한 라이벌전이 됐어요.',
    ],
    points: ['같은 도시 더비라서 가족·친구끼리 응원 팀이 갈리는 경우가 많아요.'],
    terms: ['derby'],
  },
  {
    id: 'merseyside', name: '머지사이드 더비', en: 'Merseyside Derby', country: '잉글랜드',
    teams: [{ ko: '리버풀', en: ['Liverpool', 'Liverpool FC'] }, { ko: '에버턴', en: ['Everton', 'Everton FC'] }],
    summary: '리버풀 시를 가로지르는 머지강 이름을 딴, 같은 도시 두 팀의 더비.',
    origin: [
      '처음에는 에버턴이 안필드를 홈구장으로 썼어요. 1892년 구장 주인 존 홀딩과 임대료 문제로 다툰 에버턴이 구디슨 파크로 떠나자, 홀딩이 빈 안필드에 새 팀을 만든 것이 리버풀 FC예요.',
      '한 가족 안에서도 응원 팀이 갈리는 경우가 많아 "프렌들리 더비"라고 불렸지만, 경기장 안에서는 프리미어리그에서 퇴장이 가장 많이 나온 맞대결로도 유명해요.',
    ],
    points: ['2025년 에버턴이 새 경기장으로 옮기기 전까지, 두 구장(안필드와 구디슨 파크)은 공원 하나를 사이에 두고 걸어서 갈 수 있는 거리였어요.'],
    terms: ['derby', 'cards'],
  },
  {
    id: 'el-clasico', name: '엘 클라시코', en: 'El Clásico', country: '스페인',
    teams: [{ ko: '레알 마드리드', en: ['Real Madrid', 'Real Madrid CF'] }, { ko: '바르셀로나', en: ['Barça', 'FC Barcelona', 'Barcelona'] }],
    summary: '스페인의 수도 마드리드와 카탈루냐의 중심 바르셀로나, 세계에서 가장 유명한 라이벌전.',
    origin: [
      '축구 이전부터 이어진 지역 갈등이 배경이에요. 마드리드는 중앙 정부와 카스티야를, 바르셀로나는 독자적인 언어와 문화를 지닌 카탈루냐를 대표한다고 여겨져 왔어요.',
      '프랑코 독재 시절(1939~1975) 카탈루냐어 사용이 억압되면서, 바르셀로나 경기장은 카탈루냐 사람들이 정체성을 드러내는 장소가 됐어요. 바르사의 구호 "클럽 이상의 클럽(Més que un club)"도 이런 배경에서 나왔어요.',
      '1953년 알프레도 디 스테파노 영입을 두고 두 팀이 다툰 끝에 레알로 간 사건은 라이벌 관계를 결정적으로 키웠어요.',
    ],
    points: [
      '2000년 루이스 피구가 바르셀로나에서 레알로 이적했고, 2002년 캄 노우 맞대결에서 바르사 팬들이 그라운드에 돼지 머리를 던진 일이 유명해요.',
      '메시와 호날두가 함께 뛴 2009~2018년에는 전 세계가 가장 주목하는 경기가 됐어요.',
    ],
    terms: ['clasico'],
  },
  {
    id: 'madrid', name: '마드리드 더비', en: 'Derbi madrileño', country: '스페인',
    teams: [{ ko: '레알 마드리드', en: ['Real Madrid', 'Real Madrid CF'] }, { ko: '아틀레티코 마드리드', en: ['Atleti', 'Club Atlético de Madrid', 'Atletico Madrid'] }],
    summary: '스페인 수도 마드리드를 나눠 쓰는 두 팀의 더비.',
    origin: [
      '아틀레티코는 1903년 마드리드에 살던 바스크 출신 학생들이 아틀레틱 빌바오의 마드리드 지부로 만든 팀이에요. 그래서 줄무늬 유니폼과 이름이 빌바오와 닮았어요.',
      '흔히 레알은 부유층·권력층, 아틀레티코는 노동자 계층의 팀이라는 이미지로 대비돼 왔어요.',
    ],
    points: ['2014년과 2016년 챔피언스리그 결승에서 두 팀이 맞붙어 두 번 모두 레알이 이겼어요.'],
    terms: ['derby', 'ucl'],
  },
  {
    id: 'madonnina', name: '데르비 델라 마돈니나 (밀라노 더비)', en: 'Derby della Madonnina', country: '이탈리아',
    teams: [{ ko: '인터 밀란', en: ['Inter', 'FC Internazionale Milano'] }, { ko: 'AC 밀란', en: ['Milan', 'AC Milan'] }],
    since: 1908,
    summary: '같은 경기장(산 시로)을 함께 쓰는 밀라노 두 팀의 더비.',
    origin: [
      '이름은 밀라노 대성당 꼭대기의 성모 마리아상 "마돈니나"에서 왔어요. 도시의 상징을 걸고 싸운다는 뜻이에요.',
      '1908년 AC 밀란에서 외국인 선수 영입 문제로 갈라져 나온 사람들이 "인터나치오날레(국제)"라는 이름으로 인터를 만들었어요. 그래서 시작부터 서로 앙숙이었어요.',
    ],
    points: ['두 팀은 홈구장 산 시로(주세페 메아차)를 함께 써서, 더비 때는 같은 경기장 양쪽 골대 뒤를 두 팀 팬이 나눠 채워요.'],
    terms: ['derby', 'tifo'],
  },
  {
    id: 'capitale', name: '데르비 델라 카피탈레 (로마 더비)', en: 'Derby della Capitale', country: '이탈리아',
    teams: [{ ko: 'AS 로마', en: ['Roma', 'AS Roma'] }, { ko: '라치오', en: ['Lazio', 'SS Lazio'] }],
    summary: '수도 로마를 나눠 쓰는 두 팀의 더비. 이탈리아에서 가장 거친 더비 중 하나.',
    origin: [
      '라치오는 1900년에 생겼고, AS 로마는 1927년 로마의 여러 팀이 하나로 합쳐 만들어졌어요. 이때 라치오만 합병에 참여하지 않으면서 두 팀의 대립이 시작됐어요.',
      '두 팀 역시 같은 경기장(스타디오 올림피코)을 함께 써요.',
    ],
    points: ['더비 당일 로마 시내 곳곳이 두 팀 색(로마의 노랑·빨강, 라치오의 하늘색)으로 나뉘어요.'],
    terms: ['derby', 'ultras'],
  },
  {
    id: 'klassiker', name: '데어 클라시커', en: 'Der Klassiker', country: '독일',
    teams: [{ ko: '바이에른 뮌헨', en: ['Bayern', 'FC Bayern München'] }, { ko: '보루시아 도르트문트', en: ['Dortmund', 'Borussia Dortmund'] }],
    summary: '분데스리가 최강 바이에른과 그 대항마 도르트문트의 맞대결.',
    origin: [
      '같은 지역 팀이 아니라서 "더비"가 아닌 "클라시커(고전)"라는 이름이 붙었어요. 스페인의 엘 클라시코를 본떠 2000년대부터 널리 쓰였어요.',
      '1990년대 중반과 2010년대 초 도르트문트가 바이에른을 제치고 리그 우승을 하며 라이벌 관계가 커졌어요.',
    ],
    points: ['괴체, 레반도프스키, 훔멜스 같은 도르트문트 핵심 선수들이 바이에른으로 옮기면서 팬들의 감정이 더 깊어졌어요.'],
    terms: ['clasico'],
  },
  {
    id: 'revier', name: '레비어 더비', en: 'Revierderby', country: '독일',
    teams: [{ ko: '보루시아 도르트문트', en: ['Dortmund', 'Borussia Dortmund'] }, { ko: '샬케 04', en: ['Schalke', 'Schalke 04', 'FC Schalke 04'] }],
    summary: '독일 루르 탄광 지대(레비어)의 두 노동자 도시 팀이 맞붙는 더비.',
    origin: [
      '"레비어"는 탄광 지역이라는 뜻으로, 석탄과 철강 산업으로 성장한 루르 지방을 가리켜요. 두 도시는 30km 정도 떨어진 이웃이에요.',
      '두 팀 모두 광부와 노동자들이 키운 팀이라 지역 자존심이 걸린 경기로 여겨져요.',
    ],
    points: ['샬케가 2부 리그로 내려간 시즌에는 맞대결이 열리지 않지만, 두 팀 팬에게 가장 중요한 경기라는 건 변함없어요.'],
    terms: ['derby', 'relegation'],
  },
  {
    id: 'classique', name: '르 클라시크', en: 'Le Classique', country: '프랑스',
    teams: [{ ko: '파리 생제르맹', en: ['PSG', 'Paris Saint-Germain FC'] }, { ko: '마르세유', en: ['Marseille', 'Olympique de Marseille'] }],
    summary: '수도 파리와 남부 항구 도시 마르세유의 자존심 대결.',
    origin: [
      '프랑스에서 가장 큰 두 도시를 대표하는 팀이라 "수도 대 지방"의 대립 구도가 깔려 있어요.',
      '1980년대 후반~90년대 초 두 팀이 리그 우승을 다투면서 언론이 경기를 크게 다뤘고, 이때부터 프랑스 최고의 라이벌전으로 자리 잡았어요.',
    ],
    points: ['1993년 마르세유가 프랑스 팀 최초로 챔피언스리그 우승을 차지했고, 2025년 PSG가 두 번째 프랑스 우승팀이 됐어요.'],
    terms: ['clasico', 'ucl'],
  },
  {
    id: 'old-firm', name: '올드 펌', en: 'Old Firm', country: '스코틀랜드',
    teams: [{ ko: '셀틱', en: ['Celtic', 'Celtic FC'] }, { ko: '레인저스', en: ['Rangers', 'Rangers FC'] }],
    since: 1888,
    summary: '스코틀랜드 글래스고의 두 거인, 축구를 넘어 종교·정치 갈등까지 얽힌 더비.',
    origin: [
      '셀틱은 아일랜드계 가톨릭 이민자들을 돕기 위해 만들어진 팀이고, 레인저스는 개신교·영국 연합 지지 성향의 팬이 많은 팀이에요. 그래서 오랫동안 종교와 정치 갈등이 경기에 겹쳐 왔어요.',
      '"올드 펌(오래된 회사)"이라는 이름은, 두 팀이 라이벌 관계 덕분에 함께 돈을 벌었다는 뜻으로 붙었다고 알려져 있어요.',
    ],
    points: ['두 팀은 스코틀랜드 리그 우승을 거의 나눠 가져 왔어요.'],
    terms: ['derby'],
  },
  {
    id: 'de-klassieker', name: '데 클라시커', en: 'De Klassieker', country: '네덜란드',
    teams: [{ ko: '아약스', en: ['Ajax', 'AFC Ajax'] }, { ko: '페예노르트', en: ['Feyenoord', 'Feyenoord Rotterdam'] }],
    summary: '네덜란드 수도 암스테르담과 항구 도시 로테르담의 대결.',
    origin: [
      '암스테르담은 문화·금융의 중심, 로테르담은 유럽 최대 항구를 가진 노동자의 도시라는 이미지가 대비되면서 경쟁 의식이 생겼어요.',
      '두 팀 모두 1970년 무렵 유럽 대회를 제패한 명문이라 네덜란드 최고 라이벌전이 됐어요.',
    ],
    points: ['1970년 페예노르트가 네덜란드 팀 최초로 유러피언컵(지금의 챔피언스리그)을 들었고, 이듬해부터 아약스가 3년 연속 우승했어요.'],
    terms: ['clasico', 'ucl'],
  },
  {
    id: 'intercontinental', name: '이스탄불 더비 (인터컨티넨털 더비)', en: 'Intercontinental Derby', country: '튀르키예',
    teams: [{ ko: '갈라타사라이', en: ['Galatasaray', 'Galatasaray SK'] }, { ko: '페네르바흐체', en: ['Fenerbahçe', 'Fenerbahçe SK'] }],
    summary: '보스포루스 해협을 사이에 두고 유럽 쪽과 아시아 쪽에 자리한 두 팀의 더비.',
    origin: [
      '이스탄불은 해협을 사이에 두고 유럽과 아시아에 걸친 도시예요. 갈라타사라이는 유럽 쪽, 페네르바흐체는 아시아 쪽에 연고를 둬서 "대륙을 넘는 더비"라는 이름이 붙었어요.',
    ],
    points: ['홍염과 응원가로 가득 찬 경기장 분위기가 세계에서 가장 뜨거운 더비 중 하나로 꼽혀요.'],
    terms: ['derby', 'ultras'],
  },
  {
    id: 'superclasico', name: '수페르클라시코', en: 'Superclásico', country: '아르헨티나',
    teams: [{ ko: '보카 주니어스', en: ['Boca Juniors'] }, { ko: '리버 플레이트', en: ['River Plate'] }],
    summary: '아르헨티나 부에노스아이레스의 두 거인. 둘 다 같은 항구 동네 라 보카에서 태어났어요.',
    origin: [
      '두 팀 모두 부에노스아이레스의 항구 지역 라 보카에서 시작했어요. 리버 플레이트가 나중에 부유한 북쪽 동네(누녜스)로 옮기면서 "부자 팀(밀로나리오스)"이라는 별명이 붙었고, 보카는 서민 팀이라는 이미지가 굳어졌어요.',
    ],
    points: ['2018년 코파 리베르타도레스 결승에서 두 팀이 맞붙었는데, 안전 문제로 2차전이 스페인 마드리드에서 열렸어요.'],
    terms: ['clasico'],
  },
];

/* ── 팀 이름으로 더비 찾기 (경기 상세 배지 · 팀 연결용) ── */

/** 비교용 이름: 악센트·기호·대소문자 무시 ("Barça" → "barca") */
export function nameKey(name) {
  // NFD 로 악센트를 떼고 다시 NFC 로 합침 (한글이 자모로 쪼개진 채 남지 않게)
  return (name ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').normalize('NFC')
    .toLowerCase().replace(/[^a-z0-9가-힣]/g, '');
}

/** 우리 사이트 팀 이름이 더비의 그 팀인지 (영문 이름들 + 한글 이름) */
export function isSameTeam(derbyTeam, siteTeamName) {
  const key = nameKey(siteTeamName);
  if (!key) return false;
  if ([...derbyTeam.en, derbyTeam.ko].some((n) => nameKey(n) === key)) return true;
  // 한글 줄임 이름 ("토트넘" → 토트넘 홋스퍼)
  return /^[가-힣]{2,}$/.test(key) && nameKey(derbyTeam.ko).startsWith(key);
}

/** 두 팀이 맞붙는 더비 (순서 상관없음). 없으면 null */
export function findDerby(homeName, awayName) {
  return DERBIES.find(({ teams: [a, b] }) =>
    (isSameTeam(a, homeName) && isSameTeam(b, awayName)) || (isSameTeam(a, awayName) && isSameTeam(b, homeName))) ?? null;
}
