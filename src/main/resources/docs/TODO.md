# TODO — 남은 작업과 진행 상태

상태: ✅ 완료 · 🔄 진행 중 · ⏳ 대기 · ❓ 결정 필요(승인 대기)

최종 갱신: 2026-12-21

---

## 1. 개발 단계 (설계서 8장)

| 단계 | 기능 | 상태 | 비고 |
|---|---|---|---|
| 1단계 | 개인 인증(최초 계정 설정, 로그인, JWT) | ✅ | |
| 1단계 | 작품·회차 관리 | ✅ | 백엔드만 |
| 1단계 | 자동 저장 및 충돌 감지 | ✅ | 백엔드만. 오프라인 임시 저장은 프론트에서 구현 |
| 1단계 | D-Day, 일일 목표, 휴식일·예외일·날짜 메모 | ✅ | |
| 1단계 | 대시보드 API | ✅ | |
| 1단계 | **프론트엔드 화면** (로그인, 대시보드, 작품/회차, 에디터, 캘린더 탭) | ⏳ | v3.html 목업 참고. 설계서 권장은 TS + Vite + TipTap이지만 현재는 CRA(JS) → 전환할지 결정 필요 |
| 2단계 | 원고 버전 관리 (WRITING_VERSION) | ⏳ | |
| 2단계 | 회차별 스토리보드 + 확인 필요 표시 | ⏳ | |
| 2단계 | 캐릭터·세계관 관리, 캐릭터 속성 양식 | ⏳ | 양식 테이블이 DDL에 없음 (아래 3장) |
| 3단계 | 일별 집필 통계 / 잔디·스트릭 / 진행률 | 🔄 | 기본 API는 있음(`/api/writing-logs`, `/api/habit`). 월별·작품별 그래프용 집계는 아직 없음 |
| 4단계 | TXT / DOCX / PDF 내보내기 | ⏳ | DOCX/PDF 라이브러리 의존성 추가는 승인 필요 |
| 4단계 | 출판사, 메일 정리함, 정산 | ⏳ | 메일 정리함 테이블이 DDL에 없음 (아래 3장) |
| 5단계 | 집중 모드, 모바일 미리보기 프리셋 | ⏳ | |
| 공통 | 환경 설정(에디터, 자동 저장, 스트릭 기준), 백업·복원 | ⏳ | 설정 테이블 필요 (아래 3장) |

## 2. 검증 및 품질

| 항목 | 상태 | 비고 |
|---|---|---|
| 단위 테스트 (글자 수, diff, 날짜 판정, 목표, 스트릭, 정책) | ✅ | 124개 통과 |
| DB 연결 상태에서 Spring 컨텍스트 기동 | ✅ | `WriterfilmApplicationTests` |
| **실제 DB에서 API 시나리오 테스트** | ⏳ | 계정 설정 → 로그인 → 작품/회차 생성 → 자동 저장 → 휴식일 등록 → 목표/대시보드 조회. 테스트 데이터가 DB에 쓰이므로 전용 스키마나 계정에서 진행 권장 |
| `WriterfilmApplicationTests`가 운영 DB 데이터(`login_id='a'`)에 의존 | ⏳ | 테스트용 DB 프로필 분리 검토 |
| CORS 설정 | ⏳ | 지금은 CRA proxy로 개발. 배포 구조(Nginx 프록시)에 맞춰 결정 |
| Thymeleaf 의존성 미사용 | ⏳ | React 프론트라면 제거 검토 (의존성 변경이라 보고 필요) |

## 3. ❓ 승인 필요: 설계서와 DB(DDL) 불일치, DB 변경 후보

작업규칙 1·2에 따라 DB는 **변경하지 않았고**, 코드는 현재 DDL에 맞췄습니다. 승인되면 변경 SQL과 함께 반영하고 설계서 버전을 올립니다.

### 3.1 문서와 DDL이 서로 다른 부분
| # | 항목 | 설계서/ERD | 현재 DDL | 제안 |
|---|---|---|---|---|
| M1 | WRITING_DAY_MEMO 컬럼 | `TARGET_DATE`, `MEMO_CONTENT` (ERD 정의서에는 `NOVEL_ID` 누락) | `MEMO_DATE`, `CONTENT VARCHAR2(2000)` | 문서를 DDL에 맞춰 수정 |
| M2 | STORYBOARD_ITEM.NEEDS_CHECK | `NUMBER(1)` 0/1 | `CHAR(1)` Y/N | 하나로 통일 (2단계 전에) |
| M3 | 메일 정리함 | `PUBLISHER_MAIL`, `PUBLISHER_MAIL_FILE` | `EMAIL_TEMPLATE` (v4.0에서 폐지된 구조) | DDL 교체 (4단계 전에) |
| M4 | 계약 여부 | `PUBLISHER`에 플래그를 두지 않고 계약 데이터로 판단, `CONTRACT_STATUS` 필요 | `PUBLISHER.IS_CONTRACTED` 있음, `CONTRACT_STATUS` 없음 | DDL 수정 (4단계 전에) |
| M5 | 캐릭터 속성 양식 | `CHARACTER_SHEET_TEMPLATE(_FIELD)` | 없음 | 테이블 추가 (2단계 전에) |
| M6 | CHARACTER 기본 항목 | 성별, 외모, 성격, 직업, 능력, 특징, 배경 | 이름, 나이, 키, 몸무게만 있음 | 컬럼 추가 검토 |
| M7 | MOBILE_PREVIEW_PRESET 컬럼명 | `INDENT_SIZE_PX`, `HORIZONTAL_PADDING_PX`, `IS_DEFAULT` NUMBER | `INDENT_PX`, `PADDING_X_PX`, `CHAR(1)` | 문서를 DDL에 맞춰 수정 |
| M8 | NOVEL 상태 값 | 정의 없음 | CHECK 제약 없음 | 설계서에 `PLANNING/WRITING/PAUSED/COMPLETED` 명시 |

### 3.2 기능을 완성하려면 DB가 필요한 항목
| # | 항목 | 현재 처리 | 필요한 변경(예시) |
|---|---|---|---|
| N1 | VARCHAR2 길이가 BYTE 단위라 한글이 약 1/3만 들어감 (TITLE 200 → 한글 약 66자, PENNAME 20 → 약 6자) | 바이트 기준으로 검증해 400 반환 | `ALTER TABLE NOVEL MODIFY (TITLE VARCHAR2(200 CHAR));` 등 `CHAR` 단위로 변경 |
| N2 | 사용자 설정: 최소 집필량(기본 100자), 공백 포함/제외, 마감일 포함 여부, 주말 제외 옵션 | 상수와 기본값으로 고정 | `MEMBER_SETTING` 테이블 또는 MEMBER 컬럼 추가 |
| N3 | 요일 규칙에 적용 기간이 없어 규칙을 바꾸면 과거 통계도 다시 계산됨 (5.3 "종료된 일정 통계 보존"과 충돌) | 현재 규칙을 과거에도 적용 | `WRITING_DAY_RULE`에 `EFFECTIVE_FROM/TO` 추가 또는 통계 스냅샷 |
| N4 | 작품을 삭제하면 `WRITING_LOG`가 CASCADE로 삭제되어 잔디·스트릭 기록이 사라짐 | DDL 그대로 | 의도된 동작인지 확인 필요. 보존하려면 FK 정책 변경 또는 작품 소프트 삭제 |
| N5 | 계약이 있는 작품은 삭제 불가 (`PUBLISHER_CONTRACT` FK에 CASCADE 없음) | 409와 안내 메시지 | 정책 확인(계약을 먼저 정리할지) |
| N6 | 중복 방지 유니크 제약 없음: 활성 예외(범위+날짜), 활성 규칙(범위+요일), 집필 로그(작품+회차+날짜) | 서비스에서 검증. 동시 요청 시 중복 가능하지만 결과에는 영향 없음 | 함수 기반 유니크 인덱스 추가 |
| N7 | 전체 공통 일정과 메모(`NOVEL_ID NULL`)에 MEMBER_ID가 없음 | 단일 사용자라 문제 없음 | 다중 사용자로 확장할 때 `MEMBER_ID` 추가 |
