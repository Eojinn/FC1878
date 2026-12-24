<!-- ═══════════════════════  BOOT SEQUENCE  ═══════════════════════ -->
<div align="center">

<img src="https://capsule-render.vercel.app/api?type=venom&height=220&color=0:000000,50:3b0000,100:8b0000&text=EOJIN%20KIM&fontSize=72&fontColor=e0e0e0&fontAlign=50&fontAlignY=45&stroke=8b0000&strokeWidth=2&desc=S%20U%20R%20V%20I%20V%20A%20L%20%20%20L%20O%20G&descSize=18&descAlignY=72&animation=fadeIn" width="100%"/>

<img src="https://readme-typing-svg.demolab.com?font=Special+Elite&size=20&duration=3500&pause=900&color=B30000&center=true&vCenter=true&width=620&lines=%3E+LOADING+SUBJECT+DATA...;%3E+SUBJECT%3A+EOJIN+KIM+%E2%80%94+STATUS%3A+ALIVE;%3E+AWARD+FOUND%3A+SK+SHIELDUS+ROOKIES+%E2%80%94+GRAND+PRIZE;%3E+RESEARCH+FILE%3A+AES+%2F+RSA+%2F+HYBRID+DB+ENCRYPTION;%3E+MISSION+LOG%3A+FC1878+IN+PROGRESS" alt="boot sequence"/>

<br/>

![Status](https://img.shields.io/badge/CONDITION-FINE-2e7d32?style=for-the-badge&labelColor=0d0d0d)
![Ink](https://img.shields.io/badge/INK%20RIBBON-%C3%973-8b0000?style=for-the-badge&labelColor=0d0d0d)
![Views](https://komarev.com/ghpvc/?username=Eojinn&label=SURVIVORS%20ENCOUNTERED&color=8b0000&style=for-the-badge&labelColor=0d0d0d)

<br/>

**Spring Boot 기반 백엔드 개발자 · 보안을 먼저 생각하는 DevSecOps 지향**<br/>
<sub>SK쉴더스 Rookies 개발 5기 🏆 대상 · 융합보안논문지 논문 게재(주저자) · 실시간 축구 플랫폼 FC1878 개발 중</sub>

</div>

---

<!-- ═══════════════════════  FILE 001  ═══════════════════════ -->
## 📁 FILE 001 — PERSONNEL RECORD

```text
┌──────────────────────────────────────────────────────────┐
│  CLASSIFIED ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  LEVEL 3     │
├──────────────────────────────────────────────────────────┤
│  NAME .......... Eojin Kim                               │
│  CLASS ......... Backend Developer                       │
│                  Full-Stack Developer                    │
│                  DevSecOps Operative                     │
│  LOCATION ...... Seoul, Republic of Korea                │
│  EDUCATION ..... Univ. of Suwon, Information Security    │
│  DECORATION .... SK Shieldus Rookies Dev 5th             │
│                  ★ GRAND PRIZE ★                         │
│  PUBLICATION ... KCSA Journal Vol.25 No.4 (2025)         │
│                  DB Encryption: AES / RSA / Hybrid       │
│  STATUS ........ STILL ALIVE. STILL CODING.              │
└──────────────────────────────────────────────────────────┘
```

> *"The night I first ran `git push --force`, I knew there was no turning back..."*
> — recovered diary page, author unknown

---

<!-- ═══════════════════════  FILE 002  ═══════════════════════ -->
## 🩸 FILE 002 — ACTIVE MISSIONS

```diff
- [MISSION 01]  🧟 Legacy Code Containment
-               Old projects have mutated. Refactoring them back
-               into a stable, maintainable form.
-               STATUS ........ IN PROGRESS

- [MISSION 02]  ⚽ Operation: Pitch  →  FC1878 (see FILE 003)
-               Building an all-in-one football (soccer) platform
-               from the ground up.
-               STATUS ........ IN PROGRESS

+ [MISSION 03]  🐧 Linux Master Lv.1 Certification (리눅스마스터 1급)
+               Training in the depths of the terminal.
+               Root access is the only way out.
+               STATUS ........ PREPARING

+ [MISSION 04]  📝 Engineer Information Processing (정보처리기사)
+               Written exam cleared. One gate left: the practical.
+               STATUS ........ WRITTEN PASSED · PRACTICAL IN PROGRESS
```

> *"Every endpoint is a locked door. Every pipeline needs a key.*
> *Every dependency... might be infected."*
> — DevSecOps field notes

---

<!-- ═══════════════════════  FILE 003  ═══════════════════════ -->
## 📼 FILE 003 — MISSION REPORT : OPERATION PITCH

```text
┌─ MISSION REPORT ── OPERATION: PITCH ── CODENAME FC1878 ──────────────┐
│  OBJECTIVE ..... All-in-one football platform for fans               │
│                  fixtures · live scores · standings · predictions    │
│                  community · tactics board · team builder            │
│                  team & player stats · AI chatbot · admin console    │
│  ARSENAL ....... Java 21 · Spring Boot 4 · Spring Security · JPA     │
│                  MySQL · Flyway · Redis · WebSocket (STOMP)          │
│                  React 19 · Vite · Docker Compose · GitHub Actions   │
│  INTEL ......... football-data.org · Wikidata · Naver News · Gemini  │
│                  API-Football · BBC / ESPN / Guardian RSS            │
│  STATUS ........ IN PROGRESS                                         │
└──────────────────────────────────────────────────────────────────────┘
```

| 🔎 EVIDENCE | 내용 |
|---|---|
| **실시간** | 2분 주기 동기화 → 바뀐 경기만 WebSocket(STOMP)으로 푸시. 경기일정 · 경기 상세 · **실시간 예상 순위표** · 브라우저 경기 알림이 새로고침 없이 갱신 |
| **인증 · 보안** | JWT + 리프레시 토큰 회전(Redis, 해시 저장 · HttpOnly 쿠키), 구글 · 카카오 · 애플 소셜 로그인, 이메일 인증 · 비밀번호 재설정(해시 · 1회용 토큰), 로그인 시도 제한, 비밀번호 정책, 관리자 권한 매 요청 DB 재확인 · 이용 정지 즉시 반영 |
| **데이터** | 테이블 24개를 Flyway 마이그레이션(V1~V31)으로 관리, 외부 데이터 6곳 연동(football-data.org · API-Football · Wikidata · 네이버 · 해외 RSS · Gemini), 무료 플랜 한도(분당 10회 · 하루 100회)를 서버에서 지키는 요청 간격 · Redis 하루 사용량 카운터 |
| **기능** | 월드컵 · 유로 · 챔스 조별리그 / 토너먼트 대진표 · 지난 대회 기록, 순위 화면 통계(팀 기록 · 포지션별 공격포인트 · 평점 · 태클 · 선방 같은 세부 기록), 승부예측 자동 정산(스코어 · 소수 의견 · 연속 적중 보너스) · 주간 / 월간 랭킹, 팬 평점과 Gemini AI 경기 리뷰, DB 를 직접 조회하는 AI 챗봇(함수 호출), 전술판 · 팀빌더(공유 링크 · PNG 저장), 신고 · 관리자 페이지 |
| **선수 사진** | Wikidata 사진 + **OpenCV 얼굴 인식**으로 얼굴 중심 자르기, 라이선스가 분명한 출처만 사용 |
| **품질** | 테스트 클래스 36개(JUnit 5 · Mockito · Testcontainers), push 마다 CI(테스트 · 프론트 빌드), Swagger 문서, 전 코드 한국어 주석, README 에 아키텍처 · ER 다이어그램 |

<div align="center">

<a href="https://github.com/Eojinn/FC1878"><img src="https://img.shields.io/badge/OPEN%20MISSION%20FILE-FC1878-8b0000?style=for-the-badge&logo=github&logoColor=e0e0e0&labelColor=0d0d0d"/></a>
<a href="https://github.com/Eojinn/FC1878#architecture"><img src="https://img.shields.io/badge/BLUEPRINT-ARCHITECTURE-3b0000?style=for-the-badge&labelColor=0d0d0d"/></a>
<!-- 배포하면 데모 버튼 추가:
<a href="https://데모주소"><img src="https://img.shields.io/badge/ENTER%20THE%20FACILITY-LIVE%20DEMO-b30000?style=for-the-badge&labelColor=0d0d0d"/></a>
-->

</div>

---

<!-- ═══════════════════════  FILE 004  ═══════════════════════ -->
## 🎖️ FILE 004 — TRAINING RECORD : SK SHIELDUS ROOKIES

```text
┌─ TRAINING RECORD ── SK SHIELDUS ROOKIES ── DEV 5TH ──────────────────┐
│  PERIOD ........ 2026.02 - 2026.07 (by project commits)              │
│  MISSIONS ...... 3 mini projects + 1 final project (2 systems)       │
│  FINAL ......... ARGUS  web/API vulnerability scanner                │
│                  ONDE   travel platform, the scan target             │
│  MY ROLE ....... auth, my page, booking domain, scan module 2-1,     │
│                  backend EC2 (Terraform)                             │
│  RESULT ........ GRAND PRIZE (ARGUS + ONDE) 2026.07.30               │
│  STATUS ........ CLEARED                                             │
└──────────────────────────────────────────────────────────────────────┘
```

| MISSION | 프로젝트 | 맡은 부분 | 기술 |
|---|---|---|---|
| **FINAL** 🏆<br/>2026.07 | **[ARGUS](https://github.com/Hyeonseok93/SK-Rookies5-FINAL_ARGUS)** — 웹 · API 취약점 자동 진단 플랫폼 (7명) | 악성 파일 업로드 진단 모듈, 증적 캡처 · 결과서, 백엔드 EC2 | Python · FastAPI · OWASP ZAP · Playwright · Terraform |
| **FINAL** 🏆<br/>2026.05 ~ 06 | **[ONDE](https://github.com/Hyeonseok93/SK-Rookies5-FINAL_ONDE)** — ARGUS 의 진단 대상이 된 여행 예약 플랫폼 (7명) | 숙소 · 렌터카 검색 / 예약 API, 판매자 숙소 등록, 인원 추가요금 | Java 17 · Spring Boot · JPA · Flyway · React |
| **MINI 3**<br/>2026.05 | **[MACTA](https://github.com/Hyeonseok93/SK-Rookies5-MINI3_MACTA)** — 실시간 경매 플랫폼 (6명) | 회원 · JWT 인증, 마이페이지, 찜하기, 보안 보완, 마감 스케줄러 | Java 17 · Spring Boot · Spring Security · AWS S3 |
| **MINI 2**<br/>2026.03 ~ 04 | **[FULL COUNT](https://github.com/Eojinn/FullCount_Re)** — 야구 팬 커뮤니티 · 티켓 양도 플랫폼 (5명) | 마이페이지, 직관 기록 캘린더, 크루 · 메이트 모집 | Java 17 · Spring Boot · JPA · React |
| **MINI 1**<br/>2026.02 | **[주식 흐름 분석](https://github.com/Eojinn/1team_mini_PJT)** — 네이버 주식 데이터 수집 · 분석 | 팀 참여 | Python · 웹 스크래핑 |

<!-- MINI 1 은 커밋 기록에 내 작업이 없어 "팀 참여"로만 적음. 맡은 부분이 있으면 바꾸기 -->

<details>
<summary><b>🎯 FINAL — ARGUS : 악성 파일 업로드 진단 모듈 (KISA 가이드라인 2-1)</b></summary>

- **대상 찾기** 수집된 API 목록에서 파일 업로드 엔드포인트를 자동으로 골라내고, 계정별 로그인 상태로 나눠 진단
- **우회 시도** 위험 확장자 17종 × 우회 기법 8가지(MIME 위장 · 매직 바이트 · 이중 확장자 · 널 바이트 · 대소문자 등). 확장자 목록은 YAML 로 분리해 코드 수정 없이 추가
- **오탐 줄이기** 정상 이미지를 먼저 올려 보고, 이것부터 거부되면 취약점이 아닌 "오탐 후보"로 따로 표시
- **경로 노출 점검** 업로드 응답에 서버 내부 경로 · 사설 IP · 스택 트레이스가 섞여 나오는지 검사
- **증적 · 결과서** Playwright 로 요청 / 응답 증거 화면을 캡처하고, 탐지 기법 → 결과 → 대응방안 순서의 PDF 결과서로 내려받기
- **인프라** 백엔드 EC2 를 Terraform 으로 구성 — 프라이빗 서브넷, SSM 전용 접속(퍼블릭 IP 없음), IMDSv2 강제, 데이터 볼륨 자동 포맷 · 마운트

</details>

<details>
<summary><b>🧳 FINAL — ONDE : 숙소 · 렌터카 예약</b></summary>

- 숙소 · 렌터카 검색과 날짜별 재고를 차감하는 예약, 판매자 숙소 등록 · 객실 재고 관리 API 의 초기 구현
- 기준 인원을 넘으면 붙는 객실 추가요금 계산 (Flyway 마이그레이션 포함), 렌터카 지역 검색
- 판매자용 날짜별 재고 · 가격 캘린더 등 React 화면

</details>

<details>
<summary><b>🔨 MINI 3 — MACTA : 인증과 보안</b></summary>

- 회원가입 · 로그인 · JWT 필터 · 공통 예외 처리 등 백엔드 인증 구조를 처음부터 구현, 아이디 · 닉네임 · 이메일 중복 확인 API
- 마이페이지의 등록 / 입찰 / 관심 경매 목록 API 를 같은 페이지네이션 규격으로 통일, 찜하기 기능
- 액세스 토큰 수명 24시간 → 1시간, 비로그인 허용 범위를 경매 조회(GET)로 제한, 이미지 업로드에 확장자 화이트리스트 추가
- 경매 마감 처리를 건별 트랜잭션으로 분리 → FILE 005 INCIDENT #06

</details>

<details>
<summary><b>⚾ MINI 2 — FULL COUNT : 마이페이지와 모집</b></summary>

- 직관 기록 캘린더(경기 결과 · 인증 사진 · 메모)를 백엔드 API 부터 React 화면까지 구현
- 프로필 · 비밀번호 변경, 내 활동 내역 조회
- 크루 · 메이트 모집글 작성, 비공개 글, 강제 퇴장 · 나가기
- 브라우저 History API 로 뒤로 가기 / 앞으로 가기가 되는 화면 전환

</details>

---

<!-- ═══════════════════════  FILE 005  ═══════════════════════ -->
## 🧪 FILE 005 — INCIDENT REPORTS

> *Recovered from the facility logs. Each entry: symptom → cause → containment → result.*

<details>
<summary><b>INCIDENT #01 — 외부 데이터 서버가 느려지자 "데이터 없음"이 1시간 동안 남던 문제</b></summary>

- **SYMPTOM** 선수 페이지 커리어가 30초 넘게 로딩된 뒤 "찾지 못함"으로 표시, 서버 로그에 `Read timed out` 반복
- **CAUSE** Wikidata 질의 3개를 차례로 보내 대기 시간이 쌓였고, 시간 초과를 "검색 결과 없음"과 같은 값으로 처리해 1시간 캐시
- **CONTAINMENT** 실패(`null`)와 없음(빈 목록)을 구분해 실패는 캐시하지 않음, 질의 3개를 가상 스레드로 동시에 전송, 응답 대기 30초, 백그라운드 동기화는 20명 단위 + 질의 사이 휴식, 화면에 "다시 시도" 버튼
- **RESULT** 질의 대기 시간이 더해지지 않아 붐빌 때도 한 번만 기다림, 외부 서버가 회복되면 즉시 정상 표시, 실패 케이스를 단위 테스트로 고정

</details>

<details>
<summary><b>INCIDENT #02 — 뉴스가 전부 502로 실패</b></summary>

- **SYMPTOM** 뉴스 페이지 502, 로그에 `no suitable HttpMessageConverter … text/plain`
- **CAUSE** 외부 API가 JSON 본문을 `Content-Type: text/plain` 으로 응답
- **CONTAINMENT** 문자열로 받은 뒤 직접 JSON 파싱, 모르는 필드는 무시, 파싱 실패 시 응답 앞부분을 로그로 남김
- **RESULT** 응답 헤더가 바뀌어도 동작, 회귀 테스트 추가

</details>

<details>
<summary><b>INCIDENT #03 — 공개된 JWT 기본 키가 운영에 들어갈 수 있던 위험</b></summary>

- **SYMPTOM** 설정 파일에 예시 서명 키가 기본값으로 들어 있음 → 값을 아는 누구나 관리자 토큰 위조 가능
- **CONTAINMENT** 코드에서 기본값 제거, 비어 있으면 실행마다 무작위 임시 키, 공개된 예시 값이나 32바이트 미만 키는 **서버가 켜지지 않게** 차단
- **RESULT** 잘못된 설정이 "조용히" 운영에 나가는 경로 자체를 없앰, 테스트로 검증

</details>

<details>
<summary><b>INCIDENT #04 — 비밀 값이 저장소에 섞여 들어갈 위험</b></summary>

- **CONTAINMENT** 키는 환경변수 / gitignore 된 설정 파일에만, pre-commit 훅(토큰 · 개인 키 · 설정 폴더 · 빌드 결과물 검사) + GitHub Actions gitleaks 로 **이중 검사**
- **RESULT** 로컬 검사를 건너뛰어도 push 단계에서 한 번 더 차단

</details>

<details>
<summary><b>INCIDENT #05 — 외부 API 키를 연결했는데 세부 기록이 0건</b></summary>

- **SYMPTOM** API-Football 키 연결 후 12개 대회 모두 `plan: Free plans do not have access to this season` 응답, 선수 세부 기록(태클 · 선방 · 평점) 0건
- **CAUSE** 무료 플랜은 2022~2024 시즌만 열려 있는데 이번 시즌(2026)을 요청
- **CONTAINMENT** 받을 시즌을 설정으로 분리(기본 2024, 월드컵 2022 · 유로 2024는 대회별 지정), 오류 난 대회는 하루 쉬어 한도 낭비 방지, 하루 사용량은 Redis 로 세어 서버를 다시 켜도 한도 유지, 화면에 "2024-25 시즌 기록" 표시와 안내
- **RESULT** 하루 100회 무료 한도 안에서 대회를 나눠 채움, 시즌 차이를 사용자에게 숨기지 않음, 시즌 선택 · 합산 로직을 단위 테스트로 고정

</details>

<details>
<summary><b>INCIDENT #06 — [MACTA] 경매 한 건의 오류가 전체 마감 처리를 멈출 수 있던 구조</b></summary>

- **SYMPTOM** 매분 도는 마감 스케줄러가 만료된 경매를 한꺼번에 처리해, 한 건에서 예외가 나면 나머지까지 처리되지 않을 위험
- **CAUSE** 반복문 전체가 트랜잭션 하나로 묶여 있었고, 경매 엔티티를 통째로 불러옴
- **CONTAINMENT** 마감 처리를 별도 서비스로 옮겨 경매 1건 = 트랜잭션 1개로 분리, 실패한 건은 로그만 남기고 계속 진행, 대상은 ID 목록만 조회, 이미 마감된 경매는 건너뜀
- **RESULT** 오류의 영향이 해당 경매 한 건으로 줄고, 중복 마감도 방지

</details>

<details>
<summary><b>INCIDENT #07 — [ARGUS] 재진단할 때마다 대상 서버에 공격 파일이 다시 올라가던 문제</b></summary>

- **SYMPTOM** 진단 후 자동으로 도는 증거 캡처가 매번 실제 서버에 테스트용 악성 파일을 재업로드. 캡처를 건너뛰게 하면 이번엔 예전 스크린샷이 그대로 남음
- **CAUSE** "요청 재현"과 "화면 캡처"가 한 단계로 묶여 있었음
- **CONTAINMENT** 첫 재현 때의 요청 / 응답을 저장해 두고, 재진단 때는 저장된 기록으로 화면만 새로 캡처
- **RESULT** 대상 서버에 추가 업로드 없이 스크린샷은 항상 새로 생성, 두 조건을 회귀 테스트로 고정

</details>

---

<!-- ═══════════════════════  FILE 006  ═══════════════════════ -->
## 🔬 FILE 006 — RESEARCH ARCHIVE

```text
┌─ RESEARCH FILE ── SPECIMEN: DATABASE ENCRYPTION ─────────────────────┐
│  ARCHIVE ....... KCSA Journal Vol.25 No.4 (2025.10)                  │
│  ROLE .......... First Author                                        │
│  SUBJECTS ...... AES (symmetric) · RSA (asymmetric) · AES+RSA Hybrid │
│  TEST FIELD .... MySQL · SQLite  x  Text · Image datasets            │
│  STATUS ........ PUBLISHED                                           │
└──────────────────────────────────────────────────────────────────────┘
```

**📄 AES, RSA, Hybrid 기반 데이터베이스 암·복호화 성능 분석**<br/>
<sub>김어진(주저자), 전상훈(교신저자) · 융합보안논문지 제25권 제4호 (2025.10) · [doi:10.33778/kcsa.2025.25.4.207](https://doi.org/10.33778/kcsa.2025.25.4.207)</sub>

| 🧫 | 내용 |
|---|---|
| **목적** | 데이터베이스 보안 기능을 만들 때 어떤 암호 방식을 고를지 판단할 근거 마련 |
| **방법** | Java + JDBC 로 AES · RSA · AES+RSA 하이브리드 암호 시스템을 직접 구현해 MySQL · SQLite 에 적용, 텍스트(FIFA, Top5) · 이미지(GTSRB, Chest X-ray) 데이터셋의 크기별 암·복호화 시간과 메모리 사용량 측정 |
| **결과** | 모든 조건에서 **AES 가 가장 빠르고 메모리를 적게 씀**, 하이브리드는 중간, RSA 는 가장 느림. 텍스트가 이미지보다 빠르고 가벼웠고, DBMS 는 SQLite 가 MySQL 보다 전반적으로 우수 |
| **의의** | 알고리즘 구조 · 데이터 처리 복잡성 · DBMS 동작 방식의 차이로 원인을 분석하고, 보안성과 성능의 균형을 위한 하이브리드 방식의 실질적 참고 자료 제시 |

> *"Not every lock is worth its weight. Measure before you encrypt."*
> — research notes, specimen log

---

<!-- ═══════════════════════  FILE 007  ═══════════════════════ -->
## 🛡️ FILE 007 — SECURITY PROTOCOL

```diff
+ [SECURED]  Secrets ............ 환경변수 · gitignore 설정만, 코드에 기본 비밀 값 없음
+ [SECURED]  Leak Detection ..... pre-commit hook + GitHub Actions gitleaks
+ [SECURED]  Auth ............... JWT 서명 키 검증, 리프레시 토큰 회전 · 해시 저장 · HttpOnly
+ [SECURED]  Brute Force ........ 이메일 · IP 별 로그인 시도 제한 (Redis)
+ [SECURED]  Uploads ............ 확장자가 아닌 파일 내용으로 형식 판별, SVG 차단, 경로 조작 차단
+ [SECURED]  Authorization ...... 관리자 API 는 토큰이 아닌 DB 권한으로 매번 재확인
+ [SECURED]  Accounts ........... 이메일 인증 · 재설정 토큰은 해시 · 1회용, 이용 정지 즉시 반영
+ [SECURED]  Rate Limits ........ 외부 API 무료 한도(분당 · 하루)를 서버가 지킴
+ [SECURED]  Pipeline ........... push · PR 마다 테스트 · 빌드 자동 실행 (CI)
- [PENDING]  DAST ............... OWASP ZAP 점검
- [PENDING]  CD ................. 테스트 통과 → 자동 배포 (Docker · AWS)
```

---

<!-- ═══════════════════════  INVENTORY  ═══════════════════════ -->
## 🎒 INVENTORY

<div align="center">

**⚔️ WEAPONS — Languages & Frameworks**

| SLOT | ITEM | | SLOT | ITEM |
|:---:|:---:|:---:|:---:|:---:|
| `01` | ![Java](https://img.shields.io/badge/Java-0d0d0d?style=for-the-badge&logo=openjdk&logoColor=b30000) | | `02` | ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-0d0d0d?style=for-the-badge&logo=springboot&logoColor=b30000) |
| `03` | ![Spring Security](https://img.shields.io/badge/Spring%20Security-0d0d0d?style=for-the-badge&logo=springsecurity&logoColor=b30000) | | `04` | ![JPA](https://img.shields.io/badge/JPA%20%2F%20Hibernate-0d0d0d?style=for-the-badge&logo=hibernate&logoColor=b30000) |
| `05` | ![Python](https://img.shields.io/badge/Python-0d0d0d?style=for-the-badge&logo=python&logoColor=b30000) | | `06` | ![JavaScript](https://img.shields.io/badge/JavaScript-0d0d0d?style=for-the-badge&logo=javascript&logoColor=b30000) |
| `07` | ![React](https://img.shields.io/badge/React-0d0d0d?style=for-the-badge&logo=react&logoColor=b30000) | | `08` | ![HTML](https://img.shields.io/badge/HTML%20%2F%20CSS-0d0d0d?style=for-the-badge&logo=html5&logoColor=b30000) |

**🗝️ KEY ITEMS — Data & Infra**

| SLOT | ITEM | | SLOT | ITEM |
|:---:|:---:|:---:|:---:|:---:|
| `09` | ![MySQL](https://img.shields.io/badge/MySQL-0d0d0d?style=for-the-badge&logo=mysql&logoColor=b30000) | | `10` | ![MariaDB](https://img.shields.io/badge/MariaDB-0d0d0d?style=for-the-badge&logo=mariadb&logoColor=b30000) |
| `11` | ![Redis](https://img.shields.io/badge/Redis-0d0d0d?style=for-the-badge&logo=redis&logoColor=b30000) | | `12` | ![Flyway](https://img.shields.io/badge/Flyway-0d0d0d?style=for-the-badge&logo=flyway&logoColor=b30000) |
| `13` | ![Git](https://img.shields.io/badge/Git-0d0d0d?style=for-the-badge&logo=git&logoColor=b30000) | | `14` | ![AWS](https://img.shields.io/badge/AWS-0d0d0d?style=for-the-badge&logo=amazon&logoColor=b30000) |

**🛡️ SURVIVAL GEAR — DevOps & Security**

| SLOT | ITEM | | SLOT | ITEM |
|:---:|:---:|:---:|:---:|:---:|
| `15` | ![Linux](https://img.shields.io/badge/Linux-0d0d0d?style=for-the-badge&logo=linux&logoColor=b30000) | | `16` | ![Docker](https://img.shields.io/badge/Docker-0d0d0d?style=for-the-badge&logo=docker&logoColor=b30000) |
| `17` | ![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-0d0d0d?style=for-the-badge&logo=githubactions&logoColor=b30000) | | `18` | ![Gradle](https://img.shields.io/badge/Gradle-0d0d0d?style=for-the-badge&logo=gradle&logoColor=b30000) |
| `19` | ![Postman](https://img.shields.io/badge/Postman-0d0d0d?style=for-the-badge&logo=postman&logoColor=b30000) | | `20` | ![OWASP ZAP](https://img.shields.io/badge/OWASP%20ZAP-0d0d0d?style=for-the-badge&logo=owasp&logoColor=b30000) |
| `21` | ![Terraform](https://img.shields.io/badge/Terraform-0d0d0d?style=for-the-badge&logo=terraform&logoColor=b30000) | | `22` | ![FastAPI](https://img.shields.io/badge/FastAPI-0d0d0d?style=for-the-badge&logo=fastapi&logoColor=b30000) |

<sub>※ 아이템을 조합하면 새로운 프로젝트가 생성됩니다</sub>

</div>

---

<!-- ═══════════════════════  ACQUIRED ITEMS  ═══════════════════════ -->
## 🏅 ACQUIRED ITEMS — Awards · Publications · Certificates

<div align="center">

```text
        ╔══════════════════════════════════════════════╗
        ║                                              ║
        ║   ★ YOU OBTAINED A RARE ITEM ★               ║
        ║                                              ║
        ║   [ SK SHIELDUS ROOKIES — DEV 5TH ]          ║
        ║           GRAND PRIZE : ARGUS + ONDE         ║
        ║                                              ║
        ║   "Proof of survival. Handle with care."     ║
        ║                                              ║
        ╚══════════════════════════════════════════════╝
```

</div>

| TYPE | ITEM | STATUS |
|---|---|---|
| 🏆 AWARD | **SK쉴더스 Rookies 개발 5기 대상** — 최종 프로젝트 ARGUS · ONDE (2026.07.30, FILE 004) | ACQUIRED |
| 📄 PAPER | **AES, RSA, Hybrid 기반 데이터베이스 암·복호화 성능 분석** — 융합보안논문지 25권 4호 (2025.10), 주저자 · [DOI](https://doi.org/10.33778/kcsa.2025.25.4.207) | PUBLISHED |
| 📝 CERTIFICATE | 정보처리기사 — 필기 합격 (2026.09.09) · 실기 준비 중 | IN PROGRESS |
| 🐧 CERTIFICATE | 리눅스마스터 1급 | PREPARING |

<!-- 다른 자격증 · 교육은 위 표에 한 줄씩 추가 -->

---

<!-- ═══════════════════════  SURVIVAL LOG  ═══════════════════════ -->
## 📜 SURVIVAL LOG

```text
[ 2025.10 ]  📄 논문 게재 — 융합보안논문지 25권 4호 (DB 암·복호화 성능 분석, 주저자)
[ 2026.02 ]  SK쉴더스 Rookies 개발 5기 — 미니 1차 주식 흐름 분석
[ 2026.04 ]  Rookies 미니 2차 — FULL COUNT (마이페이지 · 직관 캘린더 · 크루 모집)
[ 2026.05 ]  Rookies 미니 3차 — MACTA (JWT 인증 · 보안 보완 · 마감 스케줄러)
[ 2026.06 ]  Rookies 최종 — ONDE (숙소 · 렌터카 예약)
[ 2026.07 ]  Rookies 최종 — ARGUS (악성 파일 업로드 진단 모듈 · Terraform)
[ 2026.07 ]  🏆 SK쉴더스 Rookies 개발 5기 대상 수상 (ARGUS · ONDE, 07.30), RARE ITEM 획득
[ 2026.09 ]  📝 정보처리기사 필기 합격 — 실기 준비 시작 (09.09)
[ 2026.11 ]  OPERATION PITCH 개시 — Spring Boot · React 로 FC1878 뼈대 구축 (11.18)
[ 2026.11 ]  실데이터 연동 (football-data.org) · JWT · 소셜 로그인 (11.20)
[ 2026.12 ]  CI 파이프라인 · 키 유출 이중 검사 구축 (11.24 ~ 12.01)
[ 2026.12 ]  실시간 스코어 · 실시간 순위표 · AI 챗봇 · 관리자 페이지 (11.25 ~ 12.06)
[ 2026.12 ]  이메일 인증 · 회원 이용 정지 · 월드컵 / 유로 / 챔스 대진표 (12.09 ~ 12.15)
[ 2026.12 ]  통계(팀 · 선수 기록) · API-Football 세부 기록 연동 (12.15 ~ 12.18)
[ NOW     ]  정보처리기사 실기 · 리눅스마스터 1급 준비 · 배포(Docker · AWS) 준비 중
```

---

<!-- ═══════════════════════  STATUS SCREEN  ═══════════════════════ -->
## 💉 STATUS SCREEN

<div align="center">

<!-- 카드가 자주 깨지면 github-readme-stats 를 포크해서 내 Vercel 에 배포한 주소로 바꾸기 -->
<img height="170" src="https://github-readme-stats.vercel.app/api?username=Eojinn&show_icons=true&hide_border=true&bg_color=0d0d0d&title_color=b30000&icon_color=b30000&text_color=c9c9c9&custom_title=VITAL%20SIGNS"/>
<img height="170" src="https://github-readme-stats.vercel.app/api/top-langs/?username=Eojinn&layout=compact&hide_border=true&bg_color=0d0d0d&title_color=b30000&text_color=c9c9c9&custom_title=SAMPLES%20COLLECTED"/>

<img src="https://streak-stats.demolab.com?user=Eojinn&hide_border=true&background=0d0d0d&ring=8b0000&fire=b30000&currStreakLabel=b30000&sideLabels=c9c9c9&currStreakNum=e0e0e0&sideNums=e0e0e0&dates=6e6e6e&stroke=3b0000" width="60%"/>

</div>

---

<!-- ═══════════════════════  SAVE ROOM  ═══════════════════════ -->
<div align="center">

### 🖋️ SAVE ROOM

```text
        ╔═══════════════════════════════════╗
        ║   Use the Ink Ribbon?             ║
        ║                                   ║
        ║        ▶ YES          NO          ║
        ╚═══════════════════════════════════╝

          ...clack... clack... clack...
          YOUR PROGRESS HAS BEEN SAVED.
```

<a href="mailto:aj41212@gmail.com"><img src="https://img.shields.io/badge/SEND%20TRANSMISSION-0d0d0d?style=for-the-badge&logo=gmail&logoColor=b30000"/></a>
<a href="https://github.com/Eojinn"><img src="https://img.shields.io/badge/FIELD%20RECORDS-0d0d0d?style=for-the-badge&logo=github&logoColor=b30000"/></a>
<!-- 주소가 생기면 주석을 풀고 링크만 바꾸기
<a href="https://velog.io/@아이디"><img src="https://img.shields.io/badge/RESEARCH%20NOTES-0d0d0d?style=for-the-badge&logo=velog&logoColor=b30000"/></a>
<a href="https://www.linkedin.com/in/아이디"><img src="https://img.shields.io/badge/ALLIANCE-0d0d0d?style=for-the-badge&logo=linkedin&logoColor=b30000"/></a>
<a href="이력서 PDF 주소"><img src="https://img.shields.io/badge/DOSSIER%20(RESUME)-0d0d0d?style=for-the-badge&logo=readdotcv&logoColor=b30000"/></a>
-->

<img src="https://capsule-render.vercel.app/api?type=waving&height=120&section=footer&color=0:8b0000,50:3b0000,100:000000" width="100%"/>

</div>
