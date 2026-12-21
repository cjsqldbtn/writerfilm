# PROJECT_OVERVIEW — 웹소설 통합 집필 관리 시스템 (writerfilm)

> 최종 갱신: 2026-12-21 · 기준 문서: 설계서 v4.1(통합본), `테이블 sql.txt`

개인 웹소설 작가 한 명이 여러 기기에서 작품 기획, 집필, 일정, 통계를 관리하는 웹 프로그램입니다(설계서 1장).
현재 저장소에는 **1단계 MVP**(백엔드 API + React 화면)가 구현되어 있습니다.

---

## 1. 기술 스택

| 영역 | 기술 | 비고 |
|---|---|---|
| Language | Java 17 | Gradle toolchain |
| Framework | Spring Boot 4.2 (webmvc, validation, security, jdbc) | |
| Build | Gradle Wrapper (Groovy DSL) | 설계서 2.1에 따라 Gradle로 고정 |
| Persistence | MyBatis (mybatis-spring-boot-starter 4.0.0) | Mapper 인터페이스 + XML |
| Database | Oracle Database 11g / ojdbc6 11.2.0.4 | 시퀀스 PK, `ROWNUM` 페이징, `OFFSET/FETCH`와 IDENTITY 사용 안 함 |
| 인증 | Spring Security + JWT (jjwt 0.12.6) + BCrypt | STATELESS |
| 기타 | Lombok, Thymeleaf(의존성만 있고 미사용) | |
| Frontend | React 19 + TypeScript + Vite 8 | 설계서 2.1. Node는 fnm으로 관리(v26) |
| UI | Tailwind CSS v4, lucide-react | v3.html 목업과 같은 디자인 체계, 다크 모드 |
| Editor | TipTap v3 (StarterKit) | 리치 텍스트 에디터 (설계서 5.2) |
| HTTP / 라우팅 | axios, react-router-dom 7 | |
| Test | JUnit 5 | 백엔드 순수 로직 단위 테스트 + DB 연동 컨텍스트 테스트 1개. 프론트는 타입 검사(tsc)만 있음 |

## 2. 디렉터리 구조

```text
writerfilm/
├── build.gradle, settings.gradle, gradlew(.bat)
├── frontend/                         React + TS + Vite 앱 (3장-2 참고)
└── src/
    ├── main/java/com/ha/writerfilm/
    │   ├── WriterfilmApplication.java
    │   ├── common/                   공통 기반
    │   │   ├── config/               TimeConfig: 앱 시간대 Clock 빈 (Asia/Seoul)
    │   │   ├── exception/            ApiException, GlobalExceptionHandler, ErrorResponse
    │   │   ├── security/             SecurityUtil(현재 회원 ID), NovelAccessValidator(작품 소유권 검증)
    │   │   ├── text/                 TextCounter(글자 수), TextDiff(추가/삭제 글자 수), ByteLength
    │   │   └── typehandler/          LocalDate/LocalDateTime 변환 핸들러 (ojdbc6 대응)
    │   ├── security/                 SecurityConfig, JwtService, JwtAuthenticationFilter, MemberDetails(Service)
    │   ├── member/                   최초 계정 설정, 로그인, 내 정보 (AuthController, MemberController)
    │   ├── novel/                    작품 CRUD, 상태 enum, 진행률 계산
    │   ├── chapter/                  회차 CRUD, 순서 변경, 자동 저장(충돌 감지)
    │   ├── writinglog/               집필 로그 기록(MERGE)과 조회
    │   ├── schedule/                 정기 휴식 규칙, 예외일, 기간 휴식, 날짜 메모, 캘린더
    │   │   └── engine/               DayResolver: 날짜별 집필 가능 여부 판정(순수 로직)
    │   ├── goal/                     D-Day, 일일 목표 (GoalCalculator)
    │   └── dashboard/                대시보드 집계
    │       └── habit/                집필 잔디, 스트릭 (StreakCalculator, HabitRestDays)
    ├── main/resources/
    │   ├── application.properties    DB/JWT 값은 secret.properties 또는 환경변수 (git 제외)
    │   ├── mapper/<모듈>/*.xml       MyBatis 매퍼
    │   └── docs/                     설계서, ERD, DDL, 작업규칙, 이 문서들
    └── test/java/com/ha/writerfilm/  모듈별 단위 테스트
```

모든 모듈은 같은 계층 구조를 따릅니다: `Controller` → `Service`(인터페이스) / `ServiceImpl` → `Mapper`(@Mapper) + `mapper/<모듈>/*.xml`, 그리고 `dto/`.

## 2-1. 프론트엔드 구조

```text
frontend/
├── index.html, vite.config.ts (개발 서버 3000, /api → 8090 프록시), tsconfig.json
└── src/
    ├── main.tsx, App.tsx          라우팅 (로그인 전: /login, 로그인 후: 아래 화면). 에디터는 지연 로딩
    ├── api/                       client.ts(axios, JWT, 401 처리) + 모듈별 API·타입
    │                              (auth, novels, chapters, goal, schedule, stats, dashboard)
    ├── auth/                      AuthContext(로그인 상태), NovelContext(사이드바 '현재 선택 작품')
    ├── layout/AppLayout.tsx       사이드바, 헤더, 다크 모드
    ├── pages/                     화면 단위
    │   ├── LoginPage              최초 계정 설정 / 로그인
    │   ├── DashboardPage          대시보드 (읽기 전용 캘린더 포함)
    │   ├── NovelsPage             작품·회차 관리, 일일 목표 카드
    │   ├── EditorPage             집필 에디터 (/editor/:chapterId)
    │   ├── CalendarPage           집필 일정 달력 & 휴식일
    │   ├── StatsPage              일별·작품별 집필 통계, 잔디
    │   └── AccountPage            계정 정보
    ├── components/<화면>/         화면별 컴포넌트
    │   └── editor/autosave.ts     자동 저장 세션 (디바운스, 동시 요청 1건, 충돌, 오프라인 임시 저장)
    └── lib/format.ts              숫자, 날짜, D-Day 표기
```

## 3. 공통 규약

- **API**: `/api/...` 아래의 JSON REST입니다. `/api/auth/**`만 공개하고 나머지는 `Authorization: Bearer <JWT>`가 필요합니다.
- **오류 응답**: `{ "status": 400, "message": "..." }`. 비즈니스 오류는 `ApiException`(400/403/404/409)을 던지고, 인증 실패는 401, 권한 없음은 403을 반환합니다.
- **소유권**: 작품 단위 데이터는 반드시 `NovelAccessValidator.checkOwner`를 거칩니다. 작품이 없으면 404, 다른 회원의 작품이면 403입니다.
- **날짜**: 오늘 날짜는 `LocalDate.now(clock)`로 구합니다(`app.time-zone=Asia/Seoul`). DTO에는 `LocalDate`/`LocalDateTime`을 쓰고 ISO 문자열로 직렬화합니다.
- **MyBatis**: `map-underscore-to-camel-case=true`, `jdbc-type-for-null=NULL`을 씁니다. CLOB은 `jdbcType=CLOB`과 `ClobTypeHandler`로 매핑합니다.
- **요일**: Java에서 월요일=1 ~ 일요일=7로 계산하며 `TO_CHAR(..,'D')`는 쓰지 않습니다(NLS 설정에 따라 달라짐).
- **문자열 길이**: VARCHAR2 컬럼은 BYTE 단위라고 보고 UTF-8 바이트 길이도 함께 검증합니다(→ TODO 참고).

## 4. API 목록 (MVP)

| 모듈 | Method & Path | 설명 |
|---|---|---|
| 인증 | `GET /api/auth/setup-status` | 최초 계정이 있는지 확인 |
| | `POST /api/auth/setup` | 최초 1회 계정 생성. 이미 있으면 409 |
| | `POST /api/auth/login` | 로그인. `Authorization` 헤더로 JWT 발급 |
| 회원 | `GET/PUT /api/members/me`, `PUT /api/members/me/password` | 내 정보, 필명 변경, 비밀번호 변경 |
| 작품 | `GET/POST /api/novels`, `GET/PUT/DELETE /api/novels/{novelId}` | 작품 CRUD (진행률 포함) |
| 회차 | `GET/POST /api/novels/{novelId}/chapters` | 회차 목록과 생성 |
| | `PUT /api/novels/{novelId}/chapters/order` | 회차 순서 변경 |
| | `GET/PUT/DELETE /api/chapters/{chapterId}` | 회차 상세, 제목 수정, 삭제 |
| | `PUT /api/chapters/{chapterId}/content` | 자동 저장. `baseUpdatedAt`이 서버 값과 다르면 409 |
| 집필 로그 | `GET /api/writing-logs?from&to&novelId` | 날짜별·작품별 추가/삭제/순증가 |
| 일정 | `GET/PUT /api/schedule/rules`, `DELETE /api/schedule/rules/{id}` | 정기 휴식 규칙(요일 토글) |
| | `GET/POST /api/schedule/exceptions`, `POST /api/schedule/exceptions/range`, `PUT/DELETE /api/schedule/exceptions/{id}` | 일회성 휴식, 예외 집필일, 기간 휴식 |
| | `GET/POST /api/schedule/memos`, `PUT/DELETE /api/schedule/memos/{id}` | 날짜별 메모 |
| | `GET /api/schedule/calendar?year&month&novelId` | 월간 캘린더 (일정 유형과 메모) |
| 목표 | `GET /api/novels/{novelId}/goal` | D-Day, 남은 집필 가능일, 일일 목표, 상태 |
| 습관 | `GET /api/habit?from&to` | 잔디, 현재/최장 스트릭, 통계 |
| 대시보드 | `GET /api/dashboard` | 요약, 작품 진행률, 마감 임박, 오늘 목표, 습관, 읽기 전용 캘린더, 최근 작업 |

`novelId`가 없으면 **전체 작품 공통** 범위입니다(DB에서는 `NOVEL_ID IS NULL`).

## 5. 빌드 및 실행

```bash
# DB/JWT 설정: src/main/resources/secret.properties (git 제외)
#   DB_URL, DB_USERNAME, DB_PASSWORD, secret(Base64 HMAC 키), expiration-ms
./gradlew bootRun                     # http://localhost:8090
./gradlew compileJava compileTestJava
./gradlew test                        # 단위 테스트 + DB 연동 컨텍스트 테스트(WriterfilmApplicationTests)

# 프론트엔드 (Node: fnm. 셸에서 먼저 `fnm env` 적용)
cd frontend
npm install
npm run dev                           # http://localhost:3000 (/api는 8090으로 프록시)
npm run typecheck                     # tsc 타입 검사
npm run build                         # dist/ 생성
```

DB 스키마는 `docs/테이블 sql.txt`를 그대로 사용합니다. 코드에서 DDL을 실행하지 않습니다.

## 6. 관련 문서

- `웹소설_통합_집필_관리_시스템_설계서_v4.1.md`: 기능 요구사항 (v4.0 본문과 v4.1 변경분을 하나로 통합한 문서)
- `웹소설_통합_집필_관리_시스템_ERD_한글정의서_v4.1.md`: 테이블 정의(변경분)
- `테이블 sql.txt`: Oracle DDL (스키마 기준)
- `작업규칙.md`: DB 변경, 의존성 추가, 범위 외 기능은 보고하고 승인을 받음
- `DEVELOPMENT_LOG.md`: 진행 이력과 결정 사항 · `TODO.md`: 남은 작업
- `v3.html`: UI 목업 (NovelStudio Pro v3)
