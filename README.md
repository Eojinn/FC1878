[![ci](https://github.com/Eojinn/FC1878/actions/workflows/ci.yml/badge.svg)](https://github.com/Eojinn/FC1878/actions/workflows/ci.yml)

# ⚽ FC1878

> 축구 팬을 위한 올인원 축구 커뮤니티 플랫폼
> *Since 1878 — Glory Glory.*

![Java](https://img.shields.io/badge/Java-21-b30000?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-Groovy-02303A?style=flat-square&logo=gradle&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?style=flat-square&logo=react&logoColor=black)
![Vite](https://img.shields.io/badge/Vite-7-646CFF?style=flat-square&logo=vite&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)
![Status](https://img.shields.io/badge/status-in%20development-C8102E?style=flat-square)

<p align="center">
<a href="#intro">프로젝트 소개</a> · <a href="#preview">화면 미리보기</a> · <a href="#features">주요 기능</a> · <a href="#quickstart">빠른 시작</a> · <a href="#test">테스트</a> · <a href="#stack">기술 스택</a> · <a href="#structure">프로젝트 구조</a> · <a href="#architecture">전체 아키텍처</a> · <a href="#db">DB 구조</a> · <a href="#security">보안 및 설정 관리</a> · <a href="#api">API 목록</a> · <a href="#data">데이터 · 동작 방식</a> · <a href="#convention">커밋 컨벤션</a> · <a href="#roadmap">로드맵</a>
</p>

<br/>

<a id="intro"></a>

## 📌 프로젝트 소개

**FC1878**은 축구 팬들이 모여 경기 정보, 승부예측, 커뮤니티 기능을 한곳에서 이용할 수 있는 웹 서비스입니다.
경기일정과 순위는 실제 데이터([football-data.org](https://www.football-data.org/))로 보여주고, 경기 결과에 따라 승부예측 포인트가 자동으로 쌓입니다.
선수 커리어 · 한글 이름 · 사진은 [Wikidata](https://www.wikidata.org) · 위키미디어 공용, 선수 세부 기록(평점 · 태클 · 선방 …)과 지금 등번호는 [API-Football](https://www.api-football.com/)(등번호는 Wikidata 로도 보충), 해외축구 뉴스는 네이버 뉴스 검색과 해외 매체 RSS(BBC Sport · ESPN · 가디언), AI 챗봇 · 기사 번역은 Google Gemini 를 씁니다.

- **Backend** : Spring Boot REST API + WebSocket(STOMP)
- **Frontend** : React + Vite (`frontend/` 폴더, 실행 방법은 `frontend/README.md`)
- **Infra** : Docker Compose(로컬 MySQL · Redis) · AWS (예정)
- **규모** : football-data.org 무료 대회 12개 · REST API 58개 · 테스트 클래스 37개 · Flyway 마이그레이션 V1~V35

<br/>

<a id="preview"></a>

## 🖼️ 화면 미리보기

<p align="center">
  <img src="docs/images/home.png" alt="홈: 자동 슬라이드 배너 · 리그 메뉴 · 내 팀 영역" width="900"/>
  <br/><sub><b>홈</b> · 자동으로 넘어가는 배너(빅매치 · 뉴스 · 인기글 · 이적시장 · 역대 우승 · 전술판), 왼쪽 리그 메뉴, 내 팀의 다음 경기 · 최근 결과 · 순위</sub>
</p>

<p align="center">
  <img src="docs/images/bracket.png" alt="월드컵 토너먼트 가로형 대진표" width="900"/>
  <br/><sub><b>토너먼트 대진표</b> · 양쪽에서 가운데 결승으로 모이는 가로형, 연결선 · 승부차기 · 우승 팀 표시</sub>
</p>

| 경기 상세 · AI 경기 리뷰 | 팬 평점 · MOM |
|---|---|
| <img src="docs/images/ai-review.png" alt="경기 상세와 AI 경기 리뷰" width="440"/> | <img src="docs/images/fan-ratings.png" alt="팬 평점과 MOM 투표" width="440"/> |
| 결과 · 순위 · 팬 평점만 보고 Gemini 가 쓰는 리뷰 | 경기 재미도 · 팬 선정 MOM · 팀별 선수 평균 평점 |
| **두 팀 순위 비교** | **상대 전적** |
| <img src="docs/images/team-compare.png" alt="두 팀 순위 비교" width="440"/> | <img src="docs/images/head-to-head.png" alt="상대 전적" width="440"/> |
| 순위 · 구역 · 승점 차 막대, 더 나은 기록은 ▲ | 최근 맞대결을 이번 경기 홈 / 원정 기준으로 |

| 전술판 | AI 축구 챗봇 |
|---|---|
| <img src="docs/images/tactic-board.png" alt="전술판" width="520"/> | <img src="docs/images/ai-chatbot.png" alt="AI 축구 챗봇" width="360"/> |
| 두 팀 포메이션 · 드래그 · 패스 / 침투 화살표 · 벤치 교체 | 사이트 DB 를 조회해 답하고, 선수 페이지 · 축구 사전 링크를 붙임 |

| 실시간 순위표 | 해외 매체 뉴스 (AI 번역) |
|---|---|
| <img src="docs/images/live-standings.png" alt="실시간 순위표" width="440"/> | <img src="docs/images/global-news.png" alt="해외 매체 뉴스 AI 번역" width="440"/> |
| 방금 끝난 경기 스코어로 승점 · 순위를 다시 계산(▲▼ 순위 변화, +승점) | BBC · ESPN · 가디언 기사 제목 · 요약을 한국어로, 원제 · "AI 번역" 표시 |

| 실시간 스코어 작은 창 | 다른 사이트 위에서도 (항상 위 창) |
|---|---|
| <img src="docs/images/mini-score.png" alt="경기 상세에서 작은 창으로 띄우기" width="520"/> | <img src="docs/images/mini-score-pip.png" alt="다른 사이트 위에 떠 있는 스코어 창" width="360"/> |
| 경기 상세 "📌 작은 창으로 띄우기" → 다른 화면에서도 구석에 스코어 | ⧉ 로 꺼내면 브라우저 밖 작은 창이 다른 사이트 · 프로그램 위에 떠 있음 (크롬 · 엣지) |

<br/>

<a id="features"></a>

## ✨ 주요 기능

묶음마다 아래의 **자세히** 를 펼치면 화면별 세부 동작을 볼 수 있습니다.

### ⚽ 경기 · 순위 · 기록

- **경기일정 · 실시간 스코어** — 날짜 · 리그 · 팀별 일정, WebSocket 으로 스코어가 새로고침 없이 바뀜
- **순위** — 위쪽 탭 **팀 순위 · 통계 · 역대 우승**. 12개 대회 순위표 · 구역 색 · **실시간 순위표**, 월드컵 · 유로 · 챔스 조별리그 / **가로형 대진표** / 지난 대회 연도별
- **통계** — 순위 화면의 "통계" 탭: **팀 기록**(득점 · 실점 · 무실점 · 홈/원정 · 연승)과 **선수 기록**(득점 · 도움 · 공격포인트를 포지션별로, 지난 월드컵 · 유로 · 챔스 득점 · 도움)
- **선수 세부 기록** — 같은 선수 기록 탭의 "세부": API-Football **평점 · 태클 · 가로채기 · 블록 · 경합 · 드리블 · 키패스 · 유효 슈팅 · 선방 · 경고** (무료 플랜이라 2024-25 시즌)
- **경기 상세 순위 비교** — 두 팀 순위 · 승점 차 · 득실 · 최근 5경기를 나란히
- **경기 라인업** — 포메이션 그라운드 · 교체 명단 (데이터는 유료 플랜, 설정으로 켜기)
- **실시간 스코어 작은 창** — 다른 화면 · 다른 프로그램 위에도 뜨는 스코어 창
- **경기 알림** — 내 팀 · 고른 경기의 킥오프 전 · 시작 · 골 · 종료 브라우저 알림

<details>
<summary><b>자세히</b></summary>

| 기능 | 내용 |
|---|---|
| **경기일정 · 실시간 스코어** | 날짜 · 리그(12개 대회) · 팀별 일정, 라운드 이름(13라운드 · 조별리그 2차전 · 32강 · 3·4위전 · 결승), 진행 중인 경기는 WebSocket으로 스코어 갱신, 팀 이름 아래 최근 5경기 승무패 |
| **순위** | 리그 · 대회를 고르면 그 아래, 순위표 바로 위에 **팀 순위 · 통계 · 역대 우승 탭**(아이콘 · 고른 탭은 빨간색, 역대 우승은 월드컵 · 유로 · 챔스만이라 일반 리그는 두 개). 대회의 팀 순위는 그 아래에 조별리그 / 토너먼트 단계와 연도 고르기. football-data.org 무료 플랜 12개 대회 전부(5대 리그 · 챔피언스리그 · 챔피언십 · 에레디비시 · 프리메이라리가 · 브라질 세리에A · 월드컵 · 유로) 순위표와 최근 5경기, 고르는 줄은 **리그**(정규 시즌 9개)와 **대회**(챔스 · 월드컵 · 유로)로 나눔, 리그별 구역 색 표시와 범례(챔스권 · 유로파 · 컨퍼런스 · 승격 · 승격 플레이오프 · 강등권 · 남미 대회권), 월드컵 · 유로는 **조별 순위표**. 월드컵 · 유로 · 챔스는 **조별리그(리그 페이즈) / 토너먼트** 탭으로 나눠 보기(조마다 경기 목록, **가로형 대진표**: 왼쪽 절반 → 가운데 결승 ← 오른쪽 절반, 다음 라운드에서 만나는 경기끼리 연결선, 1 · 2차전은 한 칸에 합계 · 승부차기 괄호, 이긴 팀 강조 · LIVE · 예정 표시, 결승이 끝나면 우승 팀, 3·4위전은 결승 아래, **연도 고르기**: 월드컵 2026(이번 대회) · 2022 · 2018, 유로 2024 · 2020 · 2016, 챔스 2026-27(이번 시즌) · 2025-26 · 2024-25 — 지난 대회는 조별 순위 · 경기 결과 · 대진표, 이번 대회 경기가 아직 없으면 "아직 진행되기 전" 안내), 월드컵 · 유로 · 챔스는 **역대 우승** 탭(나라 · 클럽별 우승 횟수와 연도 · 시즌별 결승 기록, 월드컵 1930~2026 · 유로 1960~2024 · 챔스 1955-56~2025-26, 클럽은 팀 엠블럼) (구역 설정은 `frontend/src/utils/zones.js`). **실시간 순위**: 경기 중이면 팀 이름 옆에 현재 스코어(분 · 점수 · 상대, 이기는 중 초록 · 지는 중 빨강), 지금 스코어대로 끝난다고 보고 승점 · 득실 · 순위를 다시 계산(▲▼ 순위 변화, +승점), 끝났지만 순위표가 아직 갱신 안 된 경기도 반영, "실시간 반영" 끄면 공식 순위표 |
| **통계** | 순위 화면의 "통계" 탭(`/standings?type=stats`, 역대 우승 왼쪽), 그 안에서 **팀 기록 / 선수 기록**을 고름. 예전 통계 주소 `/stats?…` 와 득점 · 도움 순위 주소(`type=goals`)는 여기로 자동 이동. **팀 기록**: 끝난 경기 수 · 총 골 · 경기당 골 · 홈 승 / 무 / 원정 승 비율, 부문별 1위 카드(최다 득점 · 최소 실점 · 최다 무실점 · 최다 연승), 전체 / 홈 / 원정 표(경기 · 승무패 · 득점 · 실점 · 득실 · 경기당 득점 / 실점 · 무실점 · 무득점 · 최다 연승, 열 이름을 누르면 정렬). **선수 기록**: 득점 · 도움 · **공격포인트(골+도움)** 순위를 **포지션별**(공격수 · 미드필더 · 수비수 · 골키퍼)로도 보기, 월드컵 · 유로 · 챔스는 지난 대회 득점 · 도움도. |
| **득점 · 도움 순위** | 순위 화면 "통계" 탭의 "선수 기록"(득점 · 도움 · 공격포인트, 포지션별), 리그별 상위 50명. 1~3위 카드(금 · 은 · 동), 골 · 도움 · PK · 경기당 기록, 같은 기록은 같은 순위. **한국 선수 강조**(KOR 배지 · 줄 색 · 상단 "한국 선수" 모음, 표 밖 순위여도 표시). 월드컵은 **연도** 칩으로 지난 대회(2022 · 2018) 득점(3골 이상) · 도움(2개 이상) 순위도 보기(출처 ESPN, 표 밖 한국 선수 포함), 챔스는 2024-25(득점 6골 · 도움 4개 이상, ESPN) · 2025-26(득점 8골 · 도움 5개 이상, UEFA 공식), 유로는 2024 · 2020(ESPN) · 2016(UEFA 공식). 홈 사이드바에 프리미어리그 득점 TOP 5(순위표와 파일을 나눠서 지난 대회 기록 데이터가 홈 첫 화면에 실리지 않음). 선수 이름 · 사진 · 줄 · 1~3위 카드 어디를 눌러도 **선수 정보 화면**으로(사이트 선수와 이어지지 않은 지난 대회 기록은 그 이름으로 선수 검색) |
| **선수 세부 기록** | 통계 → 선수 기록의 "세부" 칩, API-Football 무료 플랜 **2024-25 시즌** 기록(월드컵 2022 · 유로 2024, 제목 옆에 시즌 표시와 "이번 시즌과 달라요" 안내): 평점 · 태클 · 가로채기 · 블록 · 경합 승리 · 드리블 성공 · 키패스 · 유효 슈팅 · 선방 · 경고 순위(포지션별, 90분당 값, 평점은 리그 최다 출전 시간의 40% 이상만), 한국 선수 모음, 사이트 선수와 이름으로 이어지면 한글 이름 · 사진 · 선수 페이지 링크. 키가 없으면 "키를 넣으면 볼 수 있어요", 받는 중이면 진행률, 플랜 제한이면 그 안내. 이름은 그 리그 선수단에서 못 찾으면 사이트 전체 선수에서 한 번 더 찾아 이어 줌(그사이 다른 리그로 옮긴 선수), 줄을 누르면 선수 정보 화면 |
| **경기 상세 순위 비교** | 두 팀의 리그 순위 · 구역(챔스권 등) · 승점 차 막대 · 승무패 · 득점 / 실점(경기당) · 득실차 · 최근 5경기를 나란히, 더 나은 기록은 밝게 표시 (순위표가 있는 대회만) |
| **경기 라인업** | 경기 상세의 라인업 카드: 그라운드 위에 포메이션대로 선발 11명(등번호 · 이름, 우리 DB 선수는 한글 이름 · 선수 페이지 링크), 아래에 팀별 포메이션 · 감독 · 교체 명단. 라인업은 football-data.org Deep Data(유료) 플랜부터 받을 수 있어서 **지금은 "준비 중"** 으로 표시하고, 설정 `football.api.lineups: true` 로 켜면 바로 동작 |
| **실시간 스코어 작은 창** | 경기 상세의 "📌 작은 창으로 띄우기"(최대 3경기)를 누르면 사이트의 다른 화면에서도 화면 구석에 스코어가 계속 보임. 실시간 스코어로 바로 바뀌고 골이 나면 반짝임, 끌어서 옮기기 · 접기 · 닫기, 브라우저에 저장. 크롬 · 엣지는 **⧉ 항상 위 창**(Document Picture-in-Picture)으로 꺼내서 다른 사이트 · 프로그램 위에도 띄울 수 있음(FC1878 로고 표시) |
| **경기 알림** | 브라우저 알림으로 **내 팀 경기**(자동)와 경기 상세에서 "이 경기 알림 받기" 한 경기의 킥오프 10분 전 · 시작 · 골(득점 팀) · 종료를 알려 줌. 누르면 경기 상세로. 설정(내 정보 → ⚙ 설정)에서 켜기 · 끄기, 받을 순간 고르기, 알림 받는 경기 목록, 테스트 알림. 사이트 탭이 열려 있을 때만 (설정은 이 브라우저에 저장) |

</details>

### 🏠 홈 · 탐색

- **홈 화면** — 자동 슬라이드 배너, 모든 화면에 보이는 왼쪽 리그 메뉴, 득점 TOP 5
- **내 팀 맞춤 홈** — 좋아하는 팀의 다음 경기 · 최근 결과 · 순위 · 뉴스
- **전체 리그** — 리그 · 대회를 카드로 모아 보기
- **팀 · 선수 페이지** — 구단 정보 · 선수단 / 선수 사진 · 대회별 기록 · 커리어
- **검색** — 팀 · 선수를 한글 · 영문 · 별명으로
- **이적시장** — 확정 이적 목록 · 필터 · 이적료순
- **해외파** — 해외 리그 한국 선수를 세계 지도에
- **해외축구 뉴스** — 네이버 뉴스 + BBC · ESPN · 가디언 기사 **AI 번역**

<details>
<summary><b>자세히</b></summary>

| 기능 | 내용 |
|---|---|
| **홈 화면** | 맨 위 **자동 슬라이드 배너**(6초마다 넘김: 오늘의 빅매치 승부예측 · 축구 뉴스 · 이번 주 인기글 · 최고 이적료 이적 · 월드컵 역대 우승 · 전술판, 아래 이름 탭에 남은 시간 밑줄, 화살표 · 스와이프, 마우스를 올리면 멈춤, 데이터 없는 슬라이드는 자동으로 뺌), 왼쪽 **리그 메뉴**(인기 리그 = 유럽 5대 리그, 주요 대회 = 챔스 · 월드컵 · 유로, 스크롤해도 따라옴, **홈뿐 아니라 모든 화면에서 보임** · 보고 있는 리그 강조 · 전술판 · 팀빌더 · 관리자 · 로그인 · 대진표 화면에서는 넓게 쓰려고 숨김, 좁은 화면에서는 홈에서만), 가운데 **경기 일정**(날짜 탭 · 리그 필터)과 **축구 뉴스**(국내 기사 / 해외 매체 · 번역 최신 6개), 오른쪽 작은 **오늘의 승부예측** 카드 → 리그 순위 · 득점 TOP 5 · 포인트 랭킹 · 이번 주 인기글. 좁은 화면에서는 리그 메뉴가 위쪽 가로 목록으로 |
| **내 팀 맞춤 홈** | 로그인하고 좋아하는 팀을 고르면 홈 맨 위에 내 팀 영역: 다음 경기(D-day · 홈/원정 · 진행 중이면 LIVE 스코어 · 승부예측 바로가기), 최근 결과(승무패 · 스코어), 리그 순위(내 팀 위아래 두 팀씩 · 챔스권 같은 구역 표시, 챔스 순위도 함께), 최근 5경기, 팀 뉴스 3개. 홈에서 바로 팀 바꾸기 · 팔로우 해제(한글 · 별명 검색) |
| **전체 리그** | `/leagues` 홈 리그 메뉴의 "전체 리그 보기"로 들어가는 화면. 인기 리그 · 주요 대회 · 그 밖의 1부 리그 · 2부 리그로 나눈 카드(엠블럼 · 설명), 순위 · 통계 · 토너먼트 바로가기 (분류는 `frontend/src/utils/leagues.js`) |
| **팀 · 선수 페이지** | 팀: 구단 정보(감독 · 홈구장 · 창단), 시즌 순위 · 최근 5경기, 최근 / 다음 경기, 선수단(나이 · 경기 · 골 · 도움 · 실제 등번호), 팀 내 득점 · 도움 순위 / 선수: 프로필(**선수 사진**(얼굴 중심 자르기) · 실제 등번호 · 키 · 포지션 · 국적), 대회별 기록, 커리어(소속팀 이력 · 팀별 경기 · 골 · 국가대표), 최근 이적 |
| **검색** | 헤더 검색창에서 팀 · 선수 검색 (입력 중 미리보기, **선수 사진**), 결과 페이지 `/search`. 영문 팀도 한글 · 별명(맨유 · 토트넘 · 레알 · 바르사 …)으로, 외국 선수도 한글 이름으로 검색 |
| **이적시장** | 확정 이적 목록 (발표일 · 이적 유형 · 이적료 · 옵션 · 계약 기간), 여름 / 겨울 이적시장 · 리그 · 한국 선수 필터, 이적료순 정렬, 선수 · 팀 검색 |
| **해외파** | 해외 리그에서 뛰는 한국 선수를 세계 지도에 소속 도시별로 표시, 나라 · 도시별 선수 목록 |
| **해외축구 뉴스** | **국내 기사**: 네이버 뉴스 검색으로 주제별(해외축구 · 5대 리그 · 챔피언스리그 · 해외파 · 이적시장) 최신 기사, 검색 · 더 보기, 10분 캐시 / **해외 매체**: BBC Sport · ESPN · 가디언 RSS 를 주제별(전체 · 프리미어리그 · 챔피언스리그 · 유럽 축구 · 이적설)로 모아 제목 · 요약을 **AI 한국어 번역**(번역 중엔 원문 → 끝나면 자동으로 한국어, 원제 함께 표시, "원문으로 보기") |

</details>

### 🎯 참여 · 커뮤니티

- **승부예측 · 랭킹** — 승무패 · 스코어 예측, 자동 정산 · 보너스 · 연속 적중, 전체 / 주간 / 월간 랭킹, 포인트로 사는 **뱃지 상점**
- **팬 평점** — 선수 평점 · MOM 투표 · 경기 재미도
- **AI 경기 리뷰** — 팬 평점이 모이면 Gemini 가 짧은 리뷰를 씀
- **커뮤니티** — 게시글 · 댓글 · 좋아요 · 인기글 · 신고 · 이미지 · 팀/선수 태그

<details>
<summary><b>자세히</b></summary>

| 기능 | 내용 |
|---|---|
| **승부예측 · 랭킹** | 홈 / 무 / 원정 예측 + 정확한 스코어 예측(선택), 경기 종료 후 자동 정산. 승무패 적중 +10P, 스코어 적중 +20P, 소수 의견 적중 +5P, 연속 적중 보너스(3연속 +5 · 5연속 +10 · 10연속부터 5연속마다 +30). 내 예측 기록 페이지(적중률 · 받은 포인트 · 연속 적중 · 경기별 결과와 보너스 내역), 전체 / 이번 주 / 이번 달 포인트 랭킹. **뱃지 상점**(내 정보): 번 포인트로 뱃지 9종(⚽ 루키 30P ~ 🏆 챔피언 2000P)을 사서 하나를 닉네임 옆(커뮤니티 글 · 댓글 · 랭킹)에 달기. 뱃지는 **진한 보석 톤 타일 + 등급 색 테두리 · 빛 번짐**(일반 은회색 · 레어 파랑 · 에픽 보라 · 레전더리 금색, 레전더리는 빛이 지나가는 효과 — 움직임 줄이기 설정이면 끔)에 이모지를 넣은 모양이라 이모지가 바탕에 묻히지 않음. 쓴 포인트는 따로 쌓여서 **뱃지를 사도 랭킹 포인트는 그대로**(쓸 수 있는 포인트 = 번 포인트 − 쓴 포인트) |
| **팬 평점** | 끝난 경기 상세에서 선수 평점(1~10) · MOM 투표 · 경기 재미도(별 1~5). 팀별 평균 평점 순위(최고 평점 강조, 점수별 색), 팬 선정 MOM과 득표율, 재미도 평균. 많이 평가된 선수 바로 추가, 경기 후 14일까지 수정 · 삭제 가능 |
| **AI 경기 리뷰** | 끝난 경기에 팬 평점이 3명 이상 모이면 Gemini가 결과 · 순위 · 최근 흐름 · 팬 평점(MOM · 재미도 · 선수 평균)으로 짧은 리뷰(제목 + 3~5문장)를 써서 경기 상세 맨 위에 보여 줌. 데이터에 없는 경기 내용(득점자 · 장면)은 쓰지 않도록 지시, 평점 참여자가 크게 늘면 다시 씀 |
| **커뮤니티** | 카테고리별 게시글 · 댓글 (자유 · 경기 · 이적 · 해외파 · 전술), 좋아요(한 번 더 누르면 취소, 내 글 제외), **인기글**(오늘 · 이번 주 · 이번 달 · 전체 기간별, 좋아요 x3 + 댓글 x2 + 조회수 x0.1 점수 순, 1~10위 순위 표시), 좋아요 5개 이상 "인기" 배지, 제목 옆 댓글 수, 홈 "이번 주 인기글", **신고**(사유 6가지 · 한 글에 한 번 · 내 글 제외, 5건 쌓이면 자동으로 가림: 목록에서 빠지고 글쓴이 · 관리자만 열람, 댓글 · 좋아요 막힘), **이미지 첨부**(글당 5장 · 장당 5MB, 순서 바꾸기 · 대표 이미지, 상세 격자 · 크게 보기, 목록 미리보기), **팀 · 선수 태그**(한글 · 별명 검색으로 5개까지, 상세 · 목록 태그 → 팀 · 선수 페이지, 팀 · 선수 페이지의 "커뮤니티 이야기"와 바로 태그해서 글쓰기, 태그별 글 목록) |

</details>

### 🧰 축구 도구

- **전술판** — 두 팀 포메이션 · 드래그 · 화살표 · 저장 · 공유 링크 · 게시판에 올리기
- **팀빌더** — 나만의 베스트 11, 공유 링크 · 이미지 저장
- **AI 축구 챗봇** — 사이트 DB 를 직접 조회해서 답하는 Gemini 챗봇
- **축구 사전** — 용어 49개 · 더비 16개의 유래

<details>
<summary><b>자세히</b></summary>

| 기능 | 내용 |
|---|---|
| **전술판** | 두 팀 포메이션(12종)을 한 피치에 배치, 선수 · 공 드래그, 패스 · 침투 화살표 · 선 · 펜, 벤치 · 스쿼드 교체, 실행 취소 / 다시 실행, 이미지(PNG) 저장. 왼쪽 패널에서 팀 설정 · 선수 교체, 팀은 영문 · 한글 · 별명으로 검색해서 선택. **저장 · 공유**(회원당 30개, 내 전술판 열기 · 덮어쓰기 · 삭제, 공유 링크 `/tactics/{코드}` 는 로그인 없이 읽기 전용으로 보고 내 전술판으로 가져오기), **전술 게시판에 올리기**(판 이미지 자동 첨부 + 전술판이 붙은 "전술" 글쓰기, 글 상세에서 전술판 그대로 표시) |
| **팀빌더** | `/teambuilder` 나만의 베스트 11 만들기. 포메이션 12종, 자리를 누르면 이름 검색(한글 · 영문) · 그 포지션 **인기 선수** · 직접 입력(레전드 등), 이미 넣은 선수를 다른 자리에 고르면 자리 바꾸기, **팀 선수단으로 채우기**(많이 뛴 선수 위주). 선수 사진(얼굴 중심) · 실제 등번호(모르면 흐린 자리 번호) · 소속팀. 이 브라우저에 자동 저장 · 저장 목록, **공유 링크**(로그인 없이 열림), **이미지로 저장**(1080×1350 PNG) |
| **AI 축구 챗봇** | 오른쪽 아래 "AI에게 묻기" 버튼. "오늘 경기", "손흥민 이번 시즌 기록"처럼 물으면 AI가 사이트 DB(일정 · 순위 · 팀 · 선수 · 이적 · 해외파 · 커리어)를 직접 조회해서 답하고, 관련 페이지 바로가기를 붙여 줌. 축구 용어 · 더비 유래는 사이트 축구 사전을 찾아 답하고, 답변 속 사전 용어는 사전 링크(점선 밑줄)로 표시 (Google Gemini, 붐비면 자동 재시도 · 예비 모델 전환) |
| **축구 사전** | 축구 용어 49개(규칙 · 전술 · 포지션 · 기록 · 대회 · 이적 · 팬 문화)와 더비 · 라이벌 매치 16개(로즈 더비 · 노스런던 더비 · 엘 클라시코 …)의 유래. 검색 · 분류, 관련 용어 바로가기, 팀 페이지 연결. 더비 경기 상세에는 "🔥 ○○ 더비" 배지. 카드마다 "AI에게 더 묻기"로 챗봇에 바로 질문 |

</details>

### 🔐 회원 · 관리 · 디자인

- **회원** — 이메일 · 소셜(구글 · 카카오 · 애플) 로그인, 이메일 인증 · 비밀번호 재설정, 헤더 내 계정 메뉴 · 설정 화면
- **보안** — JWT + 리프레시 토큰 회전, 로그인 시도 제한, 비밀번호 규칙
- **관리자** — 대시보드 · 신고 처리 · 회원 권한 · 이용 정지
- **디자인** — 붉은끼 도는 블랙 다크 테마, 방패 엠블럼 로고, 고정 헤더

<details>
<summary><b>자세히</b></summary>

| 기능 | 내용 |
|---|---|
| **회원** | 이메일 가입 · 로그인, 구글 · 카카오 · 애플 소셜 로그인, 로그인 상태 유지, 이메일 인증, 비밀번호 재설정(메일 링크), 설정 화면(헤더 내 계정 메뉴의 "설정" · 내 정보의 ⚙ 버튼: 닉네임 · 비밀번호 변경, 탈퇴, 경기 알림) |
| **보안** | JWT + 리프레시 토큰 회전(Redis), 로그인 시도 제한, 비밀번호 규칙(조합 · 연속 문자 · 흔한 단어 · 개인정보 금지), 메일 링크 토큰은 해시만 저장 · 한 번만 사용 · 가입 여부 숨김 |
| **관리자** | `/admin` (관리자에게만 헤더에 "관리자" 버튼). **대시보드**(회원 · 오늘 가입 · 게시글 · 오늘 글 · 처리 대기 신고 · 가려진 글 · 이용 정지), **신고 처리**(처리 대기 / 가려진 글 / 전체 기록, 사유별 신고 수 · 신고 내역, 문제없음(가림 해제) · 가리기 · 삭제. 문제없음 처리한 글은 새 신고가 기준만큼 다시 쌓여야 가려짐), **회원**(닉네임 · 이메일 검색, 권한별 · 정지 회원 보기, 글 수, 관리자 지정 · 해제, 이용 정지(1 · 3 · 7 · 30일 · 영구 + 사유) · 해제). 글 상세에도 관리자 도구(가리기 · 가림 해제 · 삭제), 욕설 · 광고 댓글은 관리자도 삭제 가능 |
| **디자인** | 붉은끼 도는 블랙 다크 테마 (색은 `styles.css` 맨 위 `:root` 에 모여 있음). **영역별 색 구분**: 헤더 · 푸터는 본문보다 어둡게, 카드는 한 단계 밝게 + 그림자, 홈 "오늘의 승부예측"은 남색 카드, 승부예측 막대 홈 빨강 · 원정 파랑, 제목 앞 색 표시(경기 일정 빨강 · 순위 · 승부예측 · 주요 대회 파랑 · 득점 · 2부 리그 주황 · 랭킹 금색 · 인기글 · 그 밖의 1부 리그 초록 · 인기 리그 보라), 게시글 카테고리 태그 색(경기 · 이적 · 해외파 · 전술 · 자유), 랭킹 1~3위 금 · 은 · 동, 미니 순위표 구역 색, 진행 중 경기 줄 강조. **상단 메뉴 마우스 반응**(밝아짐 · 둥근 배경 · 가운데서 퍼지는 밑줄, 키보드 이동에도 같은 효과), **고정 헤더**(스크롤해도 로고 · 검색 · 메뉴가 위에 남고 그림자로 구분, 모바일은 내려가면 메뉴 줄만). **방패 엠블럼 로고**(축구공 오각형 + 18, 글자 로고 FC 흰색 · 1878 빨강, `components/Logo.jsx` · 파비콘 · 홈 화면 아이콘 공용). 어두운 리그 로고 뒤를 밝게 비춤, 브라우저 탭 아이콘, 페이지별 지연 로딩으로 첫 화면을 가볍게. **화면 이동**: 다른 화면으로 가면 맨 위부터(같은 화면의 탭 · 필터 변경과 뒤로 가기는 보던 위치 그대로), **화면마다 탭 제목**("손흥민 · FC1878", "프리미어리그 순위 · FC1878", 게시글은 글 제목), 없는 주소는 "페이지를 찾을 수 없어요" 안내와 홈 · 경기일정 · 검색 버튼. **내 계정 메뉴**: 헤더의 닉네임 칸(엠블럼 · 닉네임 · 단 뱃지 · 포인트 ▾)을 누르면 내 정보 · 뱃지 상점 · 내 예측 기록 · 설정 · (관리자) · 로그아웃이 펼쳐짐(바깥 클릭 · Esc 로 닫기, 화살표로 이동) |

</details>

<br/>

<a id="quickstart"></a>

## 🚀 빠른 시작

### 사전 준비

- JDK 21
- Node.js 20 이상
- Docker Desktop (실행 중이어야 함)

### 실행

```bash
# 저장소 클론
git clone https://github.com/Eojinn/FC1878.git
cd FC1878

# 1) 백엔드 (compose.yaml의 MySQL · Redis 컨테이너가 자동으로 함께 실행됨)
./gradlew bootRun

# 2) 프론트엔드 (새 터미널)
cd frontend
npm install        # 처음 받았을 때, 또는 package.json이 바뀌었을 때
npm run dev        # http://localhost:5173
```

> 서버 로그의 한글이 깨지면 실행 전에 `chcp 65001` 을 한 번 입력하세요.
> `gradlew`(맥 · 리눅스 · CI 용 스크립트)는 실행 권한이 있어야 해서, 새로 만들거나 덮어썼다면 `git update-index --chmod=+x gradlew` 로 권한을 저장합니다(`git ls-files -s gradlew` 가 `100755` 로 시작하면 정상).

터미널마다 Gradle 실행 방법이 다릅니다 (`gradlew` 는 맥 · 리눅스 · Git Bash 용 스크립트, `gradlew.bat` 은 윈도우용).

| 터미널 | 백엔드 실행 | 테스트 |
|---|---|---|
| Git Bash · macOS · Linux | `./gradlew bootRun` | `./gradlew test` |
| 명령 프롬프트 (cmd) | `gradlew bootRun` (= `gradlew.bat bootRun`) | `gradlew test` |
| PowerShell | `.\gradlew bootRun` | `.\gradlew test` |

> cmd 에서 `.\gradlew` 처럼 쓰거나 `gradlew.bat` 파일이 없으면 아무 메시지 없이 끝납니다. 이때는 `git checkout -- gradlew.bat` 으로 파일을 되살리세요. 작업 이름은 대소문자를 구분합니다(`bootRun`).

### API 문서 (Swagger)

서버를 켠 뒤 **http://localhost:8080/swagger-ui.html** 을 열면 모든 API 가 기능별(회원 · 경기 · 승부예측 · 팬 평점 …)로 정리돼 있고, 화면에서 바로 요청을 보내 볼 수 있습니다.

- 로그인이 필요한 API: `회원` → `POST /api/auth/login` 으로 받은 `accessToken` 을 오른쪽 위 **Authorize** 에 붙여 넣기 (새로고침해도 유지)
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- 운영 서버에서 문서를 숨기려면 환경변수 `SWAGGER_ENABLED=false`

### 헬스 체크

```bash
curl http://localhost:8080/actuator/health
```

<br/>

<a id="test"></a>

## 🧪 테스트

```bash
./gradlew test                       # 전체 (통합 테스트는 Docker 필요)

# 단위 테스트만 빠르게 (DB · Docker 없이 몇 초)
./gradlew test --tests "*Test"      # 이름이 Test 로 끝나는 것만 → Fc1878ApplicationTests(Docker) 제외
./gradlew test --tests "*LiveTableTest"   # 하나만
```

> 윈도우에서는 [빠른 시작](#quickstart) 표처럼 cmd 는 `gradlew test`, PowerShell 은 `.\gradlew test` 로 실행합니다. 테스트 이름(한글)이 깨져 보이면 먼저 `chcp 65001` 을 입력하세요. 결과는 `build/reports/tests/test/index.html` 에서도 볼 수 있습니다.

> push · PR 마다 GitHub Actions(`.github/workflows/ci.yml`)가 `./gradlew test` 와 프론트엔드 `npm run build` 를 자동으로 돌립니다. 결과는 맨 위 ci 배지와 Actions 탭에서 확인하고, 실패하면 실행 화면의 Artifacts 에서 `test-report` 를 받아 원인을 볼 수 있습니다. (키 · 비밀 값 없이 동작, 테스트 중 외부 API 는 꺼 둠)

<details>
<summary><b>테스트 목록 (37개) · 무엇을 확인하는지</b></summary>

| 테스트 | 확인하는 것 |
|---|---|
| `PredictionServiceTest` | 승부예측 정산: 적중 10P · 스코어 적중 +20P · 소수 의견 +5P(참여 5명 이상 · 25% 미만) · 연속 적중 보너스 표, 틀리면 연속 초기화, 끝나지 않은 · 이미 정산한 경기 건너뛰기, 예측 검증(스코어 ↔ 승무패 불일치 · 한쪽 스코어 · 마감) |
| `PredictionDomainTest` | 스코어 → 승무패, 스코어 적중 판정, 연속 적중 · 최고 기록 |
| `RankingPeriodTest` | 주간(월요일 시작) · 월간 랭킹 기간과 Redis 키 |
| `BadgeServiceTest` | 뱃지 상점: 사면 쓴 포인트만 늘고 랭킹 포인트는 그대로 · 처음 산 뱃지 자동으로 달기, 포인트 부족 · 이미 가짐 · 없는 뱃지 막기, 가진 뱃지만 달기 · 떼기, 쓸 수 있는 포인트 0 아래로 안 내려감, 탈퇴하면 뱃지 떼기 |
| `DetailLeaderServiceTest` | 세부 기록 순위: 많은 순 · 공동 순위 · 출전 시간 적은 선수 우선, 90분당 값, 포지션 필터 · 한국 선수, 평점 최소 출전 시간, 골키퍼 선방, 기록 없을 때 상태 |
| `ApiFootballSyncServiceTest` | API-Football 스쿼드 등번호(로고 → 팀 ID, 줄인 이름 · 나이로 맞추기, 이어진 ID 우선, 팀 고르기, 30일 · 플랜 제한 쉬기, FD > AF > WD 우선순위), 선수 기록 합치기(이 리그만 · 이적 시 합산 · 평점 가중 평균 · 경고 누적 퇴장), 이름 열쇠(순서 · 하이픈 · 악센트), errors 해석, 팀별 진행 상황(팀 목록 → 페이지 → 다음 팀, page 3 제한, 오류 때 위치 유지), 설정 기본값 · 키 검사 · 받을 시즌(대회별 지정 → 설정 → 이번 시즌), 연결 실패는 하루 쉬지 않음 |
| `LeaderServiceTest` | 득점 · 도움 · 공격포인트 순위 정렬과 공동 순위, 0 기록 제외, 포지션 필터, 표 밖 한국 선수, 국적 판별 |
| `TeamStatsServiceTest` | 통계 팀 기록: 끝난 경기만 계산, 득점 · 실점 · 홈/원정 · 무실점 · 무득점 · 최다 연승 · 무패 · 최다 점수 차 승리, 리그 요약, 기본 정렬 |
| `RatingServiceTest` | 팬 평점 저장(홈 / 원정 기록) · 통째로 바꾸기 · 삭제, 마감(경기 전 · 14일 후), 두 팀 선수만, 중복 거절, 평균 · MOM 득표율 · 재미도 집계 |
| `PostLikeServiceTest` | 게시글 좋아요: 처음 누르면 +1, 두 번 눌러도 1, 취소 -1, 내 글 금지, 상세의 liked, 지운 글 |
| `PostPopularServiceTest` | 인기글 기간 필터(기본 7일 · 0 은 전체), 비었을 때 전체 기간으로 대신, 인기 배지, 검색 결과 인기순 |
| `ImageStorageTest` | 이미지 저장: 파일 내용으로 형식 판별(이름 · 확장자 무시), SVG · 텍스트 · 빈 파일 거절, 크기 제한, 무작위 이름, 경로 조작 · 외부 주소 차단 |
| `PostImageServiceTest` | 글 이미지: 순서 저장 · 중복 제거, 이미지 없이 쓰기, 외부 주소 거절, 6장 거절, 수정 시 통째로 교체 · 전술판 붙이기(없는 코드 거절) |
| `PostTagTest` | 태그: 팀 · 선수 이름 붙이기(한글 우선), 중복 제거, 거절(없는 팀 · 선수 · 6개 · 값 빠짐), 저장 순서와 링크, 태그별 목록 |
| `TacticBoardServiceTest` | 전술판 저장(제목 정리 · 공유 코드 형식 · 데이터 정리), 잘못된 데이터 거절, 30개 제한, 내 판만 수정 · 삭제, 공유 보기, 목록 요약 |
| `PostReportServiceTest` | 신고 저장 · 신고 수, 이번 신고로 가려짐, 거절(내 글 · 중복 · 기타 내용 없음), 가려진 글은 글쓴이 · 관리자만, 가려진 글 좋아요 · 신고 금지 |
| `LineupServiceTest` | 팀빌더: 공유 링크 선수 id 순서 · 중복 · 30명 제한, 인기 선수 포지션 · 개수, 팀 불러오기 정렬(포지션 → 많이 뛴 순) |
| `LiveTableTest` | 실시간 순위표: 진행 중 경기는 항상, 끝난 경기는 순위표 경기 수가 바뀌기 전까지만 더함, 끝난 시각 · 경기 수 바뀐 시각 기록 |
| `ShirtNumberTest` | 실제 등번호: 지금 팀 기록만(대표팀 · 예전 팀 제외), 팀 이름 정리 · 단어 단위 비교, 동명이인 · 번호 갈림 거절, 이적하면 비움 |
| `AdminServiceTest` | 관리자: DB 권한 확인(토큰만으로 통과 불가), 문제없음 · 가리기 · 삭제와 처리 대기 수, 확인 뒤 새 신고만 대기, 신고 목록 사유 집계 · 필터 · 페이지 크기, 권한 바꾸기(내 권한 · 탈퇴 회원 거절), 이용 정지(기간 · 영구 · 해제, 바로 로그아웃, 나 · 관리자 · 탈퇴 회원 거절), `ADMIN_EMAILS` 읽기 |
| `SuspensionMessageTest` | 이용 정지 안내 문구: 끝나는 시각 · 영구 정지 · 사유 |
| `CommentCountTest` | 댓글 쓰기 · 지우기에 따라 글의 댓글 수 ±1, 남의 댓글 삭제 금지, 가려진 글 댓글 금지 |
| `ReviewServiceTest` | AI 리뷰 상태(NOT_FINISHED · DISABLED · NEED_RATINGS · READY), 백그라운드 작성과 Gemini 응답(JSON · 일반 글) 읽기, 보낸 데이터 확인, 실패 시 10분 대기 |
| `JwtProviderTest` | JWT: 비밀 값이 비면 실행마다 임시 키, 공개된 예시 값 · 32바이트 미만 거절, 다른 키 · 망가진 서명 거절 |
| `NaverNewsClientTest` | 네이버 뉴스 응답이 `text/plain` 으로 와도 JSON 으로 읽기, 모르는 칸 무시, 빈 응답 · JSON 아님 처리 |
| `PlayerPhotoTest` | 선수 사진: Wikidata 사진 값에서 파일 이름 꺼내기, 이름 + 생년월일이 맞는 한 사람만, 줄인 이미지 · 출처 주소, 못 찾으면 기존 사진 유지 |
| `FaceLocatorTest` | 얼굴 인식: OpenCV 불러오기, 얼굴 없는 사진은 비율만, 사진이 바뀌면 다시 분석, 이미지 아닌 파일 · 기능 꺼짐 처리 |
| `CareerServiceTest` | 선수 커리어: 생년월일 · 성으로 찾기(흔한 이름 · 표기 차이), 저장한 번호로 바로 가져오기, 성공 · 못 찾음은 저장, Wikidata 시간 초과(검색 · 후보 고르기 · 소속팀 이력)는 `unavailable` 로 알리고 저장하지 않음 |
| `TournamentTest` | 대회 경기 나누기: 조별리그 · 리그 페이즈 / 토너먼트, 라운드 순서(32강 → 16강 → … → 3·4위전 → 결승) |
| `CompetitionSetupTest` | 대회 추가: 조 이름 정리(GROUP_A → A, "Matchday" 같은 조 아닌 값은 버림), 월드컵 · 유로는 스쿼드 동기화 대상(클럽 대회)에서 제외 |
| `CompetitionNameTest` | 상대 전적 대회 이름: 아는 대회는 한글(UEFA Champions League → 챔피언스리그), 모르는 대회는 받은 이름 그대로 |
| `TeamLogosTest` | 역대 우승 클럽 엠블럼: 영문 이름으로 DB 팀 찾기(FC · 악센트 차이 무시), 없는 팀 · 엠블럼 없는 팀은 빠짐 |
| `MatchLineupServiceTest` | 경기 라인업: 설정이 꺼져 있으면 외부 요청 없이 "준비 중", 켜면 선발 · 교체 · 포메이션 · 줄(GK · DF · MF · FW), DB 선수는 한글 이름 · 선수 id, 두 번째 요청은 캐시, 빈 라인업 안내 |
| `EmailAuthServiceTest` | 이메일 인증 · 비밀번호 재설정: 가입 안 된 이메일 · 소셜 계정은 조용히 넘김(가입 여부 숨김), DB 에는 토큰 해시만, 만료 · 사용한 · 다른 용도 링크 거절, 재설정하면 모든 기기 로그아웃 + 인증 완료, 재발송 60초 · IP 제한, 인증 전 글쓰기 금지 |
| `GlobalNewsTest` | 해외 매체 뉴스: RSS 읽기(날짜 → 한국 시간, EST 같은 시간대 이름), DOCTYPE 이 든 XML 거절(XXE), 피드 합칠 때 같은 기사 한 번만 · 최신순, Gemini 번역 응답 읽기 |
| `FootballDictionaryTest` | 챗봇 사전 검색(이름 · 약어 · 영문 · 두 팀 이름으로 더비 찾기), 사전 파일 복사 확인 |
| `Fc1878ApplicationTests` | 실제 MySQL(Testcontainers)로 앱 전체가 뜨는지: Flyway 마이그레이션 + 엔티티 ↔ 테이블 검증 |

</details>

<br/>

<a id="stack"></a>

## 🛠️ 기술 스택

| 구분 | 기술 |
|---|---|
| Language | Java 21, JavaScript |
| Backend | Spring Boot 4, Spring Web MVC, Spring Security, OAuth2 Client, Spring Data JPA, WebSocket(STOMP) |
| Frontend | React 19, React Router, Vite, d3-geo · topojson(세계 지도) |
| Database | MySQL, Flyway(DB 마이그레이션) |
| Cache · Token | Redis |
| Auth | JWT (jjwt), HttpOnly 쿠키 리프레시 토큰 |
| External API | football-data.org v4, API-Football v3(선수 세부 기록), Wikidata(SPARQL) · 위키미디어 공용(선수 사진), 네이버 API 허브(뉴스 검색), 해외 매체 RSS(BBC Sport · ESPN · 가디언), Google Gemini API(챗봇 · AI 리뷰 · 기사 번역), flagcdn(국기 이미지) |
| Image | OpenCV(openpnp, 선수 사진 얼굴 인식) |
| Build | Gradle (Groovy DSL), npm |
| Test | JUnit 5, Mockito, AssertJ, Testcontainers |
| DevOps | Docker Compose, GitHub Actions(CI), Spring Boot Actuator |
| Tools | IntelliJ IDEA, Git, GitHub, Postman |

<details>
<summary><b>의존성 (Dependencies) 자세히</b></summary>

| 의존성 | 용도 |
|---|---|
| **Spring Web MVC** | REST API 개발 (React 프론트엔드와 통신) |
| **Spring Data JPA** | 엔티티 기반 DB 접근 (회원 · 팀 · 경기 · 게시글 · 해외파 · 이적) |
| **Flyway** | DB 테이블 생성 · 변경 이력 관리 (`db/migration/V1~V35`) |
| **MySQL Driver** | MySQL 데이터베이스 연결 |
| **Spring Data Redis** | 리프레시 토큰 · 로그인 시도 횟수 · 소셜 로그인 요청 · 포인트 랭킹 · 이용 정지 표시 저장 |
| **Spring Security** | 인증 · 인가 (JWT 필터, 권한 관리) |
| **OAuth2 Client** | 구글 · 카카오 · 애플 소셜 로그인 |
| **WebSocket** | 실시간 스코어 전송 (STOMP) |
| **Validation** | 요청 데이터 유효성 검사 (비밀번호 규칙 포함) |
| **Java Mail Sender** | 이메일 인증 · 비밀번호 재설정 메일 (SMTP 를 안 정하면 서버 로그에 링크) |
| **jjwt** | JWT 발급 · 검증 |
| **Lombok** | 보일러플레이트 코드 감소 |
| **OpenCV (org.openpnp)** | 선수 사진의 얼굴 위치 찾기 (운영체제별 네이티브 라이브러리 포함, 설치 필요 없음) |
| **Spring Boot DevTools** | 개발 중 자동 재시작 |
| **Spring Boot Actuator** | 헬스 체크 · 모니터링 |
| **Docker Compose Support** | 로컬 개발 시 MySQL · Redis 컨테이너 자동 실행 |
| **springdoc-openapi** | API 문서 자동 생성 · Swagger UI (`/swagger-ui.html`) |
| **JUnit 5 · Mockito · AssertJ** | 핵심 로직 단위 테스트 (DB 없이) |
| **Testcontainers** | 실제 DB 컨테이너 기반 통합 테스트 |

</details>

<details>
<summary><b>프로젝트 초기 설정 (Spring Initializr)</b></summary>

[Spring Initializr](https://start.spring.io)로 생성했습니다.

| 항목 | 값 |
|---|---|
| Project | Gradle - Groovy |
| Language | Java |
| Configuration | YAML |
| Java | 21 |
| Packaging | Jar |
| Name | FC1878 |

</details>

<br/>

<a id="structure"></a>

## 📁 프로젝트 구조

```text
FC1878
├── build.gradle                  # 빌드 설정 및 의존성
├── compose.yaml                  # 로컬 개발용 MySQL · Redis 컨테이너
├── config-example/               # 내 컴퓨터 설정 예시 (복사해서 config/application.yaml 로, config/ 는 깃에 안 올라감)
├── .githooks/pre-commit          # 커밋 전 키 · 비밀 값 · 빌드 결과물 · 빈 gradlew 검사
├── .github/workflows/            # ci.yml: push · PR 마다 백엔드 테스트 · 프론트 빌드 / secret-scan.yml: gitleaks 키 유출 검사 (.gitleaks.toml 규칙)
├── docs/
│   ├── SOCIAL_LOGIN.md           # 소셜 로그인 키 발급 · 설정 방법
│   └── images/                   # README 화면 미리보기 스크린샷
├── src/main
│   ├── java/Eojinn/FC1878
│   │   ├── global                # 설정, 보안(JWT · Security), 공통 에러 처리
│   │   ├── badge                 # 뱃지 상점 (포인트로 사서 닉네임 옆에 달기)
│   │   ├── member                # 회원가입 · 로그인 · 계정 관리 · 비밀번호 규칙 · 이메일 인증 / 비밀번호 재설정(email) · 이용 정지 확인(SuspensionGuard)
│   │   ├── oauth                 # 소셜 로그인 (구글 · 카카오 · 애플)
│   │   ├── football              # 리그 · 팀 · 경기 · 순위 조회, 실시간 순위표, 토너먼트, 팀 한글 이름 사전(검색용), 이름으로 팀 엠블럼 찾기, 경기 라인업(lineups), 상대 전적(h2h), 통계 팀 기록(stats)
│   │   ├── external              # football-data.org 연동 · 자동 동기화, API-Football 선수 세부 기록(apifootball)
│   │   ├── prediction            # 승부예측 · 정산
│   │   ├── ranking               # 포인트 랭킹 (Redis)
│   │   ├── community             # 게시글 · 댓글
│   │   ├── overseas              # 해외파 선수 목록
│   │   ├── transfer              # 이적시장 (이적 목록 · 기간 · 필터)
│   │   ├── lineup                # 팀빌더 (선수 카드 · 인기 선수 · 팀 불러오기 · 사진 전달)
│   │   ├── tactic                # 전술판용 팀 스쿼드, 전술판 저장 · 공유 코드
│   │   ├── player                # 선수 목록 (스쿼드 하루 1회 동기화), 득점 · 도움 · 공격포인트 순위(포지션별), 한글 이름 · 사진 · 실제 등번호 채우기 (Wikidata), 얼굴 인식 (OpenCV)
│   │   ├── search                # 헤더 팀·선수 검색
│   │   ├── team                  # 팀 · 선수 페이지 (프로필 모으기, 팀 상세 12시간 캐시)
│   │   ├── career                # 선수 커리어 (Wikidata 조회, 24시간 캐시)
│   │   ├── news                  # 해외축구 뉴스 (네이버 뉴스 검색 · 해외 매체 RSS + Gemini 번역, 10분 캐시)
│   │   ├── chat                  # AI 축구 챗봇 (Gemini 함수 호출로 DB 조회, 하루 질문 수 제한)
│   │   └── admin                 # 관리자 (대시보드 · 신고 처리 · 회원 권한 · 이용 정지, ADMIN_EMAILS 로 첫 관리자 지정)
│   └── resources
│       ├── application.yaml      # 공통 설정 (키는 넣지 않음)
│       ├── face                  # OpenCV 정면 얼굴 인식 모델 (Haar cascade)
│       └── db/migration          # Flyway SQL (V1__init.sql … V34)
└── frontend                      # React + Vite
    ├── public                    # 브라우저 탭 아이콘 (favicon, 방패 로고) · 홈 화면 아이콘
    └── src
        ├── api                   # API 호출 · 토큰 자동 갱신
        ├── auth                  # 로그인 상태 관리
        ├── components            # 공통 컴포넌트 (헤더 · 로고, 왼쪽 리그 메뉴, 리그 고르기, 순위 화면 통계 탭(StatsView), 득점 · 도움 순위표, 홈 자동 배너 · 홈 뉴스, 엠블럼, 세계 지도, 전술판 피치, AI 챗봇 창, 팀 선택, 토너먼트 대진표 · 역대 우승, 경기 라인업, 실시간 스코어 작은 창, 화면 이동 시 맨 위로, 내 계정 메뉴 · 뱃지 · 뱃지 상점 …)
        ├── hooks                 # 데이터 불러오기, 실행 취소 기록, 브라우저 탭 제목
        ├── pages                 # 화면 (홈, 전체 리그, 경기일정, 순위(팀 순위 · 통계 · 역대 우승), 이적시장, 해외파, 전술판, 팀빌더, 축구 사전, 설정, 관리자, 없는 주소 안내 …)
        ├── data                  # 축구 사전 내용 (dictionary.json, 화면 · 챗봇 공용) + 도우미 함수 (dictionary.js)
        └── utils                 # 포메이션 좌표, 비밀번호 규칙, 표시 형식, 실시간 순위 계산, 리그 분류 · 순위표 구역 · 시즌 표시(seasonText), 대진표 계산(bracket), 역대 우승 기록(championsHistory) · 지난 대회 경기 기록(pastTournaments), 라인업 배치, 팀빌더 · 경기 알림 · 작은 스코어 창 도우미
```

> 클래스 · 메서드 · 컴포넌트 · 함수마다 무엇을 하는지 한국어 주석(`/** … */`)이 달려 있습니다. 코드를 처음 볼 때는 각 패키지의 `…Controller`(API 주소) → `…Service`(처리 순서) 순서로 읽으면 흐름을 따라가기 쉽습니다.

<br/>

<a id="architecture"></a>

## 🏗️ 전체 아키텍처

```mermaid
flowchart TB
    user(["👤 사용자 브라우저"])

    subgraph FE["프론트엔드 · React 19 + Vite (localhost:5173)"]
        direction LR
        pages["화면 (pages)<br/>홈 · 경기 · 순위 · 커뮤니티<br/>전술판 · 팀빌더 …"]
        apijs["api.js<br/>JWT 붙이기 · 자동 재발급"]
        stomp["STOMP 클라이언트<br/>실시간 스코어 · 경기 알림"]
        local[("localStorage<br/>전술판 · 팀빌더 · 알림 설정<br/>작은 스코어 창")]
        local --- pages
        pages --> apijs
        pages --> stomp
    end

    subgraph BE["백엔드 · Spring Boot 4 (localhost:8080)"]
        direction LR
        sec["Spring Security<br/>JWT 필터 · CORS · OAuth2"]
        ctrl["REST 컨트롤러 /api/**<br/>Swagger /swagger-ui.html"]
        svc["서비스 계층<br/>정산 · 실시간 순위 · 검색<br/>커뮤니티 · 관리자 …"]
        sched["주기 작업 @Scheduled<br/>경기 · 순위 · 선수 · 사진 · 세부 기록"]
        broker["STOMP 브로커 /ws<br/>/topic/live"]
        sec --> ctrl --> svc
        sched --> svc
        svc -- "스코어 변경 푸시" --> broker
    end

    subgraph DATA["저장소 (Docker Compose)"]
        direction LR
        mysql[("MySQL<br/>Flyway V1~V35")]
        redis[("Redis<br/>토큰 · 로그인 제한 · 랭킹<br/>이용 정지 · API 사용량")]
        files[("uploads/<br/>게시글 이미지")]
    end

    subgraph EXT["외부 서비스"]
        direction LR
        fd["football-data.org<br/>경기 · 순위 · 스쿼드 · 득점"]
        af["API-Football<br/>선수 세부 기록 (태클 · 선방 · 평점)"]
        wd["Wikidata · 위키미디어<br/>커리어 · 한글 이름 · 사진 · 등번호"]
        naver["네이버 뉴스 ·<br/>BBC · ESPN · 가디언 RSS"]
        gemini["Google Gemini<br/>챗봇 · AI 리뷰 · 기사 번역"]
        oauth["구글 · 카카오 · 애플<br/>소셜 로그인"]
    end

    user --> FE
    FE -- "HTTP /api · /uploads · /oauth2 (api.js)<br/>WebSocket /ws (STOMP)<br/>개발 중엔 Vite 프록시가 8080 으로 전달" --> BE
    BE -- "JPA · Redis · 파일" --> DATA
    BE -- "REST · SPARQL · OAuth2" --> EXT
```

- **개발할 때**는 브라우저가 프론트(5173)에만 접속하고, `/api` · `/uploads` · `/oauth2` · `/ws` 요청은 Vite 가 백엔드(8080)로 넘겨 줍니다(`frontend/vite.config.js`). 그래서 쿠키 · 소셜 로그인 돌아오는 주소가 한 주소(5173)로 맞춰집니다.
- **로그인**: 이메일 · 소셜 로그인 → 백엔드가 액세스 토큰(JWT, 응답 본문)과 리프레시 토큰(HttpOnly 쿠키, Redis 에 해시 저장)을 줌 → 프론트는 요청마다 `Authorization: Bearer …` 를 붙이고 만료 전에 `/api/auth/refresh` 로 새로 받습니다.
- **실시간 스코어**: 주기 작업이 2분마다 football-data.org 경기를 받아 DB 에 반영 → 스코어 · 상태가 바뀐 경기만 `/topic/live` 로 푸시 → 경기일정 · 경기 상세 · 실시간 순위표 · 경기 알림 · 실시간 스코어 작은 창이 새로고침 없이 바뀝니다.
- 외부 API 키가 없어도 서버는 뜨고, 그 기능만 비어 있거나 안내가 나옵니다(경기 데이터 · 국내 뉴스는 비어 있음, 선수 세부 기록은 "키를 넣으면 볼 수 있어요" 안내, 챗봇 · AI 리뷰는 꺼짐, 해외 기사는 원문 그대로).

<details>
<summary><b>주기 작업 (서버가 켜져 있는 동안)</b></summary>

| 작업 | 클래스 | 처음 실행 | 주기 | 하는 일 |
|---|---|---|---|---|
| 경기 동기화 · 정산 | `FootballSyncScheduler.syncFixtures` | 5초 뒤 | 2분 | 어제 ~ 6일 뒤 경기 저장, 바뀐 스코어 푸시, 끝난 경기 승부예측 정산 |
| 순위 · 시즌 경기 · 최근 5경기 | `FootballSyncScheduler.syncStandings` | 20초 뒤 | 3시간 | 대회별 순위표, 시즌 경기 전체 저장(지난 라운드 · 토너먼트 대진), 끝난 경기로 최근 5경기 계산 |
| 득점 순위 · 선수 기록 | `PlayerStatSyncService` | 1분 뒤 | 3시간 | 대회별 득점 상위 100명 기록 |
| 선수 세부 기록 (키가 있을 때만) | `ApiFootballSyncService` | 15분 뒤 | 20분 | API-Football 팀 목록 → 팀별 선수 기록을 한 번에 최대 8회, 하루 90회까지. 리그 하나를 다 받으면 하루 뒤 다시 |
| 스쿼드 | `PlayerSyncService` | 3분 뒤 | 하루 | 대회 참가 팀 선수 저장 · 빠진 선수 정리 |
| 한글 이름 | `KoreanNameSyncService` | 10분 뒤 | 6시간 | Wikidata 에서 300명씩(20명 단위 질의) |
| 사진 · 등번호 · 얼굴 위치 | `PlayerPhotoSyncService` | 12분 뒤 | 10분 | Wikidata 에서 400명씩(20명 단위 질의), OpenCV 로 150장씩 얼굴 분석 |
| 메일 링크 토큰 정리 | `EmailAuthService.cleanup` | 매일 04:17 | 하루 | 기한이 하루 넘게 지난 이메일 인증 · 비밀번호 재설정 토큰 삭제 |

football-data.org 요청은 모두 `FootballDataClient` 한곳을 지나며 6.5초 간격을 지켜서(무료 플랜 분당 10회), 작업이 겹쳐도 한도를 넘지 않습니다.

</details>

<br/>

<a id="db"></a>

## 🗄️ DB 구조

MySQL 테이블은 Flyway(`src/main/resources/db/migration`, `V1` ~ `V34`)가 만들고 바꿉니다. 거의 모든 테이블에 `created_at` · `updated_at`(JPA 가 자동 기록)이 있어서 아래 그림에서는 뺐습니다.
그림은 GitHub 에서 자동으로 그려집니다(Mermaid). `PK` 기본 키 · `FK` 외래 키 · `UK` 중복 금지.

<details>
<summary><b>경기 데이터 (football-data.org · Wikidata 에서 받아 저장)</b></summary>

```mermaid
erDiagram
    league ||--o{ fixture : "리그 경기"
    league ||--o{ standing : "순위표"
    league ||--o{ player_stat : "대회 기록"
    league ||--o{ player_detail_stat : "세부 기록"
    league ||--o{ api_football_sync : "세부 기록 받기 진행"
    team ||--o{ fixture : "홈 / 원정"
    team ||--o{ standing : "순위 한 줄"
    team |o--o{ player : "소속 선수"
    player ||--o{ player_stat : "시즌 기록"
    player |o--o{ player_detail_stat : "이름으로 이어짐"

    league {
        bigint id PK
        int external_id UK "football-data 대회 id"
        varchar name
        varchar korean_name
        varchar country
        varchar logo_url
    }
    team {
        bigint id PK
        int external_id UK "football-data 팀 id"
        varchar name
        varchar korean_name
        varchar search_names "한글 이름 · 별명 (검색용)"
        varchar recent_form "모든 대회 최근 5경기 WDLWW"
        varchar logo_url
    }
    fixture {
        bigint id PK
        int external_id UK
        bigint league_id FK
        bigint home_team_id FK
        bigint away_team_id FK
        int season "시즌 시작 연도"
        varchar round
        datetime kickoff_at "한국 시간"
        varchar status "SCHEDULED LIVE FINISHED POSTPONED CANCELLED"
        int elapsed "진행 시간(분)"
        int home_score
        int away_score
        int home_penalty
        int away_penalty
        bit settled "승부예측 정산 끝"
        datetime finished_at "처음 끝난 시각"
    }
    standing {
        bigint id PK
        bigint league_id FK "UK league + season + team"
        bigint team_id FK
        int season
        int team_rank
        int played
        int win
        int draw
        int lose
        int goals_for
        int goals_against
        int points
        varchar form "리그 최근 5경기"
        varchar group_name "조 이름 (월드컵 · 유로), 리그는 NULL"
        datetime played_changed_at "경기 수가 바뀐 시각"
    }
    player {
        bigint id PK
        int external_id UK
        bigint team_id FK "이적하면 바뀜, 팀이 없어지면 NULL"
        varchar name
        varchar korean_name "Wikidata"
        varchar position "Centre-Back 등"
        varchar role "GK DF MF FW"
        int shirt_number "실제 등번호"
        varchar shirt_number_source "FD · AF · WD (앞쪽 우선)"
        varchar nationality
        date date_of_birth
        varchar photo "위키미디어 사진 파일 이름"
        varchar wikidata_id "Wikidata 번호 Q…, 생년월일로 확인된 경우만"
        double photo_face_x "얼굴 위치 (비율)"
        double photo_face_y
        double photo_face_w
        double photo_ratio "사진 세로 / 가로"
        datetime synced_at "스쿼드 동기화 시각"
    }
    player_stat {
        bigint id PK
        bigint player_id FK "UK player + league + season"
        bigint league_id FK
        bigint team_id FK
        int season
        int played_matches
        int goals
        int assists
        int penalties
    }
    player_detail_stat {
        bigint id PK
        bigint league_id FK "UK league + season + api_player_id"
        int season
        int api_player_id "API-Football 선수 ID"
        bigint player_id FK "사이트 선수 (이름으로 찾았을 때)"
        varchar name
        varchar role "GK · DF · MF · FW"
        varchar team_name
        int appearances
        int minutes
        double rating "평균 평점"
        int tackles
        int interceptions
        int blocks
        int duels_won
        int dribbles_success
        int key_passes
        int shots_on
        int saves
        int yellow_cards
    }
    api_football_sync {
        bigint id PK
        bigint league_id FK "UK league + season"
        int season
        varchar team_ids "돌아가며 받을 팀 ID 목록"
        int team_index "지금 받는 팀 순서"
        int next_page "그 팀의 다음 페이지 (20명씩)"
        int total_pages
        datetime completed_at "끝까지 받은 시각"
        varchar last_error "플랜 제한 등"
    }
    api_football_squad {
        int api_team_id PK "API-Football 팀 ID"
        varchar team_name
        int players "받은 선수 수"
        int matched "등번호를 넣은 수"
        datetime synced_at "받은 시각 (30일마다 다시)"
        varchar last_error
    }
```

</details>

<details>
<summary><b>회원 · 승부예측 · 팬 평점 · 전술판</b></summary>

```mermaid
erDiagram
    member ||--o{ social_account : "소셜 로그인 연결"
    member ||--o{ email_token : "인증 · 재설정 메일 링크"
    member }o--o| team : "좋아하는 팀"
    member ||--o{ prediction : "승부예측"
    fixture ||--o{ prediction : ""
    member ||--o{ match_rating : "경기 평점"
    fixture ||--o{ match_rating : ""
    match_rating ||--o{ player_rating : "선수별 점수"
    player |o--o{ player_rating : ""
    player |o--o{ match_rating : "MOM"
    fixture ||--o| match_review : "AI 리뷰"
    member ||--o{ tactic_board : "저장한 전술판"
    member ||--o{ member_badge : "산 뱃지"

    member {
        bigint id PK
        varchar email UK "소문자로 저장"
        varchar password "BCrypt"
        varchar nickname UK
        varchar role "USER ADMIN WITHDRAWN"
        int point "번 포인트 누적 (랭킹 점수)"
        int spent_point "뱃지 상점에서 쓴 포인트"
        varchar badge "닉네임 옆에 단 뱃지"
        int current_streak "연속 적중"
        int best_streak
        bigint favorite_team_id FK
        bit password_login "이메일 로그인 가능"
        datetime email_verified_at "이메일 인증 시각 (null = 인증 전)"
        datetime suspended_until "이용 정지 끝 (null = 정지 아님, 9999-12-31 = 영구)"
        varchar suspend_reason "정지 사유"
    }
    member_badge {
        bigint id PK
        bigint member_id FK
        varchar badge "ROOKIE ~ CHAMPION (회원당 한 번, 등급은 코드의 Badge 목록)"
        int price "산 때의 가격"
    }
    email_token {
        bigint id PK
        bigint member_id FK
        varchar purpose "VERIFY_EMAIL RESET_PASSWORD"
        varchar token_hash UK "SHA-256 (원문은 메일에만)"
        datetime expires_at
        datetime used_at "쓰거나 새 링크로 대체되면 채움"
    }
    social_account {
        bigint id PK
        bigint member_id FK
        varchar provider "google kakao apple, UK provider + provider_user_id"
        varchar provider_user_id
        varchar email
    }
    prediction {
        bigint id PK
        bigint member_id FK "UK member + fixture"
        bigint fixture_id FK
        varchar pick "HOME DRAW AWAY"
        int home_score_pick
        int away_score_pick
        varchar result "PENDING WIN LOSE"
        int earned_point
        bit exact_hit "스코어 적중"
        bit upset_hit "소수 의견 적중"
        int streak_bonus
        datetime settled_at
    }
    match_rating {
        bigint id PK
        bigint member_id FK "UK member + fixture"
        bigint fixture_id FK
        int fun "재미도 1-5"
        bigint mom_player_id FK
        varchar mom_player_name
        varchar mom_side "HOME AWAY"
    }
    player_rating {
        bigint id PK
        bigint match_rating_id FK
        bigint fixture_id FK
        bigint player_id FK
        varchar player_name "그때 이름 (선수가 지워져도 남김)"
        varchar player_role
        varchar side "HOME AWAY"
        int score "1-10"
    }
    match_review {
        bigint id PK
        bigint fixture_id FK "UK"
        varchar title
        text body
        varchar model "쓴 Gemini 모델"
        int rating_count "쓸 때 평점 참여자 수"
    }
    tactic_board {
        bigint id PK
        bigint member_id FK
        varchar title
        mediumtext data "판 전체 JSON"
        varchar share_code UK "공유 링크 코드"
    }
```

</details>

<details>
<summary><b>커뮤니티</b></summary>

```mermaid
erDiagram
    member ||--o{ post : "글쓴이"
    post ||--o{ comment : "댓글"
    member ||--o{ comment : ""
    post ||--o{ post_like : "좋아요"
    member ||--o{ post_like : ""
    post ||--o{ post_report : "신고"
    member ||--o{ post_report : ""
    post ||--o{ post_image : "첨부 이미지"
    post ||--o{ post_tag : "팀 · 선수 태그"

    post {
        bigint id PK
        bigint member_id FK
        varchar category "FREE MATCH TRANSFER OVERSEAS TACTICS"
        varchar title
        text content
        int view_count
        int like_count
        int comment_count
        int report_count
        int report_reviewed_count "관리자가 확인한 신고 수"
        bit blinded "신고로 가려짐"
        bit deleted "삭제 표시 (실제로 안 지움)"
        varchar tactic_code "붙인 전술판 share_code"
    }
    comment {
        bigint id PK
        bigint post_id FK
        bigint member_id FK
        varchar content
    }
    post_like {
        bigint id PK
        bigint post_id FK "UK post + member"
        bigint member_id FK
    }
    post_report {
        bigint id PK
        bigint post_id FK "UK post + member"
        bigint member_id FK
        varchar reason "SPAM ABUSE ADULT ILLEGAL PRIVACY ETC"
        varchar detail
    }
    post_image {
        bigint id PK
        bigint post_id FK "글이 지워지면 같이 지움"
        varchar url "/uploads/posts/..."
        int sort_order "0 이 대표 이미지"
    }
    post_tag {
        bigint id PK
        bigint post_id FK "UK post + type + ref_id"
        varchar type "TEAM PLAYER"
        bigint ref_id "team.id 또는 player.id"
        varchar name "태그할 때 이름"
        int sort_order
    }
```

</details>

<details>
<summary><b>직접 관리하는 테이블 (다른 테이블과 연결 없음)</b></summary>

| 테이블 | 내용 | 처음 데이터 |
|---|---|---|
| `overseas_player` | 해외파 한국 선수: 이름(한글 · 영문 · 다른 표기), 포지션, 소속팀 · 원소속팀(임대), 리그, 나라, 도시와 지도 좌표, 보여 줄 순서 | `V5` · `V9` |
| `transfer` | 확정 이적: 선수(한글 · 영문 · 국적 · 한국 선수 여부), 이전 → 새 구단 · 리그, 종류(완전 이적 · 임대 · 자유 · 임대 복귀), 이적료(백만 유로) · 옵션, 발표일, 계약 기간 | `V6` |
| `flyway_schema_history` | Flyway 가 어떤 마이그레이션을 적용했는지 기록 (직접 고치지 않기) | 자동 |

</details>

### 연결 규칙 · 메모

- **외래 키 없이 연결되는 값**: `post.tactic_code` → `tactic_board.share_code`, `post_tag.ref_id` → `team.id` 또는 `player.id`(`type` 으로 구분). 전술판이 지워지면 글에는 "삭제했어요" 안내가 나오고, 태그는 저장해 둔 이름(`post_tag.name`)이 그대로 보입니다.
- **지울 때 같이 바뀌는 것**: 선수가 지워지면 `player_stat` 은 같이 지워지고, 평점의 `player_id` · `mom_player_id` 는 NULL 이 됩니다(이름은 남음). 글의 `post_image` · `post_tag` 는 글과 같이 지워지지만, 글은 보통 `deleted` 표시만 합니다.
- **회원 탈퇴**: 행을 지우지 않고 이메일 · 닉네임을 익명 값으로 바꾸고 `role = WITHDRAWN` 으로 둡니다(글 · 예측 기록 유지).
- 엔티티(자바 클래스)와 테이블은 이름이 같습니다(예: `Fixture` ↔ `fixture`, `photoFaceX` ↔ `photo_face_x`). 컬럼을 추가할 때는 엔티티와 함께 새 `V36__…sql` 파일을 만들고, 이미 적용된 마이그레이션 파일은 고치지 않습니다(체크섬 오류).

<details>
<summary><b>Redis (DB 밖에 따로 저장하는 값)</b></summary>

| 키 | 내용 | 유효 기간 |
|---|---|---|
| `auth:refresh:{토큰 해시}` · `auth:refresh:member:{회원 id}` | 리프레시 토큰 (원문 대신 해시) · 회원별 토큰 목록 | 로그인 유지 기간 |
| `auth:login-fail:email:{이메일}` · `auth:login-fail:ip:{IP}` | 로그인 실패 횟수 | 잠금 시간 |
| `auth:mail-cooldown:{용도}:{회원 id}` · `auth:mail-ip:{IP}` | 인증 · 재설정 메일 재발송 간격 · IP 별 요청 수 | 60초 · 1시간 |
| `auth:suspended:{회원 id}` | 방금 이용 정지된 회원 (정지 전에 받은 로그인 토큰도 막음) | 31분 (토큰 유효 시간 + 1분) |
| `oauth2:auth-request:{state}` | 소셜 로그인 중인 요청 | 몇 분 |
| `ranking:points` · `ranking:week:{월요일}` · `ranking:month:{YYYY-MM}` | 포인트 랭킹 (정렬 집합) | 누적 / 100일 |
| `apifootball:requests:{UTC 날짜}` | API-Football 오늘 쓴 요청 수 (서버를 다시 켜도 하루 한도를 넘지 않게) | 2일 |

</details>

<br/>

<a id="security"></a>

## 🔐 보안 및 설정 관리

- DB 비밀번호, JWT 시크릿, API 키, 소셜 로그인 키 등 **민감 정보는 저장소에 커밋하지 않습니다.**
- 키는 **환경변수** 또는 **`config/application.yaml`**(프로젝트 루트, gitignore 처리)에 넣습니다.
  `src/main/resources/application.yaml`에는 `${FOOTBALL_API_KEY:}` 같은 **빈 자리만** 둡니다. (`:` 뒤에 실제 값을 쓰지 않기)
- `config-example/application.yaml` 을 `config/application.yaml` 로 복사한 뒤, **쓰려는 줄만 맨 앞의 `#` 을 지우고** 값을 넣습니다.
  값이 없는 줄의 `#` 은 지우지 마세요. 이 파일의 값은 비어 있어도 기본 설정을 덮어씁니다.
- **커밋 전 검사**: 저장소를 받은 뒤 한 번만 아래 명령을 실행하면, 키·토큰·개인 키가 섞인 커밋을 자동으로 막습니다.

  ```bash
  git config core.hooksPath .githooks
  ```

  막는 것: `config/` · `.env` · `*.p8` 파일, `node_modules` · `build` · `.gradle` · `.idea` · `frontend/dist` 폴더,
  football-data 토큰(16진수 32자리), Google 키(`AIza…`, 새 형식 `AQ.…`), 환경변수 기본값에 적은 비밀 값, 개인 키(PRIVATE KEY).
  그리고 `gradlew` · `gradlew.bat` 이 **빈 파일이거나 지워진 채로** 올라가는 것도 막습니다(빈 `gradlew` 가 두 번 올라가서 CI 테스트가 돌지 않은 적이 있어, CI 에도 "gradlew 확인" 단계를 두었습니다).
- **깃허브 검사**: push 할 때마다 GitHub Actions(`.github/workflows/secret-scan.yml`, gitleaks)가 커밋에 키가 섞였는지 한 번 더 검사합니다. 내 컴퓨터의 커밋 전 검사를 건너뛰었어도 깃허브 Actions 탭에 빨간 ✖ 로 알려 줍니다.
- 키가 이미 올라갔다면: ① 키를 먼저 새로 발급(기존 키 폐기) ② `git filter-repo` 로 기록에서 지우고 강제 push. 기록에서 지워도 이미 복사된 곳이 있을 수 있어서 ①이 꼭 필요합니다.
- 애플 로그인 키 파일(`.p8`)도 커밋하지 않습니다.
- **JWT 비밀 값**(`jwt.secret` / `JWT_SECRET`): 로그인 토큰의 서명 키라서 이 값을 아는 사람은 아무 회원(관리자 포함)의 토큰을 만들 수 있습니다. 그래서 코드에는 기본값을 두지 않습니다.
  - 비워 두면 서버를 켤 때마다 무작위 임시 키를 씁니다(로컬 개발용). 재시작하면 로그인 토큰이 바뀌지만 "로그인 상태 유지" 토큰(Redis)으로 화면이 자동으로 다시 받아서 다시 로그인할 필요는 없습니다.
  - 예전 기본값(`local-dev-secret…change-me…`)처럼 공개된 값이나 32바이트보다 짧은 값을 넣으면 서버가 켜지지 않습니다.
  - 운영 서버 · 서버 여러 대는 같은 무작위 값을 꼭 넣으세요. 만드는 방법:

    ```powershell
    # PowerShell
    $b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
    ```
    ```bash
    # Git Bash · macOS · Linux
    openssl rand -base64 48
    ```
  - 값이 새어 나갔다면 바꾸기만 하면 됩니다. 기존 로그인 토큰은 모두 무효가 되고(최대 30분 안에 자동 재발급), 리프레시 토큰은 영향이 없습니다.
- `compose.yaml`의 계정 정보는 **로컬 개발 전용** 값입니다.

**비밀 값 (키 · 토큰 — `config/application.yaml` 이나 환경변수로만)**

| 환경변수 | 용도 |
|---|---|
| `FOOTBALL_API_KEY` | football-data.org 토큰 (없으면 경기 · 순위가 비어 있음) |
| `API_FOOTBALL_KEY` | API-Football 키 (api-football.com 무료 가입, 대시보드의 키). 선수 세부 기록(평점 · 태클 · 선방 …)용, 없으면 그 기록만 비어 있음 |
| `GOOGLE_CLIENT_ID` · `GOOGLE_CLIENT_SECRET` | 구글 로그인 |
| `KAKAO_CLIENT_ID` · `KAKAO_CLIENT_SECRET` | 카카오 로그인 |
| `APPLE_CLIENT_ID` · `APPLE_TEAM_ID` · `APPLE_KEY_ID` · `APPLE_PRIVATE_KEY_PATH`(또는 `APPLE_PRIVATE_KEY`) | 애플 로그인 (`docs/SOCIAL_LOGIN.md` 참고) |
| `NAVER_CLIENT_ID` · `NAVER_CLIENT_SECRET` | 해외축구 뉴스 (네이버 API 허브) |
| `GEMINI_API_KEY` | AI 축구 챗봇 · AI 경기 리뷰 · 해외 기사 번역 (Google AI Studio 무료 키, 요즘 키는 `AQ.` 로 시작) |
| `JWT_SECRET` | 로그인 토큰(JWT) 서명 키. 비우면 실행마다 임시 키, 운영은 64자 이상 무작위 값 필수 (위 'JWT 비밀 값') |
| `SPRING_MAIL_HOST` · `SPRING_MAIL_USERNAME` · `SPRING_MAIL_PASSWORD` | 인증 · 재설정 메일 SMTP (Gmail 은 `smtp.gmail.com` + 앱 비밀번호). 없으면 메일 대신 서버 로그에 링크. 보내는 사람 표시는 `MAIL_FROM`(비밀 아님) |

**설정 값 (비밀 아님 — 기본값으로 동작, 필요할 때만)**

| 환경변수 | 기본값 | 용도 |
|---|---|---|
| `FOOTBALL_API_ENABLED` | `true` | football-data.org 자동 동기화 (토큰이 있어도 끄려면 `false`) |
| `FOOTBALL_API_SEASON` | `2026` | 순위 화면 기본 시즌 (2026 = 2026-27 시즌) |
| `FOOTBALL_API_LINEUPS` | `false` | `true` 면 경기 라인업을 football-data.org 에서 받음 (Deep Data 유료 플랜 필요, 기본은 "준비 중") |
| `API_FOOTBALL_ENABLED` | `true` | API-Football 동기화 (키가 있어도 끄려면 `false`) |
| `API_FOOTBALL_SEASON` | `2024` | API-Football 에서 받을 시즌 (무료 플랜은 2022~2024만, 유료면 빈 값 = 이번 시즌) |
| `GEMINI_MODEL` | `gemini-flash-latest` | Gemini 모델 이름 (AI Studio 표기 그대로 소문자, 404 가 나면 다른 Flash 모델로) |
| `ADMIN_EMAILS` | (없음) | 서버를 켤 때 관리자로 지정할 회원 이메일 (쉼표로 여러 개) |
| `REQUIRE_EMAIL_VERIFIED` | `true` | `false` 면 이메일 인증 없이도 글 · 댓글 가능 |
| `FRONTEND_URL` | `http://localhost:5173` | 메일 속 링크 · 소셜 로그인 뒤 돌아갈 프론트엔드 주소 |
| `COOKIE_SECURE` | `false` | https 로 배포하면 `true` (리프레시 토큰 쿠키 Secure) |
| `KAKAO_SCOPE` | `profile_nickname` | 카카오 동의 항목 (이메일까지 받으면 `profile_nickname,account_email`) |
| `PLAYER_PHOTO_FACE_DETECT` | `true` | 선수 사진 얼굴 인식(OpenCV). `false` 면 사진 위쪽 가운데 기준으로 자름 |
| `SWAGGER_ENABLED` | `true` | 운영에서 API 문서(Swagger)를 숨기려면 `false` |

```gitignore
### Secrets ###
application-local.yml
application-local.yaml
.env
/config/
*.p8

### Frontend ###
node_modules/
frontend/dist/
```

<br/>

<a id="api"></a>

## 🔌 API 목록

서버를 켠 뒤 **http://localhost:8080/swagger-ui.html** 에서 모든 API 를 보고 바로 요청해 볼 수 있습니다. 아래는 기능별 요약입니다 (buildup-football.com 기능 대응).

<details>
<summary><b>API 전체 목록 (58개)</b></summary>

| 기능 | Method | URL | 인증 |
|---|---|---|---|
| 회원가입 / 로그인(JWT) | POST | `/api/auth/signup`, `/api/auth/login` | - |
| 로그인 자동 연장 / 로그아웃 | POST | `/api/auth/refresh`, `/api/auth/logout` (리프레시 토큰은 HttpOnly 쿠키) | - |
| 소셜 로그인 (구글·카카오·애플) | GET | `/oauth2/authorization/{google\|kakao\|apple}` → 끝나면 프론트 `/oauth/callback` | - |
| 사용 가능한 소셜 로그인 목록 | GET | `/api/auth/providers` | - |
| 내 정보 / 좋아하는 팀 팔로우 · 해제 | GET / PUT / DELETE | `/api/members/me`, `/api/members/me/favorite-team` | ✅ |
| 닉네임 · 비밀번호 변경 | PATCH | `/api/members/me/nickname`, `/api/members/me/password` | ✅ |
| 뱃지 상점 (쓸 수 있는 포인트 · 뱃지 목록) | GET | `/api/members/me/badges` | ✅ |
| 뱃지 사기 | POST | `/api/members/me/badges/{code}` | ✅ |
| 닉네임 옆 뱃지 달기 · 떼기 (`{code: null}` 이면 떼기) | PUT | `/api/members/me/badge` | ✅ |
| 회원 탈퇴 (비밀번호 확인) | POST | `/api/members/me/withdraw` | ✅ |
| 비밀번호 재설정 메일 · 링크 확인 · 새 비밀번호 | POST | `/api/auth/password/forgot`, `/api/auth/password/reset/check`, `/api/auth/password/reset` | - |
| 이메일 인증 (메일 링크) · 인증 메일 다시 보내기 | POST | `/api/auth/email/verify`, `/api/members/me/email-verification` | - / ✅ |
| 리그 목록 | GET | `/api/leagues` | - |
| 경기일정 (날짜·리그·팀 필터) | GET | `/api/fixtures?date=2026-11-22&leagueId=1&teamId=3` | - |
| 경기 상세 | GET | `/api/fixtures/{id}` | - |
| 홈 "오늘의 승부예측" 경기 (곧 시작할 경기가 없으면 204) | GET | `/api/fixtures/featured` | - |
| 좋아하는 팀 고르기용 팀 목록 | GET | `/api/teams` | - |
| 영문 이름으로 팀 엠블럼 찾기 (역대 우승 · 지난 챔스) | GET | `/api/teams/logos?names=Real Madrid,AC Milan` | - |
| 상대 전적 (최근 맞대결 10경기) | GET | `/api/fixtures/{id}/h2h` | - |
| 선수 세부 기록 순위 (API-Football) | GET | `/api/leagues/{id}/player-stats?type=rating\|tackles\|interceptions\|blocks\|duelsWon\|dribbles\|keyPasses\|shotsOn\|saves\|yellowCards&role=DF&size=50` | - |
| 득점 · 도움 · 공격포인트 순위 | GET | `/api/leagues/{id}/leaders?type=goals\|assists\|points&size=50&role=FW\|MF\|DF\|GK` | - |
| 팀 기록 (통계) | GET | `/api/leagues/{id}/team-stats?season=2026` | - |
| 순위표 | GET | `/api/leagues/{id}/standings?season=2026` | - |
| 실시간 순위표 (순위표 + 진행 중 · 방금 끝난 경기) | GET | `/api/leagues/{id}/standings/live` | - |
| 대회 경기 나눠 보기 (조별리그 / 토너먼트 라운드별) | GET | `/api/leagues/{id}/tournament` | - |
| 역대 우승 클럽 엠블럼 (영문 이름으로 DB 팀 찾기) | GET | `/api/teams/logos?names=Real Madrid,Milan` (찾은 것만 `{이름: 주소}`) | - |
| 경기 라인업 (선발 · 교체 · 포메이션 · 감독) | GET | `/api/fixtures/{id}/lineups` (`preparing: true` 면 준비 중, `football.api.lineups` 로 켜기) | - |
| 승부예측 현황 (홈/무/원정 %) | GET | `/api/fixtures/{id}/predictions` | - |
| 승부예측 참여 | POST | `/api/fixtures/{id}/predictions` `{"pick":"HOME","homeScore":2,"awayScore":1}` (스코어는 선택) | ✅ |
| 팬 평점 조회 / 내 평점 저장 | GET / PUT | `/api/fixtures/{id}/ratings` `{"fun":4,"momPlayerId":12,"ratings":[{"playerId":12,"score":8}]}` | - / ✅ |
| AI 경기 리뷰 | GET | `/api/fixtures/{id}/review` (status: `READY` · `GENERATING` · `NEED_RATINGS` · `FAILED` · `DISABLED` · `NOT_FINISHED`) | - |
| 내 예측 기록 | GET | `/api/members/me/predictions?filter=all\|pending\|win\|lose&page=0` | ✅ |
| 포인트 랭킹 / 내 순위 | GET | `/api/rankings?period=all\|week\|month`, `/api/members/me/rank?period=…` | - / ✅ |
| 커뮤니티 글 | GET/POST/PUT/DELETE | `/api/posts?sort=latest\|popular&days=7&fallback=false`, `/api/posts?teamId=` · `?playerId=`(태그한 글), `/api/posts/{id}` (저장 시 `tags: [{"type":"TEAM","id":2}]`) | 쓰기 ✅ |
| 게시글 좋아요 / 취소 | POST / DELETE | `/api/posts/{id}/like` (응답: `liked`, `likeCount`) | ✅ |
| 전술판 저장 · 목록 · 수정 · 삭제 | POST / GET / PUT / DELETE | `/api/tactics`, `/api/tactics/me`, `/api/tactics/{id}` | ✅ |
| 공유 전술판 보기 | GET | `/api/tactics/shared/{code}` | - |
| 이미지 올리기 | POST | `/api/uploads/images` (multipart `file`, 응답 `url` → 글 저장 때 `imageUrls` 에 넣기) | ✅ |
| 게시글 신고 | POST | `/api/posts/{id}/report` `{"reason":"SPAM","detail":"…"}` (사유: SPAM · ABUSE · ADULT · ILLEGAL · PRIVACY · ETC) | ✅ |
| 관리자: 대시보드 숫자 | GET | `/api/admin/stats` | 관리자 |
| 관리자: 신고 들어온 글 · 신고 내역 | GET | `/api/admin/reports?status=PENDING\|BLINDED\|ALL&page=0`, `/api/admin/posts/{id}/reports` | 관리자 |
| 관리자: 문제없음 · 가리기 · 삭제 | POST / POST / DELETE | `/api/admin/posts/{id}/keep`, `/api/admin/posts/{id}/blind`, `/api/admin/posts/{id}` | 관리자 |
| 관리자: 회원 목록 · 권한 바꾸기 | GET / PATCH | `/api/admin/members?q=&role=USER\|ADMIN\|WITHDRAWN&suspended=true`, `/api/admin/members/{id}/role` `{"role":"ADMIN"}` | 관리자 |
| 관리자: 이용 정지 · 해제 | POST / DELETE | `/api/admin/members/{id}/suspension` `{"days":7,"reason":"욕설"}` (days 를 비우면 영구) | 관리자 |
| 댓글 | GET/POST/DELETE | `/api/posts/{id}/comments`, `/api/comments/{id}` | 쓰기 ✅ |
| 이적시장 (기간·리그·한국 선수·검색·정렬) | GET | `/api/transfers?window=2026-summer&league=프리미어리그&korean=true&q=&sort=fee` | - |
| 해외축구 뉴스 (국내, 네이버) | GET | `/api/news?topic=EPL&q=손흥민&start=1` | - |
| 해외 매체 뉴스 (RSS + AI 번역) | GET | `/api/news/global?topic=ALL\|EPL\|UCL\|EUROPE\|TRANSFER` (`translating: true` 면 잠시 뒤 다시 요청) | - |
| 해외파 선수 목록 (지도 좌표 포함) | GET | `/api/overseas` | - |
| 팀빌더: 선수 카드 · 인기 선수 · 팀 선수단 | GET | `/api/lineup/players?ids=1,2`, `/api/lineup/popular?role=GK\|DF\|MF\|FW&limit=12`, `/api/lineup/teams/{teamId}` | - |
| 팀빌더: 선수 사진 (이미지로 저장용) | GET | `/api/lineup/photo/{playerId}` | - |
| 팀 스쿼드 (전술판 벤치) | GET | `/api/teams/{id}/squad` | - |
| 팀·선수 검색 (헤더 검색창) | GET | `/api/search?q=아스널&limit=5` | - |
| 팀 페이지 (정보·순위·경기·선수단) | GET | `/api/teams/{id}/profile` | - |
| 선수 페이지 (프로필·대회별 기록) | GET | `/api/players/{id}` | - |
| 선수 커리어 (Wikidata) | GET | `/api/players/{id}/career`, `/api/career?name=손흥민&lang=ko&korea=true` | - |
| AI 챗봇 질문 / 남은 질문 수 | POST / GET | `/api/chat` `{"messages":[{"role":"user","text":"오늘 경기"}]}`, `/api/chat/status` | - (로그인하면 한도 ↑) |
| 실시간 스코어 (STOMP) | WS | `/ws` → 구독 `/topic/live`, `/topic/fixtures/{id}` | - |

</details>

<br/>

<a id="data"></a>

## 📊 데이터 · 동작 방식

외부 데이터를 어디서 받아 어떻게 쓰는지, 기능별 동작 규칙입니다. 궁금한 주제를 펼쳐 보세요.

**데이터 제공처 한눈에 (모두 무료 플랜 기준)**

| 제공처 | 받는 것 | 무료 플랜 제한 | 키가 없으면 |
|---|---|---|---|
| football-data.org | 경기 · 순위 · 스쿼드 · 득점 순위 | 대회 12개, 분당 10회, 이번 시즌만, 라인업은 유료(Deep Data) | 경기 · 순위가 비어 있음 |
| API-Football | 선수 세부 기록 (평점 · 태클 · 가로채기 · 선방 …) · 지금 등번호(스쿼드) | 하루 100회, **2022~2024 시즌만** → 2024-25 시즌 기록(월드컵 2022 · 유로 2024), `page` 3까지 → 팀별로 받음 | 세부 기록에 키 안내만 |
| Wikidata · 위키미디어 | 커리어 · 한글 이름 · 사진 · 등번호(보충) | 키 없음 (요청 간격만 지킴) | - |
| 네이버 API 허브 · 해외 RSS | 해외축구 뉴스 | 네이버는 하루 호출 한도 있음, RSS 는 키 없음 | 국내 뉴스가 비어 있음 (해외 기사는 그대로) |
| Google Gemini | 챗봇 · AI 리뷰 · 기사 번역 | 무료 등급 분당 · 하루 한도 | 챗봇 · 리뷰 꺼짐, 기사 원문 |

<details>
<summary><b>경기 · 순위</b></summary>

경기 데이터는 [football-data.org](https://www.football-data.org/) 무료 플랜에서 가져옵니다.
(무료 플랜 12개 대회 전부: 프리미어리그 · 라리가 · 세리에A · 분데스리가 · 리그1 · 챔피언스리그 · 챔피언십 · 에레디비시 · 프리메이라리가 · 브라질 세리에A · 월드컵 · 유로, 스코어는 지연 제공)

- 대회 목록은 `application.yaml` 의 `football.api.competitions` 에서 바꿉니다. 유로파리그 · FA컵 같은 컵 대회는 무료 플랜에 없습니다(유료 플랜으로 바꾸면 코드만 추가).
- 월드컵 · 유로(국가대표 대회)는 경기 · 순위 · 득점만 받고, 선수 스쿼드 동기화에서는 뺍니다. 넣으면 선수 소속팀이 국가대표로 바뀌기 때문입니다(`FootballApiProperties.clubCompetitions()`).
- 순위표 기본 시즌은 리그마다 "순위표가 있는 가장 최근 시즌"입니다. 브라질은 1~12월 시즌, 유로는 4년마다라서 하나의 설정값으로 맞출 수 없기 때문입니다(없으면 `football.api.season`).
- 조별리그가 있는 대회는 `standing.group_name`(`V27`)에 조 이름을 저장하고, 순위표 · 실시간 순위표를 조별로 나눠 보여 줍니다. 알파벳 1~2자(A ~ L)인 진짜 조 이름만 저장해서, 일반 리그 순위표에 오는 "Matchday" 같은 값은 무시합니다(`V28` 이 예전에 잘못 저장된 값을 정리).
- 3시간마다 대회별 **시즌 경기 전체**(`GET /competitions/{code}/matches`)를 받아 DB 에 채웁니다. 2분 동기화는 어제 ~ 6일 뒤만 받아서, 지난 라운드와 토너먼트 대진은 이 작업으로 들어옵니다. 한꺼번에 들어온 지난 경기는 실시간 푸시 · 실시간 순위표 · 승부예측 정산 대상에서 뺍니다.

- 환경변수 `FOOTBALL_API_KEY` 에 football-data.org 토큰을 넣으면 2분마다 경기, 3시간마다 순위가 동기화되고
  종료된 경기는 승부예측이 킥오프 순서대로 자동 정산됩니다.
- **승부예측 포인트**: 승무패 적중 10P, 정확한 스코어까지 맞히면 20P 추가, 참여자 5명 이상이고 고른 사람이 25% 미만인 결과를 맞히면 5P 추가, 연속 적중 보너스(3연속 5P · 5연속 10P · 10연속부터 5연속마다 30P). 점수는 `application.yaml` 의 `app.prediction` 에서 바꿀 수 있습니다. 승부차기까지 간 경기는 무승부로 정산합니다.
- **번 포인트 · 쓸 수 있는 포인트**: `member.point` 는 번 포인트 누적이라 랭킹 점수로 쓰고, 뱃지 상점에서 쓴 만큼은 `member.spent_point` 에 따로 쌓습니다. 쓸 수 있는 포인트 = 번 포인트 − 쓴 포인트(0 아래로는 안 내려감)라 뱃지를 사도 순위가 내려가지 않습니다. 구매는 회원 줄을 잠근 채 처리하고(동시에 두 개를 사도 모자라지 않게), `Member` 는 바뀐 칸만 저장해서(`@DynamicUpdate`) 예측 정산과 구매가 서로의 숫자를 덮어쓰지 않습니다.
- **팬 평점**: 무료 데이터에는 경기별 출전 명단이 없어서 두 팀 선수단(`player` 테이블)에서 직접 골라 매깁니다. 평점을 매길 때의 선수 이름 · 포지션 · 소속(홈 / 원정)을 함께 저장해서, 나중에 이적하거나 선수 데이터가 바뀌어도 그 경기 평점은 그대로 남습니다. 경기 종료 후 14일(`RatingService.OPEN_DAYS`)까지 매길 수 있고, 다시 저장하면 통째로 바뀝니다.
- **AI 경기 리뷰**: 경기 상세를 열 때 팬 평점 참여자가 `app.ai.review-min-ratings`(기본 3)명 이상이고 리뷰가 없으면, 백그라운드(가상 스레드)에서 Gemini 를 불러 리뷰를 쓰고 `match_review` 테이블에 저장합니다. 그동안 화면은 "쓰는 중"을 보여 주며 4초마다 다시 확인합니다. 참여자가 두 배(또는 +5명 중 큰 쪽)로 늘고 30분이 지나면 평점 마감 다음 날까지 다시 씁니다. 실패하면 10분 동안은 다시 시도하지 않습니다. AI 키(`app.ai.api-key`)가 없으면 리뷰 칸이 보이지 않습니다.
- **게시글 이미지**: `POST /api/uploads/images` 로 한 장씩 올려 받은 주소를 글 저장 때 `imageUrls` 로 보냅니다. 파일은 `app.upload.dir`(기본 프로젝트 폴더의 `uploads/`, 환경변수 `UPLOAD_DIR`)에 `posts/연/월/무작위이름` 으로 저장되고 `/uploads/**` 로 서빙됩니다(30일 캐시, git 제외).
  형식은 확장자가 아니라 파일 앞부분(매직 바이트)으로 JPG · PNG · GIF · WEBP 만 받고(SVG 제외), 글에는 우리 서버에 실제로 있는 파일 주소만 붙습니다. 서버를 여러 대로 늘리면 S3 같은 공용 저장소로 바꿔야 하고, 글에 안 쓰인 채 남은 파일 정리는 아직 없습니다.
- **기간 랭킹**: Redis 에 누적(`ranking:points`) · 주간(`ranking:week:{그 주 월요일}`) · 월간(`ranking:month:{YYYY-MM}`) 랭킹을 함께 쌓습니다. 주간 · 월간은 100일 뒤 자동 삭제되고, 서버를 켤 때 DB(`prediction.earned_point`, `settled_at`)로 다시 만듭니다.
- **실시간 순위**: `/api/leagues/{id}/standings/live` 가 저장된 순위표와 함께 진행 중인 경기, 끝났지만 순위표에 아직 안 들어간 경기를 줍니다.
  순위표는 3시간마다 갱신돼서, 경기가 처음 끝난 시각(`fixture.finished_at`)이 그 팀 경기 수가 마지막으로 바뀐 시각(`standing.played_changed_at`, `V26`)보다 늦으면 아직 반영 전으로 봅니다(12시간 안에 끝난 경기만).
  계산은 프론트(`utils/liveTable.js`)에서 승점 → 득실차 → 다득점 → 원래 순위 순으로 하고, 실시간 스코어(`/topic/live`)가 오면 바로 다시 계산, 경기가 있는 동안은 3분마다 순위표를 새로 받습니다. 리그마다 다른 동률 규칙(승자승 등)은 반영하지 않은 예상 순위입니다.
- **최근 5경기 승무패**: 무료 플랜 순위표의 `form` 이 비어 있어서, 3시간마다 받는 대회별 시즌 경기(대회당 요청 1회) 중 끝난 경기로 직접 계산합니다.
  순위표는 그 리그 경기만(`standing.form`), 경기일정 · 경기 상세는 모든 대회를 합친 최근 5경기(`team.recent_form`, `V12`)를 보여 줍니다. 왼쪽이 오래된 경기, 오른쪽이 가장 최근 경기이고 승부차기는 이긴 팀을 승으로 셉니다.
- **득점 · 도움 순위**: 3시간마다 받아 두는 대회별 득점 순위(football-data.org `GET /competitions/{code}/scorers`, 무료 플랜 최대 100명, `player_stat` 테이블)로 계산합니다. 득점은 골 → 도움 → 경기 수 적은 순, 도움은 도움 → 골 → 경기 수 적은 순으로 정렬합니다. 도움 순위는 이 100명 안에서만 매겨져서 골 없이 도움만 많은 선수는 빠질 수 있습니다.
  지난 월드컵(2022 · 2018) · 챔스(2025-26 · 2024-25) · 유로(2024 · 2020 · 2016) 득점 · 도움 순위는 API 로 받을 수 없어서 `frontend/src/utils/pastTournaments.js` 의 `leaders` 에 ESPN · UEFA 대회 기록을 적어 두었습니다(골 또는 도움 한 가지만 있어서 그 대회는 다른 열을 숨김). 월드컵 · 유로는 시즌을 "2026 대회"처럼 한 해로 표시하고, 서버가 경기 없는 대회를 올해 시즌(설정값)으로 줄 때는 실제 대회 연도로 보정합니다(유로는 4의 배수 해 → 2026 이면 "2028", 월드컵은 2026 · 2030 …, `utils/leagues.js` 의 `tournamentYear`).
- **통계**: 팀 기록(`/api/leagues/{id}/team-stats`)은 저장된 그 시즌의 끝난 경기 스코어로 서버에서 계산합니다(`football/stats/TeamStatsService`, 킥오프 순으로 연승 · 무패를 셈, 승부차기는 무승부). 선수 기록의 득점 · 도움 · 공격포인트는 득점 순위와 같은 `player_stat` 에서 `type=points`(골+도움), `role`(포지션)로 다시 매기고, 평점 · 태클 · 선방 같은 세부 기록은 아래 API-Football 기록을 씁니다. 슈팅 · 점유율 같은 경기 통계는 아직 없습니다.
- **선수 세부 기록 (API-Football)**: [API-Football](https://www.api-football.com/) 무료 플랜(하루 100회)에서 받아 `player_detail_stat` 에 저장합니다(`external/apifootball`). 무료 플랜은 `page` 를 **3까지만**(리그 전체로는 60명) 허용해서, 리그의 팀 목록(`GET /teams?league=&season=`, 1회)을 먼저 받고 **팀마다** `GET /players?team=&season=&page=`(1페이지 = 20명, 팀당 보통 2페이지, 최대 `apifootball.max-pages`)를 받습니다. 선수 기록에는 그 시즌 여러 대회가 섞여 있어서 이 리그 기록만 골라 더합니다. 리그 하나가 팀 수 × 2 + 1회쯤(프리미어리그 ≈ 41회)이라 20분마다 최대 8회씩 나눠 받고, 몇 번째 팀 · 몇 페이지까지 받았는지는 `api_football_sync` 에 기억합니다(오류가 나도 위치는 그대로, 하루 쉬고 이어서). 하루 사용량은 Redis 에 세고(설정 `apifootball.daily-limit`, 기본 90) 응답 헤더 `x-ratelimit-requests-remaining` 도 확인합니다. 받을 리그와 순서는 `apifootball.leagues`(football-data 대회 ID → API-Football 리그 ID). **무료 플랜은 2022~2024 시즌만 열려 있어서** 받을 시즌을 `apifootball.season`(기본 2024 = 2024-25 시즌, 환경변수 `API_FOOTBALL_SEASON`)으로 정하고, 월드컵 · 유로는 `season-overrides`(월드컵 2022 · 유로 2024)로 따로 정합니다. 화면에는 "2024-25 시즌 기록" 표시와 함께 이번 시즌과 다르다는 안내가 나옵니다(유료 플랜이면 `season:` 을 비우면 이번 시즌). 열리지 않은 시즌을 요청하면 `errors.plan` 오류를 기억해 화면에 안내하고 그 리그는 하루 쉽니다. 단, 인터넷이 끊겨 요청이 아예 닿지 않은 경우(절전 모드에서 깨어난 직후 등)는 하루 한도에서 빼지 않고, 리그도 쉬지 않고, 그번 실행만 멈춘 뒤 20분 뒤에 같은 자리부터 이어 받습니다. 사이트 선수와는 이름(악센트 · 순서 · 하이픈 무시)으로 이어 줍니다. 먼저 이 리그 이번 시즌 순위표 팀의 선수단에서 찾고, 없으면 사이트 전체 선수에서 **딱 한 명**만 맞을 때 이어 줍니다(그사이 다른 리그로 옮긴 선수). 그래도 없으면 영문 이름만 보여 줍니다.
  **처음 다 받는 데 걸리는 시간**: 12개 대회 전체가 약 650~750회라 하루 90회씩 **약 8~9일**입니다(시간당 최대 24회라 서버를 하루 4시간쯤 켜 두면 그날 몫을 다 씀, 꺼져 있는 동안은 멈춤). 하루 사용량은 매일 오전 9시(한국 시간, UTC 0시)에 초기화됩니다. 5대 리그 · 챔스만 남기면 4~5일입니다.
- **상대 전적**: 경기 상세를 열면 football-data.org `GET /matches/{id}/head2head` 로 두 팀의 최근 맞대결 10경기를 받아 승 · 무 · 패와 골을 이번 경기 홈 / 원정 기준으로 다시 셉니다. 대회 이름은 아는 대회면 한글로 바꿔 보여 줍니다(`FootballSyncService.koreanLeagueName`). 경기마다 12시간(실패 10분) 동안 저장해 두고 씁니다.
  플랜에서 막히면(HTTP 403) 화면에 안내만 나오고 서버 로그에 `football-data.org 오류 (head2head …)` 가 남습니다.
- 토큰이 없으면 경기 · 순위 · 선수 데이터가 비어 있습니다. (예전의 샘플 데이터 기능은 운영에 가짜 데이터 · 공개 비밀번호 계정이 들어갈 수 있어서 없앴고, `V23` 이 남아 있던 샘플 계정을 탈퇴 처리합니다)

</details>

<details>
<summary><b>해외파</b></summary>

football-data.org 무료 플랜에는 MLS · 스코틀랜드 · 일본 리그 등이 없어서, 해외파 목록은 DB(`overseas_player` 테이블)에서 직접 관리합니다.

- 처음 데이터는 `V5__overseas_player.sql` 이 넣습니다. (2026-11-23 기준, 27명)
- 이적이 생기면 해당 선수의 `club` · `league` · `city` · `latitude` · `longitude` 를 수정하면 지도와 목록에 바로 반영됩니다.
- 화면의 "기준일"은 목록에서 가장 최근에 수정된 날짜입니다.

</details>

<details>
<summary><b>이적시장</b></summary>

football-data.org 무료 플랜에는 이적 데이터가 없어서, 확정된 이적은 DB(`transfer` 테이블)에서 직접 관리합니다.

- 처음 데이터는 `V6__transfer.sql` 이 넣습니다. (2026-11-23 기준, 한국 선수 9건 + 2026 여름 · 겨울 주요 이적)
- 새 이적은 `transfer` 테이블에 한 줄을 추가하면 됩니다. 발표일(`transfer_date`)을 보고 여름(6~9월) / 겨울(12~2월) 이적시장으로 자동 분류합니다.
- `fee_million_eur` 는 공개 · 보도된 기본 이적료(백만 유로)이고, 옵션 · 완전 이적 조항은 `fee_note` 에 적습니다.
- `type` 값: `PERMANENT`(완전 이적) · `LOAN`(임대) · `FREE`(자유 이적) · `LOAN_RETURN`(임대 복귀)

</details>

<details>
<summary><b>선수 · 검색</b></summary>

- 토큰이 있으면 서버 시작 3분 뒤, 이후 하루마다 클럽 대회(월드컵 · 유로 제외)별 팀 스쿼드를 받아 `player` 테이블에 저장합니다. (요청 사이 약 7.5초: 요청 간격 6.5초 + 쉬는 시간 1초)
- 헤더 검색은 팀(영문 · 한글 이름)과 선수를 찾습니다. 선수는 스쿼드 · 해외파 · 이적시장에서 함께 찾습니다.
- **한글 · 영문 모두 검색**: 대소문자 · 하이픈 · 띄어쓰기 · 단어 순서를 무시합니다. (예: `minjae kim`, `kimminjae` → 김민재 / `사카` → Bukayo Saka)
  - 해외파는 영문 이름과 다른 표기(예: Baek Seung-ho)를 `overseas_player.name_en`, `name_aliases` 에 둡니다. (`V9`)
  - 외국 선수 한글 이름은 서버 시작 10분 뒤, 이후 6시간마다 Wikidata 에서 300명씩 찾아 `player.korean_name` 에 채웁니다. 같은 이름이 여럿이면 생년월일로 구분하고, 구분이 안 되면 넣지 않습니다. 선수 페이지에서 커리어를 열 때 알게 된 한글 이름도 저장합니다.
- **팀 한글 검색**: football-data.org 는 팀 이름을 영문으로만 줘서, `football/service/TeamKoreanNames.java` 에 12개 대회 팀(5대 리그 · 챔스 단골 · 챔피언십 · 에레디비시 · 프리메이라리가 · 브라질)과 주요 국가대표(약 290팀)의 한글 이름과 별명을 넣어 두었습니다.
  서버가 켜질 때와 경기 동기화 때 `team.search_names` 에 채워서(`V10`) 검색에만 쓰고, 화면에 보이는 팀 이름은 바꾸지 않습니다. 검색되지 않는 팀은 이 파일에 한 줄 추가하면 됩니다.
- **등번호**: 세 군데에서 채우고, 앞쪽이 넣은 번호를 뒤쪽이 덮어쓰지 않습니다(`player.shirt_number_source`): **football-data 스쿼드(FD) > API-Football 스쿼드(AF) > Wikidata(WD)**. football-data 무료 데이터엔 번호가 거의 없어서 주로 API-Football 과 Wikidata 로 채웁니다.
- **API-Football 스쿼드**(`GET /players/squads?team=`, 팀당 1회): 팀의 **지금** 선수단과 등번호라 시즌을 고르지 않아 무료 플랜도 받을 수 있습니다. 받을 팀은 세부 기록에 저장된 팀 로고 주소(`media.api-sports.io/football/teams/33.png`)에서 꺼낸 팀 ID라 팀 목록을 따로 받지 않고, 대표팀 대회(월드컵 · 유로)는 대회마다 번호가 달라서 뺍니다. **세부 기록을 모든 리그 한 번씩 다 받은 뒤부터** 하루마다 다시 받는 세부 기록보다 먼저 받고(약 190팀 = 2~3일), 한 팀은 30일마다 다시 받습니다(`api_football_squad`). 스쿼드 이름은 "M. Salah" 처럼 줄인 경우가 많아서, ① 세부 기록으로 이미 이어진 API 선수 ID ② 같은 팀 안에서 머리글자 + 성(줄이지 않은 이름은 낱말 비교) + 나이(±1)로 **딱 한 명**일 때만 맞춥니다. 사이트 팀은 이어진 선수들이 가장 많이 속한 팀, 없으면 이름이 같은 팀입니다. 무료 플랜에서 스쿼드가 막히면(`plan:` 오류) 스쿼드는 하루 쉽니다. 2024-25 시즌 팀 목록 기준이라 그 뒤 새로 1부에 올라온 팀은 빠지고, 그 팀은 Wikidata 로만 찾습니다.
- **Wikidata**: 사진과 같은 Wikidata 조회에서 함께 받습니다. 선수의 소속팀 기록(P54) 중 **끝나지 않은 기록의 등번호(P1618)**이고, 그 팀 이름이 우리 DB 의 지금 팀과 같을 때만 넣습니다(대표팀 · 예전 팀 번호 제외, 동명이인이나 번호가 갈리면 넣지 않음). 스쿼드 동기화에서 팀이 바뀌면(이적) 예전 번호를 비우고 다시 찾으며, 못 찾은 선수는 30일마다 다시 확인합니다.
  실제 번호를 모르는 선수는 **포지션 대표 번호**를 흐리게 보여 줍니다(`frontend/src/utils/positionNumber.js`, 마우스를 올리면 설명).
  골키퍼 1, 오른쪽 풀백 2, 왼쪽 풀백 3, 센터백 4 · 5, 수비형 미드필더 6, 오른쪽 윙 7, 중앙 미드필더 8, 스트라이커 9, 공격형 미드필더 10, 왼쪽 윙 11.
  선수 페이지와 팀 선수단에 보입니다. 전술판은 기본이 포메이션 자리 번호이고(예: 4-3-3 → 1 · 3 5 4 2 · 10 6 8 · 11 9 7, 교체로 들어온 선수는 나간 선수 자리 번호), 화면 설정의 **실제 등번호**를 켜면 아는 선수는 실제 번호로 보입니다.
- 게시글 검색은 커뮤니티 페이지의 검색창으로 옮겼습니다.
- **선수 기록**: 3시간마다 대회별 득점 순위(상위 100명)를 받아 `player_stat` 에 저장합니다. 무료 플랜은 이 순위에 든 선수의 골 · 도움 · 출전 · 페널티 골만 제공해서, 순위 밖 선수는 기록이 비어 있습니다.
- **요청 간격**: 모든 football-data.org 요청은 `FootballDataClient` 에서 최소 6.5초씩 띄워 보냅니다. (분당 10회 제한, 여러 동기화가 동시에 돌아도 안전)
- 팀 페이지의 감독 · 홈구장 같은 구단 정보는 팀마다 12시간 동안 저장해 두고 씁니다.

</details>

<details>
<summary><b>선수 사진</b></summary>

- [Wikidata](https://www.wikidata.org) 의 사진 항목(P18)에 연결된 **위키미디어 공용** 파일을 씁니다. 키는 필요 없습니다. (football-data.org 는 유료 플랜에도 선수 사진이 없음)
- 서버 시작 12분 뒤, 이후 10분마다 아직 안 찾아본 선수 400명씩 찾아 `player.photo`(파일 이름, `V24`)에 저장합니다. 서버를 껐다 켜도 이어서 찾고, 전체 선수가 한 번 도는 데 서버가 켜진 시간으로 1시간 20분쯤 걸리며, 못 찾은 선수는 30일 · 찾은 선수는 90일 뒤에 다시 확인합니다.
- 다른 사람 사진이 붙지 않도록 **영문 이름 + 생년월일**이 둘 다 맞는 축구 선수 한 명일 때만 넣습니다. 유명 선수 위주라 사진이 없는 선수가 많고, 그때는 지금처럼 포지션 배지만 보입니다.
- **얼굴만 보이게**: 사진을 찾으면 서버가 작은 이미지(500px)를 한 번 받아 **OpenCV 얼굴 인식**(`FaceLocator`, Haar 정면 얼굴 모델 `resources/face/`)으로 얼굴 위치 · 크기를 찾아 `player.photo_face_*`(`V25`)에 비율로 저장합니다(이미지는 저장 안 함). 화면은 그 위치를 중심으로 확대해서 목록에서는 얼굴이, 선수 페이지에서는 머리 · 어깨가 동그라미를 채웁니다. 얼굴을 못 찾은 사진(옆모습 · 아주 작은 얼굴)은 위쪽 가운데 기준으로 자릅니다. 10분마다 150장씩 분석하고, 끄려면 `PLAYER_PHOTO_FACE_DETECT=false`.
- 화면은 원본 대신 위키미디어가 줄여 주는 이미지(목록 250px · 선수 페이지 500px)를 바로 불러옵니다. 검색 · 선수 페이지 · 팀 선수단 · 득점 / 도움 순위에 나오고, 선수 페이지 사진 아래 "사진: 위키미디어 공용"을 누르면 저작자 · 라이선스가 적힌 원본 페이지로 갑니다.
- 해외파 · 이적시장 목록에만 있는 선수(DB `player` 에 없는 선수)는 아직 사진이 없습니다.
- 서버 로그의 `Wikidata 질의 실패: … Read timed out` 경고는 Wikidata 질의 서버(전 세계 공용, 무료)가 30초 안에 답하지 못했다는 뜻입니다(`WikidataClient.SPARQL_TIMEOUT`, 검색 API 는 10초). 붐비는 시간에 가끔 나옵니다.
  - 사진 · 한글 이름 동기화: 그 차례 작업만 멈추고, 그 선수들은 "확인함"으로 기록되지 않아서 다음 차례에 다시 시도합니다. 질의를 가볍게 하려고 한 번에 20명씩 묻고, 질의 사이 1.5초씩 쉽니다(Wikidata 는 IP 마다 1분에 쓸 수 있는 질의 시간이 정해져 있음).
  - 선수 커리어: 화면에 "지금 Wikidata 가 느려서 불러오지 못했어요"와 **다시 시도** 버튼이 나오고(`unavailable: true`), 이 결과는 저장하지 않아서 다시 열면 바로 다시 찾습니다.

</details>

<details>
<summary><b>선수 커리어</b></summary>

- 소속팀 이력 · 팀별 경기 · 골 · 국가대표 경력은 [Wikidata](https://www.wikidata.org)(누구나 편집하는 공개 데이터, CC0)에서 가져옵니다. 별도 키는 필요 없습니다.
- 이름으로 후보를 찾은 뒤 **축구 선수 + 생년월일**(DB 선수) 또는 **한국 국적**(해외파 · 이적시장 선수)으로 한 명을 고릅니다. 후보는 **축구 선수만 검색**(`haswbstatement:P106=Q937857`, 20명)한 결과를 먼저, 일반 이름 검색(10개)을 뒤에 붙입니다. "João Gomes"처럼 흔한 이름은 일반 검색 상위가 동명이인 · 다른 분야 사람으로 차서 진짜 선수가 빠지기 때문입니다.
- 이름으로 못 고르면 **생년월일이 같은 축구 선수** 중 성(마지막 낱말)이 겹치는 한 사람을 찾습니다(악센트 · 하이픈 무시, 여럿이면 두 낱말 이상 겹칠 때만). 표기가 달라 이름 검색에 안 걸리는 선수용입니다. 그래도 없으면 다른 선수를 보여 주지 않도록 "찾지 못함"으로 표시합니다.
- 생년월일로 확인해서 찾은 사람의 Wikidata 번호(Q…)는 `player.wikidata_id` 에 저장하고, 다음부터는 이름 검색 없이 그 번호로 바로 가져옵니다.
- 프로필 · 국적 · 소속팀 이력 질의 3개는 동시에 보냅니다(가상 스레드). Wikidata 가 붐빌 때 차례로 보내면 기다리는 시간이 세 배가 되기 때문입니다.
- 같은 선수는 24시간(못 찾은 경우 1시간) 동안 서버 메모리에 저장해 두고 씁니다. Wikidata 가 응답하지 않아 확인하지 못한 경우(`unavailable`)는 "찾지 못함"과 구분해서 저장하지 않습니다.
- Wikidata 는 사람이 편집하는 데이터라 경기 · 골 기록이 없는 구간이 있고, 최신 이적이 늦게 반영될 수 있습니다.

</details>

<details>
<summary><b>AI 축구 챗봇</b></summary>

- [Google Gemini API](https://aistudio.google.com/) 를 씁니다. AI Studio 에서 무료 키를 받아 `GEMINI_API_KEY`(또는 `config/application.yaml` 의 `app.ai.api-key`)에 넣으면 켜집니다. 키가 없으면 챗봇 창에 "연결 전" 안내만 나옵니다.
- **동작:** 질문 → AI 가 필요한 조회 도구를 고름(예: 선수 검색 → 선수 기록) → 서버가 DB 를 조회해 결과를 돌려줌 → AI 가 그 결과로만 한국어 답변을 씀. 기록을 지어내지 않도록 사실은 반드시 도구 결과로 답하게 지시했습니다.
- 쓸 수 있는 도구(읽기 전용): 팀 · 선수 검색, 팀 정보, 선수 기록, 날짜별 경기(최대 7일), 리그 목록, 순위표, 해외파, 이적, 커리어(Wikidata), 축구 사전.
- **축구 사전 연결:** 용어 · 규칙 · 전술 · 더비 유래 질문은 `lookup_dictionary` 도구로 사이트 사전을 먼저 찾아 그 설명을 바탕으로 답하고, "사전: ○○" 바로가기를 붙입니다.
  답변에 사전에 있는 용어 · 더비 이름이 나오면 점선 밑줄 링크가 되어 누르면 그 항목으로 갑니다(답변마다 처음 한 번만). 사전 카드의 "AI에게 더 묻기"는 챗봇 창을 열고 질문을 바로 보냅니다(`utils/askAi.js`).
- **무료 한도 관리:** 손님은 IP 당 하루 10번, 회원은 하루 50번 (`app.ai.guest-daily-limit`, `member-daily-limit`). AI 쪽 오류로 답을 못 하면 횟수를 돌려줍니다. Gemini 무료 등급 자체의 분당 · 하루 한도는 AI Studio 에서 확인하세요.
- 키는 AI Studio 에서 받으면 `AQ.` 로 시작하는 새 형식(인증 키)이 나옵니다. 예전 `AIza…` 키도 그대로 쓸 수 있습니다.
- 모델 이름은 `app.ai.model`(기본 `gemini-flash-latest`, 추천 `gemini-3.5-flash-lite`). 서버 로그에 "모델을 찾지 못했어요"가 나오면 AI Studio 에 있는 모델 이름으로 바꾸면 됩니다.
- **붐빌 때**: 무료 등급은 사람이 몰리면 503(모델 붐빔) · 429(한도 초과)가 옵니다. 같은 모델로 1.5초 뒤 한 번 더 보내고, 그래도 안 되면 예비 모델
  `app.ai.fallback-models`(기본 `gemini-3.5-flash-lite, gemini-3.6-flash`)로 넘어갑니다. 한 질문 안에서는 처음 답한 모델을 끝까지 씁니다.
- 응답 형식(Content-Type)이 예상과 달라도 글자로 받은 뒤 JSON 으로 읽고, 못 읽으면 받은 내용 앞부분을 로그에 남깁니다.
- ⚠ Gemini 무료 등급은 보낸 내용이 Google 의 서비스 개선에 쓰일 수 있습니다. 개인정보는 보내지 않습니다(질문과 사이트 공개 데이터만 전송).
- 대화는 브라우저 탭에만 저장되고(sessionStorage), 서버는 대화를 저장하지 않습니다.

</details>

<details>
<summary><b>경기 알림</b></summary>

- 서버 푸시(Web Push) 없이, 사이트가 열려 있는 동안 실시간 스코어 연결(`/topic/live`)로 받은 경기 상태를 직전 상태와 비교해 **시작 · 골 · 종료**를 찾고 브라우저 `Notification` 으로 띄웁니다. (`frontend/src/components/MatchNotifier.jsx`)
  킥오프 10분 전 알림은 30초마다 확인합니다. 직전 상태는 알림을 켤 때와 10분마다 내 팀 오늘 · 내일 경기와 알림 받기 한 경기를 불러와 채웁니다.
- 설정 · 알림 받는 경기(최대 30개, 킥오프 이틀 뒤 자동 정리) · 보낸 알림 기록은 브라우저 `localStorage` 에만 저장합니다. 보낸 알림을 기록해 두어서 새로고침하거나 탭을 여러 개 열어도 같은 알림이 두 번 오지 않습니다.
- 경기 정보는 2분마다 동기화되고 무료 데이터는 스코어가 늦게 들어와서, 알림도 실제보다 몇 분 늦을 수 있습니다. 탭을 모두 닫았을 때도 받으려면 배포 후 Web Push(서비스 워커 + VAPID 키)로 바꿔야 합니다.
- 브라우저 알림은 `localhost` 나 https 주소에서만 됩니다. 알림을 막았다면 주소창 왼쪽 아이콘 → 알림 → 허용으로 바꾸세요.

</details>

<details>
<summary><b>토너먼트 대진표 · 역대 우승</b></summary>

- **대진표**(`frontend/src/utils/bracket.js`): `/api/leagues/{id}/tournament` 의 라운드별 경기를 두 팀 기준으로 묶어 맞대결 하나로 만들고(1 · 2차전 합계, 합계가 같으면 마지막 경기 승부차기로 승자), 결승에서 거꾸로 따라가며 다음 라운드에서 만나는 경기끼리 붙도록 정렬합니다.
  각 라운드의 앞 절반은 왼쪽, 뒤 절반은 오른쪽에 놓아 가운데 결승에서 만나게 하고, 경기 수가 딱 절반으로 줄어드는 라운드끼리만 연결선을 그립니다(챔스 플레이오프 → 16강처럼 수가 같으면 선 없이 같은 줄에 정렬).
  대진표를 볼 때는 페이지가 본문 폭을 넘어 최대 1680px 까지 넓어지고, 좁은 화면에서는 가로로 스크롤됩니다.
  **지난 대회**(`frontend/src/utils/pastTournaments.js`, 출처 FBref · Wikipedia · UEFA): 월드컵 2022 · 2018, 유로 2024 · 2020 · 2016 의 조별리그와 결선, 챔스 2025-26 · 2024-25 의 리그 페이즈 최종 순위(36팀, 개별 경기 결과는 없음)와 플레이오프 ~ 결승(1 · 2차전 합계 · 연장 · 승부차기)을 적어 두고, 조별리그 · 토너먼트 탭 아래 **연도** 칩(`?year=2022`)으로 고릅니다. 다른 대회를 추가할 때는 이 파일의 `PAST` 에 한 덩어리만 넣으면 됩니다. 챔스 클럽 엠블럼은 역대 우승처럼 영문 이름으로 `/api/teams/logos` 에서 찾습니다(DB 에 없는 팀은 이름 약자 원).
  이번 대회(시즌) 경기가 아직 없으면(예: 유로 2028 · 2030 월드컵 전) 지난 대회로 바꿔 보여 주지 않고 조별리그 · 토너먼트 탭에 "아직 진행되기 전" 안내를 띄웁니다(지난 대회는 연도 · 시즌 버튼으로).
- **역대 우승**(`frontend/src/utils/championsHistory.js`): football-data.org 무료 플랜에는 옛 대회 기록이 없어서, 지난 결승 결과(월드컵 1930~2026 · 유로 1960~2024 · 챔스 1955-56~2025-26)를 이 파일에 직접 적어 두었습니다.
  기록에 없는 시즌의 결승이 끝나면 대진표 결과로 한 줄이 자동으로 더해집니다(챔스는 football-data 시즌 번호 + 1 = 결승 연도). 서독 우승은 독일 횟수에 합칩니다. 소련 · 유고슬라비아는 국기 이미지가 없어 이름 약자 원으로 표시합니다.
  월드컵 · 유로는 국기(flagcdn.com), 챔스 클럽은 기록에 적은 영문 이름으로 `/api/teams/logos` 를 불러 DB 팀 엠블럼을 씁니다(이름 비교는 팀 검색과 같은 `TeamKoreanNames.key`, DB 에 없는 옛 우승 팀은 이름 약자 원). 다른 대회를 추가할 때는 이 파일에 기록만 넣으면 탭이 생깁니다.

</details>

<details>
<summary><b>경기 라인업</b></summary>

- football-data.org 경기 상세(`GET /matches/{id}`)의 `lineup` · `bench` · `formation` 은 **Deep Data 플랜(유료)** 부터 채워집니다. 그래서 `football.api.lineups`(환경변수 `FOOTBALL_API_LINEUPS`, 기본 `false`)가 꺼져 있으면 외부 요청 없이 "준비 중" 만 보여 줍니다.
- 켜면 경기마다 서버 메모리에 저장해 두고 씁니다: 끝난 경기 7일, 진행 중 5분, 경기 전 · 아직 발표 전 15분, 실패 10분(500개가 넘으면 만료된 것부터 정리). 403(플랜에서 막힘) · 429(요청 초과)는 이유를 화면에 보여 줍니다.
- 세부 포지션(`Centre-Back`, `Left Winger` …)으로 골키퍼 · 수비 · 미드필더 · 공격 줄을 정하고, 포메이션 숫자(예: `4-2-3-1`)대로 그라운드에 놓습니다(`utils/matchLineup.js`). 숫자 합이 선수 수와 안 맞으면 포지션별로 묶습니다.

</details>

<details>
<summary><b>해외 매체 뉴스 (AI 번역)</b></summary>

- 주제별 RSS(`news/GlobalNewsTopic.java`: BBC Sport 축구 · 프리미어리그 · 챔피언스리그 · 유럽 축구 · 가십, ESPN, 가디언)를 동시에 읽어 같은 기사(추적용 주소 뒷부분 · 같은 제목)를 합치고 최신순 40개를 10분 동안 저장해 둡니다. 피드 하나가 실패해도 나머지는 보여 줍니다.
- 외부 XML 은 DOCTYPE · 외부 엔티티를 막고, 피드 하나에 2MB 까지만 읽습니다(XXE · 너무 큰 응답 방지, `RssClient`).
- **번역**(`NewsTranslator`): 챗봇과 같은 Gemini 키로 제목 · 요약을 20개씩 묶어 백그라운드에서 번역합니다. 화면은 먼저 원문을 보여 주고 `translating: true` 인 동안 4초마다 다시 물어 한국어로 바꿉니다.
  번역은 기사 주소별로 최대 2,000개 저장해서 같은 기사는 다시 번역하지 않고, 실패하면(사용량 초과 · 모델 이름 오류 등) 5분 동안 원문으로 보여 줍니다. 서버 로그의 `해외 기사 번역 실패` 줄에 이유가 남습니다.
- RSS 는 매체가 공개한 제목 · 요약 · 링크만 쓰고, 매체 이름 · 원문 링크 · "AI 번역" 표시를 함께 보여 줍니다(본문은 가져오지 않음).

</details>

<details>
<summary><b>실시간 스코어 작은 창</b></summary>

- 띄운 경기 id · 위치 · 접힘 상태는 브라우저 `localStorage`(`fc1878.miniScore`)에 저장해서 새로고침 · 다른 탭에서도 이어집니다(`utils/miniScore.js`). 경기 정보는 실시간 스코어(`/topic/live`)로 바뀌고, 연결이 끊겨도 1분마다 다시 불러옵니다.
- **항상 위 창**: 크롬 · 엣지 116+ 의 Document Picture-in-Picture 로 작은 창을 열고, 지금 페이지 스타일을 복사한 뒤 React portal 로 그 창에 그립니다. 사용자가 버튼을 눌러야 열리고, FC1878 탭을 닫으면 함께 닫힙니다. 파이어폭스 · 사파리 · 모바일은 ⧉ 버튼이 보이지 않습니다.

</details>

<details>
<summary><b>팀빌더</b></summary>

- 라인업은 서버에 저장하지 않습니다. 지금 만드는 라인업과 저장 목록(최대 20개)은 이 브라우저(localStorage)에 남고, **공유 링크**에는 포메이션 · 이름 · 선수 id 가 들어 있어서(`/teambuilder?f=4-3-3&t=…&p=12,34,,~이름`) 받은 사람이 열면 서버에서 선수 카드를 다시 불러옵니다(로그인 필요 없음). 직접 입력한 이름은 `~이름` 으로 들어갑니다.
- **인기 선수**: 그 포지션에서 골 + 도움이 많은 순 → 출전이 많은 순 → 사진이 있는 선수 먼저. 골키퍼 · 수비수는 무료 데이터에 기록이 거의 없어서 사진이 있는 유명 선수가 앞에 옵니다.
- **팀 선수단으로 채우기**: 그 팀 선수를 포지션 순 → 많이 뛴 순으로 받아 포메이션 자리에 맞게 11명을 고릅니다. 무료 데이터에는 실제 선발 명단이 없어서 최근 선발과 다를 수 있습니다.
- **이미지로 저장**: 브라우저에서 캔버스로 1080×1350 PNG 를 그립니다. 다른 사이트(위키미디어) 사진을 캔버스에 그리면 저장이 막혀서, 사진은 `/api/lineup/photo/{id}` 로 우리 서버를 거쳐 받습니다(최근 200장은 서버 메모리에 보관).

</details>

<details>
<summary><b>전술판</b></summary>

- 경기를 고르면 두 팀이 올라오고, 각 팀 스쿼드를 football-data.org 에서 받아와 **포지션별로 11명을 자동 배치**합니다.
  무료 플랜에서는 실제 선발 라인업을 받을 수 없어서, 실제 선발과 다를 수 있습니다. (벤치에서 교체 가능)
- 스쿼드는 분당 요청 제한 때문에 팀마다 12시간 동안 서버 메모리에 저장해 두고 씁니다.
- API 키가 없으면 번호만 있는 선수로 표시되고, 이름은 직접 입력할 수 있습니다.
- 화면 왼쪽 패널에서 팀 설정 · 선수 교체를 하고, 팀은 이름(영문 · 한글 · 별명)으로 검색해서 고릅니다. (↑↓ · Enter 로도 선택)
- 판은 브라우저(localStorage)에 자동 저장되고, `이미지로 저장` 을 누르면 팀 이름 · 포메이션이 들어간 PNG 로 받을 수 있습니다.
- **저장 · 공유**(로그인): `저장` 하면 판 전체(JSON)가 `tactic_board` 테이블(`V22`)에 저장되고 10자리 공유 코드가 생깁니다. 회원당 30개, 판 하나 최대 200,000자.
  `공유 링크` 로 복사한 `/tactics/{코드}` 는 로그인 없이 읽기 전용으로 열리고, `내 전술판으로 가져오기` 로 복사해 고칠 수 있습니다. 내 판을 고쳐 다시 저장하면 같은 링크에도 반영됩니다.
- **전술 게시판에 올리기**: 판을 저장하고 PNG 를 올린 뒤, 카테고리 "전술" · 제목 · 대표 이미지 · 전술판이 채워진 글쓰기로 넘어갑니다. 글 상세에는 전술판이 그대로 보이고, 전술판을 지우면 "삭제했어요" 안내가 나옵니다.
- 단축키: `Ctrl+Z` 실행 취소, `Ctrl+Shift+Z` / `Ctrl+Y` 다시 실행, `Esc` 선택 해제

</details>

<details>
<summary><b>축구 사전</b></summary>

- 내용은 `frontend/src/data/dictionary.json` 한 파일에 있습니다. 화면은 이 파일을 바로 읽고, AI 챗봇(서버)은 Gradle 이 빌드할 때
  `build.gradle` 의 `processResources` 로 복사한 `classpath:dictionary/dictionary.json` 을 읽습니다. 그래서 내용을 고치면 화면 · 챗봇에 함께 반영됩니다(서버는 다시 시작).
- 용어는 `terms`, 더비는 `derbies` 배열에 객체 하나를 추가하면 바로 나옵니다. 형식은 `dictionary.js` 맨 위 주석에 있습니다. 더비의 `teams.en` 에 football-data 팀 이름(예: `Man United`)을 적으면 팀 엠블럼 · 팀 페이지가 연결되고, 두 팀이 맞붙는 경기 상세에 더비 배지가 뜹니다.
- 주소로 바로 열 수 있습니다: `/dictionary?tab=derbies#roses`(로즈 더비 펼침), `/dictionary?q=오프사이드`

</details>

<details>
<summary><b>관리자</b></summary>

- **첫 관리자 만들기**: 그 이메일로 먼저 가입한 뒤 환경변수 `ADMIN_EMAILS`(또는 `config/application.yaml` 의 `app.admin.emails`)에 이메일을 넣고 서버를 다시 켜면 관리자가 됩니다. (쉼표로 여러 명)
  그다음부터는 관리자 화면의 **회원** 탭에서 다른 회원을 관리자로 지정 · 해제할 수 있습니다. 내 권한은 직접 바꿀 수 없어서 관리자가 모두 사라지는 일은 없습니다.
  DB 에서 바로 바꾸려면 `UPDATE member SET role = 'ADMIN' WHERE email = '내이메일';`
- 권한은 로그인 토큰에 들어 있어서, 관리자가 된 회원은 **새로고침**(또는 다시 로그인)하면 헤더에 "관리자" 버튼이 생깁니다. 서버는 관리자 API 를 부를 때마다 DB 권한을 다시 확인해서, 권한을 해제하면 토큰이 남아 있어도 바로 막힙니다.
- **신고 처리**: 글마다 관리자가 마지막으로 확인했을 때의 신고 수(`post.report_reviewed_count`, `V21`)를 저장합니다. 신고 수가 이보다 크면 "처리 대기"이고, 자동 가림은 이 뒤로 새로 들어온 신고 수로 판단합니다.
  - **문제없음(가림 해제)**: 가림을 풀고 지금까지 신고는 처리한 것으로. 새 신고가 `app.community.blind-report-count`(기본 5)건 다시 쌓여야 또 가려집니다.
  - **가리기**: 신고 수와 상관없이 바로 가림. **삭제**: 글쓴이가 지운 것과 같이 사라짐 (DB 에는 남음).
  - 신고 기록(누가 · 왜)은 지우지 않아서, 같은 회원이 같은 글을 다시 신고할 수는 없습니다.
- **이용 정지**: 회원 탭의 "이용 정지" → 기간(1 · 3 · 7 · 30일 · 영구)과 사유를 고르면 바로 모든 기기에서 로그아웃됩니다 (`V30`).
  - 정지 중에는 이메일 · 소셜 로그인과 자동 로그인 연장이 모두 막히고, 로그인하려고 하면 사유와 기한이 보입니다. 비밀번호가 맞을 때만 알려 줘서 남이 정지 여부를 알아낼 수 없습니다.
  - 정지 전에 받아 둔 로그인 토큰(최대 30분)은 Redis 표시(`auth:suspended:{id}`)로 막고, 화면에는 "로그아웃됐어요" 안내가 뜹니다.
  - 기한이 지나면 저절로 풀리고, "정지 해제"로 바로 풀 수도 있습니다. 나 자신과 관리자는 정지할 수 없어서(관리자는 먼저 일반으로) 관리자가 모두 막히는 일은 없습니다.

</details>

<details>
<summary><b>이메일 인증 · 비밀번호 재설정</b></summary>

- 가입하면 인증 메일을 보내고, 링크(`/verify-email?token=…`, 24시간)를 누르면 인증 완료. 인증 전에는 화면 위에 안내 띠와 "다시 보내기" 버튼이 보이고 글 · 댓글을 쓸 수 없습니다 (`REQUIRE_EMAIL_VERIFIED=false` 로 끌 수 있음).
- 소셜 가입 회원과 이 기능이 생기기 전에 가입한 회원(`V29`)은 인증된 것으로 봅니다.
- 로그인 화면의 **비밀번호를 잊으셨나요?** → 이메일 입력 → 재설정 링크(`/reset-password?token=…`, 30분). 가입 여부와 상관없이 같은 안내가 나와서 이메일로 가입 여부를 알아낼 수 없고, 바꾸면 모든 기기에서 로그아웃됩니다.
- 링크 토큰은 32바이트 무작위 값이고 DB 에는 SHA-256 해시만 저장, 한 번만 쓸 수 있고 새 링크를 보내면 예전 링크는 무효입니다. 같은 계정은 60초에 한 번, 같은 IP 는 한 시간에 20번까지 보냅니다.
- 메일 서버: `config/application.yaml` 의 `spring.mail.host · username · password` (예시는 `config-example`). Gmail 은 2단계 인증을 켠 뒤 **앱 비밀번호**(16자)를 넣습니다. 설정이 없으면 메일 대신 서버 로그에 `link=http://localhost:5173/...` 가 찍혀서 로컬에서는 그 주소로 확인할 수 있습니다.

</details>

<details>
<summary><b>소셜 로그인</b></summary>

- 키 발급 · 설정 방법은 `docs/SOCIAL_LOGIN.md` 에 있습니다. 로컬에서 등록할 돌아오는 주소는 `http://localhost:5173/login/oauth2/code/{google|kakao}` 입니다.
- 프론트(5173)를 거쳐 로그인하기 때문에 `frontend/vite.config.js` 에서 로그인 경로(`/oauth2`, `/login/oauth2`)는 `changeOrigin: false` 로 둡니다.
  이걸 빼면 백엔드가 주소를 8080 으로 알아서 카카오 KOE006 · 구글 redirect_uri_mismatch 가 납니다.

</details>

<br/>

<a id="convention"></a>

## 📝 커밋 컨벤션

| 타입 | 설명 |
|---|---|
| `feat` | 새로운 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 기능 변화 없는 구조 개선 |
| `docs` | 문서 수정 |
| `test` | 테스트 코드 추가 · 수정 |
| `chore` | 빌드 · 설정 등 기타 변경 |

```text
예) feat: 회원가입 API 추가
```

<br/>

<a id="roadmap"></a>

## 🗺️ 로드맵

### 앞으로 할 일

- [ ] 경기 알림을 탭을 닫아도 받기 (Web Push, 배포 후)
- [ ] 관리자: 해외파 · 이적 데이터 관리
- [ ] 유로파리그 · FA컵 등 컵 대회 (football-data.org 유료 플랜 필요)
- [ ] 라인업 데이터 (football-data.org Deep Data 유료 플랜) · 선수별 경기 평점
- [ ] API-Football 로 경기 라인업 · 이벤트 · 경기 통계(점유율 · 슈팅)
- [ ] Docker 이미지 빌드 및 AWS 배포
- [ ] CD(테스트 통과 → 자동 배포) 및 보안 점검 (OWASP ZAP)
- [ ] 주기 작업 전용 스케줄러 (지금은 웹소켓 스케줄러를 같이 써서 `spring.task.scheduling.pool.size` 가 안 먹음)
- [ ] 외부 API 연결 실패 로그를 한 줄로 · 유로 비시즌 순위표 404 경고 낮추기
- [ ] 모바일 상단 메뉴: 지금 메뉴 자동으로 보이기 · 더 있다는 표시
- [ ] 순위 카드 · 홈 득점 TOP 5 키보드로 열기, 삭제 확인 창을 사이트 대화상자로
- [ ] 포인트 쓸 곳 늘리기: 미니게임(오늘의 선수 맞히기 · 스탯 하이로우) · 포인트 내역 화면
- [ ] 지난 시즌(2024-25) 세부 기록은 바뀌지 않으니 하루마다 다시 받지 않기 (지금은 `refresh-hours: 24`)

<details>
<summary><b>완료한 일 (56개)</b></summary>

- [x] Spring Boot 프로젝트 뼈대 생성
- [x] GitHub 저장소 연결
- [x] 패키지 구조 설계 (domain / controller / service / repository)
- [x] 회원가입 · 로그인 (Spring Security + JWT)
- [x] 팀 · 경기 · 게시판 도메인 설계
- [x] React 프론트엔드 연동
- [x] 실제 경기 · 순위 데이터 연동 (football-data.org)
- [x] 로그인 상태 유지 · 소셜 로그인 · 로그인 시도 제한 · 비밀번호 규칙
- [x] 해외파 선수 세계 지도
- [x] 이적시장 (확정 이적 · 필터 · 검색)
- [x] 전술판 (포메이션 · 드래그 · 그리기 · 교체 · 이미지 저장)
- [x] 다크 테마 · 영역별 색 구분 · 상단 메뉴 마우스 반응
- [x] 해외축구 뉴스 (네이버 뉴스 검색)
- [x] 팀 · 선수 페이지, 선수 커리어 (Wikidata)
- [x] 한글 · 영문 검색 (선수 한글 이름, 팀 한글 이름 · 별명)
- [x] AI 축구 챗봇 (Gemini)
- [x] 키 유출 방지 (커밋 전 검사 · GitHub Actions gitleaks)
- [x] 최근 5경기 승무패 (경기일정 · 순위 · 경기 상세)
- [x] 축구 사전 (용어 · 더비 유래)
- [x] 상대 전적 (최근 맞대결 10경기)
- [x] 좋아하는 팀 맞춤 홈
- [x] 득점 · 도움 순위
- [x] 통계 (팀 득점 · 실점 · 무실점 · 홈/원정, 포지션별 공격포인트) — 순위 화면의 "통계" 탭
- [x] 경기 상세 두 팀 순위 비교
- [x] 팬 평점 (선수 평점 · MOM · 재미도)
- [x] AI 경기 리뷰 (팬 평점 기반)
- [x] 승부예측 확장 (스코어 예측 · 보너스 · 연속 적중 · 내 예측 기록 · 주간 / 월간 랭킹)
- [x] 경기 알림 (브라우저 알림: 내 팀 · 알림 받기 한 경기의 킥오프 전 · 시작 · 골 · 종료)
- [x] 비밀번호 재설정 (이메일) · 이메일 인증
- [x] 관리자 페이지 (대시보드 · 신고 처리 · 회원 권한)
- [x] 관리자: 회원 이용 정지 (기간 · 영구 · 사유)
- [x] 팀빌더 (베스트 11 · 인기 선수 · 팀 불러오기 · 공유 링크 · 이미지 저장)
- [x] 선수 사진 (Wikidata · 얼굴 인식으로 얼굴 중심 자르기) · 실제 등번호
- [x] 실시간 순위표 (진행 중 스코어 · 예상 순위)
- [x] 코드 전체 한국어 주석
- [x] football-data.org 무료 대회 12개 전부 (챔피언십 · 에레디비시 · 프리메이라리가 · 브라질 · 월드컵 · 유로), 조별 순위표
- [x] 월드컵 · 유로 · 챔스 조별리그(리그 페이즈) / 토너먼트 나눠 보기
- [x] 홈 개편 (왼쪽 리그 메뉴 · 가운데 경기 일정 · 작은 승부예측 카드) · 전체 리그 화면
- [x] 토너먼트 가로형 대진표 (연결선 · 1 · 2차전 합계 · 우승 팀)
- [x] 월드컵 · 유로 · 챔피언스리그 역대 우승 (우승 횟수 · 결승 기록, 클럽 엠블럼), 월드컵(2022 · 2018) · 유로(2024 · 2020 · 2016) · 챔스(2025-26 · 2024-25) 지난 대회를 연도별로 (조별리그 / 리그 페이즈 · 대진표)
- [x] 해외 매체 뉴스 (BBC · ESPN · 가디언 RSS + AI 번역) · 홈 뉴스 카드
- [x] 실시간 스코어 작은 창 (다른 화면 · 항상 위 창)
- [x] 홈 자동 슬라이드 배너 · 방패 엠블럼 로고 · 고정 헤더
- [x] Wikidata 시간 초과 줄이기 (대기 30초 · 커리어 질의 동시 전송 · 20명 단위 · 실패는 저장 안 함 · 다시 시도 버튼)
- [x] 경기 상세 라인업 화면 (포메이션 그라운드 · 교체 명단, 설정으로 켜기)
- [x] Swagger(springdoc-openapi) API 문서화 · 핵심 로직 단위 테스트
- [x] 게시글 강화 (좋아요 · 인기글 · 신고 · 이미지 첨부 · 팀/선수 태그)
- [x] 전술판 저장 · 공유 링크 · 전술 게시판에 올리기
- [x] CI: push · PR 마다 테스트 · 빌드 자동 실행 (GitHub Actions)
- [x] 통계: 선수 세부 기록 (API-Football 무료 플랜 2024-25 시즌: 평점 · 태클 · 가로채기 · 블록 · 경합 · 드리블 · 키패스 · 유효 슈팅 · 선방 · 경고, 팀 단위로 나눠 받기)
- [x] 득점 · 도움 · 세부 기록 순위에서 선수를 누르면 선수 정보 화면으로
- [x] Wikidata 커리어 찾기 정확도 (축구 선수만 검색 · 생년월일로 다시 찾기 · 찾은 번호 저장)
- [x] 화면 이동 시 맨 위부터 · 화면마다 브라우저 탭 제목 · 없는 주소 안내 화면
- [x] API-Football 연결 실패 때 하루 한도 · 대회를 쉬지 않고 다음 차례에 이어 받기
- [x] 지금 등번호를 API-Football 스쿼드로 (무료 플랜, 세부 기록 다음 순서 · 30일마다)
- [x] 뱃지 상점: 승부예측 포인트로 뱃지를 사서 닉네임 옆에 달기 (랭킹 포인트는 그대로)

</details>

<br/>

## 👤 Author

**Eojin Kim** · [@Eojinn](https://github.com/Eojinn)
