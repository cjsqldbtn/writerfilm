# PROJECT_OVERVIEW — 웹소설 통합 집필 관리 시스템 (writerfilm)

> 최종 갱신: 2026-12-23 · 기준 문서: 설계서 v4.7, `테이블 sql.txt`, `DB변경_v4.2.sql` ~ `DB변경_v4.6.sql`

개인 웹소설 작가 한 명이 여러 기기에서 작품 기획, 집필, 일정, 통계를 관리하는 웹 프로그램입니다(설계서 1장).
현재 저장소에는 **1단계 MVP**(백엔드 API + React 화면)와 v4.2 보완(사용자 설정, 작품 소프트 삭제, 과거 일정 스냅샷, 주말 제외, 기간 휴식 일괄 삭제, 월·연 집계)이 구현되어 있습니다.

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
| 문서 출력 | Apache POI 6.0.1(poi-ooxml), OpenHTMLtoPDF 1.3.2(PDFBox 3) | v4.6: 정산 XLSX, 원고 DOCX/PDF. PDF 글꼴은 `resources/fonts/` Noto Sans KR 보통·굵게(OFL) |
| 기타 | Lombok | Thymeleaf는 v4.7에서 제거 |
| 배포 | Nginx (정적 파일 + `/api/` 프록시) | 설정 예시 `deploy/nginx/writerfilm.conf`. 같은 도메인이라 CORS 없음 |
| Frontend | React 19 + TypeScript + Vite 8 | 설계서 2.1. Node는 fnm으로 관리(v26) |
| UI | Tailwind CSS v4, lucide-react | v4.7 '차분한 종이' 테마: `index.css`의 `@theme`에서 slate·indigo 등 색 단계와 모서리·그림자 값을 바꿔 전체에 적용. 다크 모드 |
| Editor | TipTap v3 (StarterKit) | 리치 텍스트 에디터 (설계서 5.2) |
| HTTP / 라우팅 | axios, react-router-dom 7 | |
| Test | JUnit 5 | 백엔드 순수 로직 단위 테스트 + DB 연동 컨텍스트 테스트 1개. 프론트는 타입 검사(tsc)만 있음 |

## 2. 디렉터리 구조

```text
writerfilm/
├── build.gradle, settings.gradle, gradlew(.bat)
├── frontend/                         React + TS + Vite 앱 (3장-2 참고)
├── deploy/nginx/writerfilm.conf      Nginx 배포 설정 예시 (v4.7)
└── src/
    ├── main/java/com/ha/writerfilm/
    │   ├── WriterfilmApplication.java
    │   ├── common/                   공통 기반
    │   │   ├── config/               TimeConfig: 앱 시간대 Clock 빈 (Asia/Seoul)
    │   │   ├── exception/            ApiException, GlobalExceptionHandler, ErrorResponse
    │   │   ├── order/                OrderListValidator: 순서 변경 요청 검증(전체 목록과 정확히 일치)
    │   │   ├── security/             SecurityUtil(현재 회원 ID), NovelAccessValidator(작품 소유권 검증)
    │   │   ├── text/                 TextCounter(글자 수), TextDiff(추가/삭제 글자 수), ByteLength
    │   │   └── typehandler/          LocalDate/LocalDateTime 변환 핸들러 (ojdbc6 대응)
    │   ├── security/                 SecurityConfig, JwtService, JwtAuthenticationFilter, MemberDetails(Service)
    │   ├── member/                   최초 계정 설정, 로그인, 내 정보 (AuthController, MemberController)
    │   │   └── settings/             사용자 설정(MEMBER 컬럼): 최소 글자 수, 공백 포함, 마감일 포함, 주말 제외
    │   ├── novel/                    작품 CRUD, 상태 enum, 진행률 계산, 목록 순서
    │   ├── chapter/                  회차 CRUD, 순서 변경, 자동 저장(충돌 감지)
    │   ├── writinglog/               집필 로그 기록(MERGE), 조회, 월·연 집계(WritingLogSummary)
    │   ├── schedule/                 정기 휴식 규칙, 예외일, 기간 휴식, 날짜 메모, 캘린더
    │   │   ├── engine/               DayResolver: 날짜별 집필 가능 여부 판정(순수 로직, 스냅샷·주말 옵션 반영)
    │   │   └── support/              SnapshotPlanner: 과거 일정 스냅샷 대상 계산
    │   ├── version/                  원고 버전: 자동 버전 정책(AutoVersionPolicy), 수동 저장, 비교용 조회, 복원
    │   ├── storyboard/               회차별 스토리보드: 섹션·항목·확인 필요·원고 회차 연결·항목 관계
    │   ├── character/                캐릭터, 작품별 추가 항목(유형별 값 검증), 캐릭터 시트 양식
    │   ├── world/                    세계관 설정, 카테고리·키워드 검색, 설정 간 관계
    │   ├── preset/                   모바일 미리보기 플랫폼 프리셋 (PresetRules 검증, 기본 프리셋 자동 생성)
    │   ├── export/                   원고 내보내기: RichText(HTML 해석), TXT·DOCX·PDF 작성기(ManuscriptWriter), ZIP 묶기, 내보내기 이력
    │   ├── publisher/                출판사(회원별)·출판 계약, 계약 라벨·필터 (v4.6)
    │   ├── mail/                     메일 정리함, 첨부 파일 저장소(MailFileStorage)·검사(MailFilePolicy) (v4.6)
    │   ├── settlement/               정산 CRUD, 연간 요약(SettlementSummaryCalculator), 엑셀 작성(SettlementXlsxWriter) (v4.6)
    │   ├── backup/                   JSON 전체 백업, 미리 보기, 추가 복원(BackupPlanner: 검증·ID 다시 매기기) (v4.6)
    │   ├── goal/                     D-Day, 일일 목표 (GoalCalculator)
    │   └── dashboard/                대시보드 집계
    │       └── habit/                집필 잔디, 스트릭 (StreakCalculator, HabitRestDays)
    ├── main/resources/
    │   ├── application.properties    DB/JWT 값은 secret.properties 또는 환경변수 (git 제외)
    │   ├── mapper/<모듈>/*.xml       MyBatis 매퍼
    │   └── docs/                     설계서, DDL, DB 변경 SQL, 작업규칙, 이 문서들
    └── test/java/com/ha/writerfilm/  모듈별 단위 테스트
```

모든 모듈은 같은 계층 구조를 따릅니다: `Controller` → `Service`(인터페이스) / `ServiceImpl` → `Mapper`(@Mapper) + `mapper/<모듈>/*.xml`, 그리고 `dto/`.

## 2-1. 프론트엔드 구조

```text
frontend/
├── index.html, vite.config.ts (개발 서버 3000, /api → 8090 프록시), tsconfig.json
└── src/
    ├── main.tsx, App.tsx          라우팅 (로그인 전: /login, 로그인 후: 아래 화면). 에디터와 2단계 화면은 지연 로딩
    ├── api/                       client.ts(axios, JWT, 401 처리) + 모듈별 API·타입
    │                              (auth, novels, chapters, versions, goal, schedule, stats, dashboard, settings, storyboard, characters, world, presets, export)
    ├── auth/                      AuthContext(로그인 상태), NovelContext(사이드바 '현재 선택 작품')
    ├── layout/AppLayout.tsx       사이드바(넓은 화면에서 접기, 상태 기억), 헤더, 다크 모드
    ├── pages/                     화면 단위
    │   ├── LoginPage              최초 계정 설정 / 로그인
    │   ├── DashboardPage          대시보드 (읽기 전용 캘린더 포함)
    │   ├── NovelsPage             작품·회차 관리, 일일 목표 카드
    │   ├── EditorPage             집필 에디터 (/editor/:chapterId), 버전 패널
    │   ├── StoryboardPage         회차별 스토리보드 (/storyboard)
    │   ├── CharactersPage         캐릭터 시트 & 양식 (/characters)
    │   ├── WorldPage              세계관 시트 (/world)
    │   ├── CalendarPage           집필 일정 달력 & 휴식일
    │   ├── StatsPage              일별·작품별 집필 통계, 잔디
    │   ├── PublishersPage         출판사 · 계약 (/publishers, v4.6)
    │   ├── MailsPage              메일 정리함 (/mails, v4.6)
    │   ├── SettlementsPage        정산 관리 (/settlements, v4.6)
    │   └── AccountPage            계정 정보, 집필 목표, 에디터·자동 저장 설정, 프리셋, 백업 및 복원
    ├── components/<화면>/         화면별 컴포넌트
    │   ├── editor/autosave.ts     자동 저장 세션 (디바운스, 동시 요청 1건, 충돌, 오프라인 임시 저장)
    │   ├── editor/focusMode.ts    집중 모드 TipTap 확장 (커서 문단 강조, 나머지 흐림)
    │   ├── editor/StoryboardLinksPanel.tsx  에디터 옆 '연결된 스토리보드 항목'
    │   ├── preview/               모바일 미리보기 패널, 프리셋 편집·관리 카드
    │   ├── export/ExportModal.tsx 원고 내보내기 창 (TXT/DOCX/PDF, 회차 선택, 글꼴·여백, 최근 이력)
    │   ├── publisher/, mail/, settlement/, account/  v4.6 화면 컴포넌트
    ├── components/common/DragHandle.tsx  드래그 손잡이 (클릭 시 위/아래 이동 메뉴, Alt+화살표)
    ├── lib/dnd.ts                 드래그 앤 드롭 정렬 훅 useDragSort (새 의존성 없이 HTML5 DnD)
    ├── lib/editorSettings.ts      에디터 설정 캐시와 훅 (v4.6)
    └── lib/format.ts              숫자, 날짜, D-Day 표기
```

## 3. 공통 규약

- **API**: `/api/...` 아래의 JSON REST입니다. `/api/auth/**`만 공개하고 나머지는 `Authorization: Bearer <JWT>`가 필요합니다.
- **오류 응답**: `{ "status": 400, "message": "..." }`. 비즈니스 오류는 `ApiException`(400/403/404/409)을 던지고, 인증 실패는 401, 권한 없음은 403을 반환합니다.
- **소유권**: 작품 단위 데이터는 반드시 `NovelAccessValidator.checkOwner`를 거칩니다. 작품이 없거나 삭제(`IS_DELETED=1`)되었으면 404, 다른 회원의 작품이면 403입니다. 일정·메모·스냅샷은 모든 쿼리에 `MEMBER_ID` 조건을 둡니다.
- **작품 삭제**: 소프트 삭제입니다. 삭제된 작품은 목록·대시보드·목표에서 숨기고, 집필 로그는 잔디·스트릭·통계에 그대로 포함합니다.
- **날짜**: 오늘 날짜는 `LocalDate.now(clock)`로 구합니다(`app.time-zone=Asia/Seoul`). DTO에는 `LocalDate`/`LocalDateTime`을 쓰고 ISO 문자열로 직렬화합니다.
- **MyBatis**: `map-underscore-to-camel-case=true`, `jdbc-type-for-null=NULL`을 씁니다. CLOB은 `jdbcType=CLOB`과 `ClobTypeHandler`로 매핑합니다.
- **요일**: Java에서 월요일=1 ~ 일요일=7로 계산하며 `TO_CHAR(..,'D')`는 쓰지 않습니다(NLS 설정에 따라 달라짐).
- **문자열 길이**: VARCHAR2 컬럼은 BYTE 단위라고 보고 UTF-8 바이트 길이도 함께 검증합니다(v4.2 결정: CHAR 단위로 바꾸지 않음).

## 4. API 목록

| 모듈 | Method & Path | 설명 |
|---|---|---|
| 인증 | `GET /api/auth/setup-status` | 최초 계정이 있는지 확인 |
| | `POST /api/auth/setup` | 최초 1회 계정 생성. 이미 있으면 409 |
| | `POST /api/auth/login` | 로그인. `Authorization` 헤더로 JWT 발급 |
| 회원 | `GET/PUT /api/members/me`, `PUT /api/members/me/password` | 내 정보, 필명 변경, 비밀번호 변경 |
| | `GET/PUT /api/members/me/settings` | 사용자 설정 (`minDailyCount`, `countSpaces`, `includeDeadlineDay`, `excludeWeekends`) |
| 작품 | `GET/POST /api/novels`, `PUT /api/novels/order`, `GET/PUT/DELETE /api/novels/{novelId}` | 작품 CRUD (진행률 포함), 목록 순서(v4.5). 삭제는 소프트 삭제이며, 계약이 있으면 409 `CONTRACTS_EXIST` + 계약 목록 → `?confirm=true`로 다시 요청 |
| 회차 | `GET/POST /api/novels/{novelId}/chapters` | 회차 목록과 생성 |
| | `PUT /api/novels/{novelId}/chapters/order` | 회차 순서 변경 |
| | `GET/PUT/DELETE /api/chapters/{chapterId}` | 회차 상세, 제목 수정, 삭제 |
| | `PUT /api/chapters/{chapterId}/content` | 자동 저장. `baseUpdatedAt`이 서버 값과 다르면 409 |
| 집필 로그 | `GET /api/writing-logs?from&to&novelId` | 날짜별·작품별 추가/삭제/순증가 (`novelDeleted` 표시) |
| | `GET /api/writing-logs/summary?unit=MONTH\|YEAR&from&to&novelId` | 월별·연도별 집계 (빈 기간은 0) |
| 일정 | `GET/PUT /api/schedule/rules`, `DELETE /api/schedule/rules/{id}` | 정기 휴식 규칙(요일 토글) |
| | `GET/POST /api/schedule/exceptions`, `POST /api/schedule/exceptions/range`, `PUT/DELETE /api/schedule/exceptions/{id}` | 일회성 휴식, 예외 집필일, 기간 휴식(같은 `rangeGroupId`로 묶음) |
| | `DELETE /api/schedule/exceptions/groups/{groupId}` | 기간 휴식 전체 삭제 |
| | `GET/POST /api/schedule/memos`, `PUT/DELETE /api/schedule/memos/{id}` | 날짜별 메모 |
| | `GET /api/schedule/calendar?year&month&novelId&includeNovelMemos` | 월간 캘린더 (일정 유형과 메모). `includeNovelMemos=true`면 전체 범위에 작품별 메모 포함 |
| 버전 | `GET/POST /api/chapters/{chapterId}/versions` | 버전 목록, 수동 버전 저장 |
| | `GET/PUT/DELETE /api/versions/{versionId}`, `POST /api/versions/{versionId}/restore` | 버전 본문, 메모 수정, 삭제, 복원(`baseUpdatedAt` 충돌 검사) |
| 스토리보드 | `GET /api/novels/{novelId}/storyboard?needsCheckOnly`, `GET .../storyboard/needs-check` | 보드 전체(섹션별 항목), 확인 필요 목록 |
| | `POST /api/novels/{novelId}/storyboard/chapters`, `PUT .../chapters/order`, `PUT/DELETE /api/storyboard/chapters/{id}` | 섹션 생성·순서·수정·삭제 |
| | `POST /api/storyboard/chapters/{id}/items`, `PUT .../items/order`, `GET/PUT/DELETE /api/storyboard/items/{id}`, `PUT .../needs-check`, `PUT .../move` | 항목 CRUD, 순서, 확인 필요, 섹션 이동 |
| | `POST/PUT/DELETE /api/storyboard/items/{id}/chapters[/{chapterId}]`, `GET /api/chapters/{chapterId}/storyboard-items` | 원고 회차 연결 |
| | `GET/POST /api/novels/{novelId}/storyboard/relations`, `DELETE /api/storyboard/relations/{id}` | 항목 관계 (CLUE/PAYOFF/RESOLUTION) |
| 캐릭터 | `GET/POST /api/novels/{novelId}/characters`, `PUT .../characters/order`, `GET/PUT/DELETE /api/characters/{id}` | 캐릭터와 추가 항목 값, 목록 순서 |
| | `GET/POST /api/novels/{novelId}/character-fields`, `PUT .../order`, `POST .../apply-template`, `PUT/DELETE /api/character-fields/{id}` | 작품별 추가 항목. 값이 있는 항목의 유형 변경은 409 → `confirm` |
| | `GET/POST /api/character-templates`, `GET/PUT/DELETE /api/character-templates/{id}`, `POST .../copy`, `POST /api/novels/{novelId}/character-templates` | 양식 라이브러리, 복사, 작품 구성을 양식으로 저장 |
| 세계관 | `GET/POST /api/novels/{novelId}/world-settings?category&keyword`, `GET /api/novels/{novelId}/world-categories` | 목록·검색, 사용 중 카테고리 |
| | `GET/PUT/DELETE /api/world-settings/{id}`, `POST /api/world-settings/{id}/relations`, `DELETE /api/world-relations/{id}` | 상세, 관계 |
| 미리보기 프리셋 | `GET/POST /api/preview-presets`, `PUT/DELETE /api/preview-presets/{id}`, `PUT .../{id}/default` | 회원별 플랫폼 프리셋. 없으면 첫 조회 때 기본 5개 생성 |
| 내보내기 | `POST /api/novels/{novelId}/export`, `GET /api/novels/{novelId}/exports` | TXT·DOCX·PDF 단일 파일 또는 회차별 ZIP (format, chapterIds, splitFiles, includeTitles, fileNamePattern, bom, fontFamily, fontSize, lineSpacing, margin*). 최근 이력 20건 |
| 출판사·계약 | `GET/POST /api/publishers?novelId&contractFilter`, `PUT/DELETE /api/publishers/{id}`, `GET/POST /api/contracts`, `PUT/DELETE /api/contracts/{id}` | 회원별 출판사, 계약 라벨. 계약 있는 출판사·정산 있는 계약 삭제는 409 |
| 메일 정리함 | `GET/POST /api/mails`, `GET/PUT/DELETE /api/mails/{id}`, `PATCH /api/mails/{id}/status`, `POST /api/mails/{id}/files`, `GET/DELETE /api/mail-files/{fileId}` | 검색·필터·페이지, 처리 상태, 첨부 파일(멀티파트 `files`) |
| 정산 | `GET/POST /api/settlements`, `PUT/DELETE /api/settlements/{id}`, `PUT .../{id}/payment-status`, `GET /api/settlements/summary?year`, `GET /api/settlements/export`, `GET /api/settlements/contract-options` | 정산 CRUD, 연간 요약, XLSX |
| 에디터 설정 | `GET/PUT /api/members/me/editor-settings` | 글꼴·크기·줄 간격·폭·자동 저장 대기 시간 |
| 백업 | `GET /api/backup`, `POST /api/backup/preview`, `POST /api/backup/restore?restoreSettings` | JSON 전체 백업, 미리 보기, 추가 복원 |
| 목표 | `GET /api/novels/{novelId}/goal` | D-Day, 남은 집필 가능일, 일일 목표, 상태 |
| 습관 | `GET /api/habit?from&to` | 잔디, 현재/최장 스트릭, 통계 |
| 대시보드 | `GET /api/dashboard` | 요약, 작품 진행률, 마감 임박(지연 작품 우선 `important`, `todayRestDay`), 오늘 목표, 습관, 읽기 전용 캘린더, 최근 작업 |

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

배포(Nginx): `frontend`에서 `npm run build` → `dist/` 내용을 Nginx `root` 폴더(예: `/var/www/writerfilm`)에 복사, `./gradlew bootJar`로 만든 jar를 서버에서 실행(8090, 외부에 열지 않음), `deploy/nginx/writerfilm.conf`의 도메인·인증서 경로를 바꿔 설치합니다. 첨부 파일 폴더는 `APP_FILE_ROOT` 환경 변수로 지정하고 백업 대상에 포함합니다.

DB 스키마는 `docs/테이블 sql.txt`(신규 설치용 전체 DDL)를 기준으로 합니다. 기존 DB는 `docs/DB변경_v4.2.sql` → `v4.3` → `v4.4` → `v4.5` → `v4.6` 순서로 변경합니다. 코드에서 DDL을 실행하지 않습니다.

## 6. 관련 문서

- `웹소설_통합_집필_관리_시스템_설계서_v4.7.md`: 기능 요구사항 (13장에 버전별 변경 요약)
- `테이블 sql.txt`: Oracle 전체 DDL (스키마 기준, 한글 ERD 정의서는 v4.2부터 관리하지 않음)
- `DB변경_v4.2.sql` ~ `DB변경_v4.6.sql`: v4.1 DB → v4.2 → v4.3 → v4.4 → v4.5 → v4.6 변경 SQL (순서대로 실행)
- `작업규칙.md`: DB 변경, 의존성 추가, 범위 외 기능은 보고하고 승인을 받음
- `DEVELOPMENT_LOG.md`: 진행 이력과 결정 사항 · `TODO.md`: 남은 작업
- `v3.html`: UI 목업 (NovelStudio Pro v3)
