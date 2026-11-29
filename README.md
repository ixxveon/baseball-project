# 위닝픽 (WinningPick)

> AI 승부 예측으로 "언제 직관 가면 이길까?"에 답하는 KBO 야구 직관 추천·커뮤니티 플랫폼

---

## 1. 프로젝트 소개

**"이번 주에 야구장 가면 이길까?"**

위닝픽은 응원팀 팬이 **이길 확률이 높은 경기를 골라 직관**할 수 있도록 돕는 서비스입니다.

KBO 경기 일정·선발 투수·타선·상대 전적·날씨 데이터를 매일 수집하고, 승률은 **Python으로 계산**한 뒤 **Claude가 분석 근거를 설명**합니다. 사용자는 응원팀 기준 월간 캘린더에서 경기별 추천도를 **신호등 색상**으로 한눈에 확인하고, 커뮤니티에서 다른 팬들과 직관 후기를 나눌 수 있습니다.

- 개발 기간: 2026.08 ~ 2026.11
- 팀 구성: 3인 (도메인별 풀스택 오너십)

---

## 2. 핵심 기능

| 기능 | 설명 |
| :--- | :--- |
| **직관 추천 캘린더** | 응원팀 기준 월간 달력에 경기별 추천도를 신호등 색상(60% 이상 초록 / 45% 이상 노랑 / 그 외 빨강)으로 표시 |
| **AI 승부 예측** | 선발 투수·타선·홈 이점·상대 전적·날씨를 반영한 승률 계산 + Claude가 항목별 분석 요약 생성 |
| **경기 데이터 배치** | 매일 0시(KST) 전날 경기 결과·선수 기록 반영 후, 14일 이내 경기 예측을 미리 계산 |
| **홈 대시보드** | 오늘 추천 경기, AI 분석 요약, 최근 성적, 구단별 예매처 바로가기 |
| **KBO 순위** | 정규시즌 팀 순위·승률·연속 기록 |
| **회원 / 인증** | 이메일 인증 회원가입(인증번호 만료 카운트다운), JWT + Refresh Token, 카카오·네이버·구글 소셜 로그인, 비밀번호 재설정, 탈퇴 시 게시글·댓글 작성자 익명 처리 |
| **커뮤니티** | 게시글·댓글 작성, 카테고리별 조회, 비로그인 사용자 로그인 안내 |

---

## 3. 시스템 아키텍처

```
사용자 ── http://winningpick.duckdns.org ──▶ AWS EC2 (Docker Compose)
                                              │
                                              ├─ nginx (frontend 정적 파일, 외부 공개 포트 80 하나)
                                              │    ├─ /api/v1/ai      → FastAPI :8000 ── Claude API
                                              │    └─ /api, /oauth2   → Spring Boot :8080
                                              │
                                              ├─ PostgreSQL ┐ 내부 네트워크에서만 접근
                                              └─ Redis      ┘ (Refresh Token, 이메일 인증번호)
```

- 프론트와 API를 같은 도메인으로 프록시해 CORS 없이 동작하고, OAuth 리다이렉트 주소를 위해 `X-Forwarded-*` 헤더를 전달합니다.
- 비밀값(DB 비밀번호, JWT 시크릿, API 키)은 서버의 `.env`로만 주입하고 저장소에는 올리지 않습니다.
- 데모 서버는 비용 절감을 위해 필요할 때만 켜 둡니다.

---

## 4. 기술 스택

본 프로젝트는 모노레포(Monorepo) 구조로 구성되어 있습니다.

| 레이어 | 모듈 | 언어 / 프레임워크 | 주요 라이브러리 |
| :--- | :--- | :--- | :--- |
| **프론트엔드** | `frontend` | TypeScript, React 19, Vite 7 | TanStack Query, React Router 7, Axios, MSW |
| **백엔드** | `backend` | Java 21, Spring Boot 4.1 | Spring Data JPA, Spring Security, OAuth2 Client, JJWT, Spring Mail, springdoc |
| **AI 엔진** | `fastapi` | Python, FastAPI | Anthropic SDK(Claude), APScheduler, psycopg2, BeautifulSoup |
| **데이터베이스** | - | PostgreSQL 16, Redis 7 | 운영 데이터 / 토큰·인증번호 저장 |
| **인프라** | - | Docker Compose, nginx, AWS EC2 | 멀티스테이지 빌드, 리버스 프록시 |
| **CI** | `.github` | GitHub Actions | 모듈별 빌드·테스트·린트 |

---

## 5. 실행 방법

### 사전 준비: PostgreSQL + Redis

> ⚠️ 백엔드는 로그인·이메일 인증에 **Redis를 사용**합니다. Redis가 꺼져 있으면 로그인이 500 에러로 실패하므로, 백엔드 실행 전에 꼭 컨테이너를 먼저 띄워 주세요.

```bash
# docker-compose.yml이 있는 프로젝트 루트에서 실행
docker compose up -d postgres redis

# 실행 확인 (postgres, redis 둘 다 Up)
docker compose ps
```

### Backend (http://localhost:8080)

```bash
cd backend
./gradlew bootRun
```

| 항목 | URL |
| :--- | :--- |
| Spring Boot API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |

- 기본 DB는 H2 인메모리라서 **백엔드를 재시작하면 가입한 회원이 사라집니다.**
- PostgreSQL에 붙이려면 `application-secret.yml.example`을 복사해 `application-secret.yml`을 만들고 값을 채웁니다 (git에 올라가지 않음).
- 소셜 로그인은 `application-secret.yml`에 각 provider의 client-id/secret을 넣어야 동작합니다.

### Frontend (http://localhost:5173)

```bash
cd frontend
npm install
npm run dev
```

### FastAPI (http://localhost:8000, docs: /docs)

```bash
cd fastapi
python -m venv .venv
.venv\Scripts\activate   # macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --reload
```

- AI 분석에는 `fastapi/.env`의 `ANTHROPIC_API_KEY`가 필요합니다.
- FastAPI를 띄우지 않으면 홈의 AI 분석·경기 정보 요청이 500으로 표시되지만, 로그인 등 다른 기능에는 영향이 없습니다.

### 개발용 계정

| 이메일 | 비밀번호 | 생성 위치 |
| :--- | :--- | :--- |
| `test@example.com` | `password1234` | `backend/src/main/resources/data.sql` |
| `test@test.com` | `1234` | `LocalTestMemberInitializer` (local 프로필) |

> 개발용 계정은 이미 있으면 다시 만들지 않습니다. 이 계정으로 **비밀번호 변경·탈퇴 테스트를 하면 원래대로 돌아오지 않으니**, 그런 테스트는 새로 가입한 계정으로 해 주세요.

---

## 6. 프로젝트 구조

```
winning-pick/
├── .github/                 # GitHub Actions, PR·이슈 템플릿
├── docs/                    # 컨벤션 및 도메인 스펙 문서
├── db/patches/              # 운영 DB 패치 SQL
├── frontend/                # React + Vite + TypeScript
│   └── src/
│       ├── api/             # API 호출 함수 (공용 Axios 인스턴스)
│       ├── components/
│       ├── constants/
│       ├── hooks/
│       ├── layouts/
│       ├── mocks/           # MSW API 모킹 핸들러
│       ├── pages/
│       ├── routes/
│       ├── types/           # I prefix 금지
│       └── utils/
├── fastapi/                 # AI 승부 예측 엔진
│   ├── core/                # 설정, LLM 클라이언트, 스케줄러
│   └── service/             # 데이터 전처리, 예측 서비스, API
├── backend/                 # Spring Boot API 서버
│   └── src/main/java/kr/co/winningpick/
│       ├── global/          # config, exception, response, util
│       └── domain/          # member, community, calendar, ranking
├── docker-compose.yml        # 로컬 PostgreSQL + Redis
└── docker-compose.deploy.yml # 배포용 전체 스택
```

---

## 7. 기능별 담당자

| 이름 | GitHub | 담당 도메인 |
| :--- | :--- | :--- |
| 이가연 | [@ixxveon](https://github.com/ixxveon) | 회원·인증, 커뮤니티, AWS 배포 |
| 진선우 | [@jinseonwoo](https://github.com/jinseonwoo) | 직관 캘린더·일정, 홈 대시보드·마이페이지, 순위 |
| 서민형 | [@Seominhyeong](https://github.com/Seominhyeong) | AI 승부 예측 (FastAPI) |

도메인별 기능 명세와 API 설계는 [docs/DOMAIN_SPEC.md](docs/DOMAIN_SPEC.md)를 참고하세요.

---

## 8. 협업 규칙

### 브랜치 전략

- `main`: 배포용 안정 버전. 직접 push 금지, PR로만 병합
- `develop`: 개발 통합 브랜치. 모든 기능 브랜치는 여기로 PR
- `feature/[도메인명]-[세부기능]`: 기능 개발 브랜치 (`develop`에서 분기)
  - 예: `feature/member-login`, `feature/community-post-write`

### 커밋 컨벤션

`{type}: {summary}` 형식 (Conventional Commits)

| type | 의미 |
|---|---|
| feat | 새로운 기능 추가 |
| fix | 버그 수정 |
| docs | 문서 수정 |
| style | 코드 포맷팅 (기능 변화 없음) |
| refactor | 리팩토링 (기능 변화 없음) |
| test | 테스트 코드 |
| chore | 빌드/설정 변경 |

전체 컨벤션(네이밍, DTO, API 응답 포맷, ErrorCode 구조, Swagger 등)은 [docs/CONVENTION.md](docs/CONVENTION.md)를 참고하세요.

### CI

PR을 `main`/`develop`로 올리면 `.github/workflows/ci.yml`이 파일 변경 범위와 무관하게 항상 3개 체크를 전부 돌립니다 (하나만 있으면 나머지 체크가 영원히 대기 중으로 남아 브랜치 보호 규칙과 충돌하기 때문).

| 체크 | 내용 |
| :--- | :--- |
| `Backend Build & Test` | `./gradlew test` + `bootJar` |
| `Frontend Typecheck & Build` | `npm run typecheck` + `npm run build` + `npm test` |
| `FastAPI Lint & Check` | `ruff check .` + `pytest` |

```bash
# 로컬에서 미리 확인
cd frontend && npm run typecheck && npm run build && npm test
cd backend && ./gradlew test bootJar
cd fastapi && ruff check . && pytest tests --tb=short -q
```
