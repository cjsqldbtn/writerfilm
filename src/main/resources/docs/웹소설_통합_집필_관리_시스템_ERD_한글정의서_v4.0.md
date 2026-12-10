# 데이터베이스 ERD 한글 정의서 (Oracle 11g 기준)

문서 버전: 4.0

본 문서는 **웹소설 작가를 위한 통합 집필 관리 시스템 설계서(v4.0)**의 ERD를 구성하는 모든 테이블(엔티티), 컬럼(속성), 제약조건 및 테이블 간 관계를 한글로 정리한 명세서입니다.

---

## 1. 엔티티(테이블) 전체 요약

| 영문 테이블명 | 한글 테이블명 | 도메인 분류 | 주요 역할 |
| :--- | :--- | :--- | :--- |
| `MEMBER` | 회원(사용자) | 회원 및 인증 | 단일 개인 작가 계정 정보 관리 |
| `MOBILE_PREVIEW_PRESET` | 모바일 미리보기 프리셋 | 환경 설정 | 연재 플랫폼별 모바일 뷰어 스타일 설정 저장 |
| `NOVEL` | 작품 | 작품 관리 | 웹소설 기본 정보, 목표 글자 수, 마감일 관리 |
| `CHAPTER` | 원고 회차 | 집필 관리 | 회차별 본문(CLOB), 제목, 글자 수 관리 |
| `WRITING_VERSION` | 원고 버전 | 버전 관리 | 회차 원고의 스냅샷, 변경 이력 및 복원용 데이터 |
| `STORYBOARD_CHAPTER` | 스토리보드 챕터 | 기획 관리 | 이야기를 구성하는 큰 흐름(부/장) 구분 |
| `STORYBOARD_ITEM` | 스토리보드 항목 | 기획 관리 | 사건, 복선, 인물 변화 등 개별 기획 및 확인 필요 상태 |
| `STORYBOARD_ITEM_CHAPTER` | 스토리보드-회차 연결 | 기획 관리 | 스토리보드 항목과 실제 원고 회차의 다대다(N:M) 매핑 |
| `STORYBOARD_ITEM_RELATION` | 스토리보드 항목 관계 | 기획 관리 | 복선 설정-단서-회수 등 기획 항목 간의 논리적 연결 |
| `WRITING_LOG` | 집필 활동 로그 | 일정 및 통계 | 일자·회차별 추가/삭제 글자 수 기록 (잔디/통계 산출) |
| `WRITING_DAY_RULE` | 반복 집필/휴식 규칙 | 일정 및 통계 | 매주 요일 단위로 반복되는 정기 휴무/집필 규칙 |
| `WRITING_DAY_EXCEPTION` | 특정일 집필/휴식 예외 | 일정 및 통계 | 특정 날짜의 일회성 휴식일, 기간 휴재, 예외 근무일 |
| `CHARACTER` | 캐릭터 기본 정보 | 설정 관리 | 작품별 등장인물의 기본 프로필 정보 |
| `CHARACTER_FIELD` | 캐릭터 사용자 정의 항목 | 설정 관리 | 작가가 작품별로 자유롭게 추가한 캐릭터 속성 정의 |
| `CHARACTER_FIELD_VALUE` | 캐릭터 사용자 정의 값 | 설정 관리 | 각 캐릭터별 사용자 정의 항목에 입력된 실제 값 |
| `CHARACTER_SHEET_TEMPLATE` | 캐릭터 속성 양식 | 설정 관리 | 여러 작품에서 재사용할 캐릭터 속성 구성 |
| `CHARACTER_SHEET_TEMPLATE_FIELD` | 캐릭터 속성 양식 항목 | 설정 관리 | 저장된 양식에 포함된 속성 정의 |
| `WORLD_SETTING` | 세계관 설정 | 설정 관리 | 국가, 장소, 종족, 마법 체계, 사건 등 세계관 데이터 |
| `WORLD_RELATION` | 세계관 관계 | 설정 관리 | 세계관 설정 요소 간의 상호 관계(소속, 적대, 원인 등) |
| `PUBLISHER` | 출판사 | 출판사 및 정산 | 거래 및 투고 대상 출판사 기본 정보 |
| `PUBLISHER_MAIL` | 출판사 메일 기록 | 출판사 및 정산 | 출판사 및 작품별 메일 정보와 메모 관리 |
| `PUBLISHER_MAIL_FILE` | 메일 첨부 파일 | 출판사 및 정산 | 메일 기록에 업로드한 파일의 메타데이터 관리 |
| `PUBLISHER_CONTRACT` | 출판 계약 | 출판사 및 정산 | 작품과 출판사 간의 계약 조건 및 인세(배분) 비율 |
| `SETTLEMENT` | 정산 내역 | 출판사 및 정산 | 월별 매출, 공제액, 실수령액 및 지급 상태 관리 |
| `EXPORT_HISTORY` | 원고 내보내기 이력 | 내보내기 | TXT, DOCX, PDF 파일 생성 및 다운로드 이력 |

---

## 2. 테이블 간 관계(Relationship) 한글 정리

ERD에 정의된 테이블 간의 연결 관계와 기수성(1:N, N:M)은 다음과 같습니다.

### 2.1 회원 및 설정 영역
* **회원(`MEMBER`) 1 : N 작품(`NOVEL`)**: 한 명의 작가는 여러 개의 웹소설 작품을 소유하고 관리합니다.
* **회원(`MEMBER`) 1 : N 모바일 미리보기 프리셋(`MOBILE_PREVIEW_PRESET`)**: 한 명의 작가는 여러 연재 플랫폼(카카오페이지, 네이버 시리즈 등)의 뷰어 설정을 저장할 수 있습니다.

### 2.2 작품 및 집필 영역
* **작품(`NOVEL`) 1 : N 원고 회차(`CHAPTER`)**: 하나의 작품은 여러 개의 연재 회차(1화, 2화...)를 포함합니다.
* **원고 회차(`CHAPTER`) 1 : N 원고 버전(`WRITING_VERSION`)**: 하나의 회차 원고는 수정 시점마다 여러 개의 백업 버전을 가질 수 있습니다.

### 2.3 스토리보드(기획) 영역
* **작품(`NOVEL`) 1 : N 스토리보드 챕터(`STORYBOARD_CHAPTER`)**: 하나의 작품은 기획 단계에서 여러 개의 큰 챕터로 나뉩니다.
* **스토리보드 챕터(`STORYBOARD_CHAPTER`) 1 : N 스토리보드 항목(`STORYBOARD_ITEM`)**: 하나의 챕터 아래에는 여러 개의 세부 사건/복선 항목이 포함됩니다.
* **스토리보드 항목(`STORYBOARD_ITEM`) N : M 원고 회차(`CHAPTER`)** *(중간 테이블: `STORYBOARD_ITEM_CHAPTER`)*:
  * 하나의 스토리보드 항목은 여러 원고 회차에 걸쳐 등장할 수 있고, 하나의 원고 회차에도 여러 스토리보드 항목이 반영될 수 있습니다.
* **스토리보드 항목(`STORYBOARD_ITEM`) N : M 스토리보드 항목(`STORYBOARD_ITEM`)** *(중간 테이블: `STORYBOARD_ITEM_RELATION`)*:
  * 자기 참조(Self-Referencing) 다대다 관계로, 원본 항목(`source`)과 대상 항목(`target`)을 연결하여 '복선 설정 → 단서 → 회수' 흐름을 표현합니다.

### 2.4 일정 및 통계 영역
* **작품(`NOVEL`) 1 : N 집필 활동 로그(`WRITING_LOG`)**: 작품별로 일자별 집필량 기록이 누적됩니다.
* **원고 회차(`CHAPTER`) 1 : N 집필 활동 로그(`WRITING_LOG`)**: 어떤 회차에서 글자 수가 증감했는지 추적합니다.
* **작품(`NOVEL`) 1 : N 반복 집필/휴식 규칙(`WRITING_DAY_RULE`)**: 작품별 정기 요일 휴식 규칙을 가집니다. *(단, `novel_id`가 NULL인 경우 전체 작품 공통 규칙으로 동작합니다.)*
* **작품(`NOVEL`) 1 : N 특정일 집필/휴식 예외(`WRITING_DAY_EXCEPTION`)**: 작품별 특정 날짜의 휴식일 또는 예외 집필일을 가집니다. *(단, `novel_id`가 NULL인 경우 전체 작품 공통 예외로 동작합니다.)*

### 2.5 캐릭터 및 세계관 영역
* **작품(`NOVEL`) 1 : N 캐릭터(`CHARACTER`)**: 하나의 작품에는 여러 명의 등장인물이 존재합니다.
* **작품(`NOVEL`) 1 : N 캐릭터 사용자 정의 항목(`CHARACTER_FIELD`)**: 작품에 적용된 캐릭터 커스텀 속성을 정의합니다.
* **회원(`MEMBER`) 1 : N 캐릭터 속성 양식(`CHARACTER_SHEET_TEMPLATE`)**: 작가는 여러 재사용 양식을 저장할 수 있습니다.
* **캐릭터(`CHARACTER`) 1 : N 캐릭터 사용자 정의 값(`CHARACTER_FIELD_VALUE`)** 및 **항목 정의(`CHARACTER_FIELD`) 1 : N 값(`CHARACTER_FIELD_VALUE`)**: 캐릭터별 실제 속성 값을 저장합니다.
* **캐릭터 속성 양식(`CHARACTER_SHEET_TEMPLATE`) 1 : N 양식 항목(`CHARACTER_SHEET_TEMPLATE_FIELD`)**: 재사용할 속성 구성을 보관합니다. 작품에 적용할 때는 양식 항목을 작품 전용 `CHARACTER_FIELD`로 복사하여 이후 원본 양식 변경이 기존 작품에 자동 전파되지 않게 합니다.
* **작품(`NOVEL`) 1 : N 세계관 설정(`WORLD_SETTING`)**: 하나의 작품에는 국가, 세력, 사건 등 여러 세계관 문서가 존재합니다.
* **세계관 설정(`WORLD_SETTING`) N : M 세계관 설정(`WORLD_SETTING`)** *(중간 테이블: `WORLD_RELATION`)*:
  * 출발 설정(`source`)과 대상 설정(`target`)을 연결하여 세계관 요소 간의 관계(동맹, 적대, 하위 지역 등)를 표현합니다.

### 2.6 출판사, 정산 및 내보내기 영역
* **출판사(`PUBLISHER`) 1 : N 메일 기록(`PUBLISHER_MAIL`)**: 출판사와 주고받은 메일 관련 기록을 보관합니다.
* **작품(`NOVEL`) 1 : N 메일 기록(`PUBLISHER_MAIL`)**: 작품에 연결된 메일 기록을 조회합니다. `novel_id`가 NULL이면 특정 작품에 귀속되지 않는 공통 기록입니다.
* **메일 기록(`PUBLISHER_MAIL`) 1 : N 첨부 파일(`PUBLISHER_MAIL_FILE`)**: 하나의 메일 기록에 여러 파일을 첨부할 수 있습니다.
* **작품(`NOVEL`) 1 : N 출판 계약(`PUBLISHER_CONTRACT`)** 및 **출판사(`PUBLISHER`) 1 : N 출판 계약(`PUBLISHER_CONTRACT`)**: 특정 작품과 출판사 간의 계약 정보를 연결합니다.
* **출판 계약(`PUBLISHER_CONTRACT`) 1 : N 정산 내역(`SETTLEMENT`)**: 하나의 계약을 기준으로 매월 정산 내역이 생성됩니다.
* **작품(`NOVEL`) 1 : N 원고 내보내기 이력(`EXPORT_HISTORY`)**: 작품별로 생성된 DOCX, PDF, TXT 파일 내보내기 기록을 남깁니다.

---

## 3. 테이블별 상세 컬럼(속성) 한글 명세

### 3.1 회원 및 환경 설정

#### ① `MEMBER` (회원)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `member_id` | 회원 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 사용자 식별자 |
| `login_id` | 로그인 아이디 | `VARCHAR2` | UK | 개인 작가 로그인용 ID |
| `password_hash` | 암호화된 비밀번호 | `VARCHAR2` | - | 단방향 해시(BCrypt 등) 처리된 비밀번호 |

#### ② `MOBILE_PREVIEW_PRESET` (모바일 미리보기 프리셋)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `preset_id` | 프리셋 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 설정 식별자 |
| `member_id` | 회원 고유번호 | `NUMBER` | FK | 설정을 소유한 회원 ID (`MEMBER` 참조) |
| `platform_name` | 플랫폼명 | `VARCHAR2` | - | 카카오페이지, 네이버 시리즈, 문피아 등 |
| `viewport_width_px` | 화면 가로 폭(px) | `NUMBER` | - | 모바일 기기 가로 해상도 (예: 360, 375, 390) |
| `font_size_px` | 글자 표시 크기(px) | `NUMBER` | - | 본문 텍스트 크기 (예: 15, 16, 17) |
| `line_height` | 기본 줄 간격 | `NUMBER` | - | 행간 배수 또는 높이 값 (예: 1.6, 1.75) |
| `paragraph_gap_px` | 문단 간격(px) | `NUMBER` | - | 문단과 문단 사이의 하단 여백 |
| `indent_size_px` | 들여쓰기 크기(px) | `NUMBER` | - | 문단 첫 줄 들여쓰기 너비 |
| `horizontal_padding_px` | 좌우 여백(px) | `NUMBER` | - | 모바일 화면 본문 좌우 패딩 값 |
| `theme_mode` | 화면 테마 모드 | `VARCHAR2` | - | 뷰어 배경/글자 색상 테마 (LIGHT, SEPIA, DARK) |
| `is_default` | 기본 프리셋 여부 | `NUMBER` | - | 미리보기 진입 시 기본 선택 여부 (1: 기본, 0: 일반) |
| `display_order` | 표시 순서 | `NUMBER` | - | 프리셋 목록 정렬 순서 |

---

### 3.2 작품, 원고 및 버전 관리

#### ③ `NOVEL` (작품)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `novel_id` | 작품 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 작품 식별자 |
| `member_id` | 회원 고유번호 | `NUMBER` | FK | 작가 ID (`MEMBER` 참조) |
| `title` | 작품 제목 | `VARCHAR2` | - | 웹소설 제목 |
| `target_word_count` | 목표 글자 수 | `NUMBER` | - | 완결 또는 목표 지점까지의 총 목표 글자 수 |
| `deadline` | 마감일 | `DATE` | - | 목표 달성 마감 예정일 |
| `status` | 연재 상태 | `VARCHAR2` | - | 기획중, 연재중, 휴재, 완결 등 작품 상태 |

#### ④ `CHAPTER` (원고 회차)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `chapter_id` | 회차 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 회차 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 소속 작품 ID (`NOVEL` 참조) |
| `chapter_no` | 회차 번호 | `NUMBER` | - | 1화, 2화 등 회차 순번 |
| `title` | 회차 소제목 | `VARCHAR2` | - | 각 회차의 제목 |
| `content` | 원고 본문 | `CLOB` | - | 리치 텍스트 에디터로 작성된 대용량 본문 데이터 |
| `word_count` | 현재 글자 수 | `NUMBER` | - | 해당 회차의 실시간 글자 수 |
| `updated_at` | 최종 수정일시 | `TIMESTAMP` | - | 자동 저장 또는 수동 저장이 발생한 마지막 시각 |

#### ⑤ `WRITING_VERSION` (원고 버전)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `version_id` | 버전 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 버전 스냅샷 식별자 |
| `chapter_id` | 회차 고유번호 | `NUMBER` | FK | 대상 회차 ID (`CHAPTER` 참조) |
| `content` | 버전 원고 본문 | `CLOB` | - | 해당 시점에 백업된 원고 전체 내용 |
| `word_count` | 버전 글자 수 | `NUMBER` | - | 백업 시점의 글자 수 |
| `version_type` | 버전 생성 유형 | `VARCHAR2` | - | 자동 백업(AUTO), 수동 저장(MANUAL), 복원(RESTORE) |
| `version_memo` | 버전 메모 | `VARCHAR2` | - | 작가가 남긴 수정 사유 또는 메모 |
| `content_hash` | 본문 해시값 | `VARCHAR2` | - | 중복 버전 생성을 방지하기 위한 본문 해시 |
| `created_at` | 버전 생성일시 | `TIMESTAMP` | - | 스냅샷이 저장된 시각 |

---

### 3.3 스토리보드(기획)

#### ⑥ `STORYBOARD_CHAPTER` (스토리보드 챕터)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `storyboard_chapter_id` | 스토리보드 챕터 ID | `NUMBER` | PK | 시퀀스로 생성되는 기획 챕터 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 소속 작품 ID (`NOVEL` 참조) |
| `chapter_order` | 챕터 정렬 순서 | `NUMBER` | - | 스토리보드 내 챕터 표시 순서 |
| `title` | 챕터 제목 | `VARCHAR2` | - | 기획 구간의 이름 (예: 1부 아카데미 입학편) |

#### ⑦ `STORYBOARD_ITEM` (스토리보드 항목)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `item_id` | 스토리 항목 ID | `NUMBER` | PK | 시퀀스로 생성되는 개별 기획 항목 식별자 |
| `storyboard_chapter_id` | 스토리보드 챕터 ID | `NUMBER` | FK | 상위 스토리보드 챕터 ID (`STORYBOARD_CHAPTER` 참조) |
| `item_type` | 항목 유형 | `VARCHAR2` | - | 사건, 복선, 회수, 인물 변화, 기타 구분 |
| `title` | 항목 제목 | `VARCHAR2` | - | 기획 요소의 요약 제목 |
| `content` | 상세 설명 | `CLOB` | - | 사건 전개 및 복선에 대한 세부 기획 내용 |
| `status` | 진행 상태 | `VARCHAR2` | - | 기획, 집필 중, 완료 등 진행 상태 |
| `needs_check` | 확인 필요 여부 | `NUMBER` | - | 재확인/검수 필요 플래그 (`1`: 확인 필요/붉게 표시, `0`: 정상) |
| `display_order` | 항목 표시 순서 | `NUMBER` | - | 챕터 내 스토리 항목 정렬 순서 |

#### ⑧ `STORYBOARD_ITEM_CHAPTER` (스토리보드-회차 연결)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `item_chapter_id` | 연결 고유번호 | `NUMBER` | PK | N:M 매핑 테이블 기본 키 |
| `item_id` | 스토리 항목 ID | `NUMBER` | FK | 연결된 스토리보드 항목 (`STORYBOARD_ITEM` 참조) |
| `chapter_id` | 회차 고유번호 | `NUMBER` | FK | 연결된 실제 원고 회차 (`CHAPTER` 참조) |
| `link_role` | 연결 역할 | `VARCHAR2` | - | 해당 회차에서의 역할 (설정, 단서, 회수, 관련 회차 등) |
| `created_at` | 연결 생성일시 | `TIMESTAMP` | - | 항목과 회차를 연결한 시각 |

#### ⑨ `STORYBOARD_ITEM_RELATION` (스토리보드 항목 간 관계)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `relation_id` | 관계 고유번호 | `NUMBER` | PK | 기획 항목 간 관계 식별자 |
| `source_item_id` | 선행 항목 ID | `NUMBER` | FK | 원인이 되는 스토리 항목 (`STORYBOARD_ITEM` 참조) |
| `target_item_id` | 후행 항목 ID | `NUMBER` | FK | 결과가 되는 스토리 항목 (`STORYBOARD_ITEM` 참조) |
| `relation_type` | 관계 유형 | `VARCHAR2` | - | 단서 연결(CLUE), 복선 회수(PAYOFF) 등 관계 종류 |

---

### 3.4 일정, 휴식일 및 집필 통계

#### ⑩ `WRITING_LOG` (집필 활동 로그)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `log_id` | 로그 고유번호 | `NUMBER` | PK | 집필 이력 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 집필한 작품 ID (`NOVEL` 참조) |
| `chapter_id` | 회차 고유번호 | `NUMBER` | FK | 집필한 회차 ID (`CHAPTER` 참조) |
| `writing_date` | 집필 날짜 | `DATE` | - | 집필 활동이 발생한 기준 일자 |
| `added_count` | 추가된 글자 수 | `NUMBER` | - | 해당 일자에 새로 작성(증가)한 글자 수 |
| `deleted_count` | 삭제된 글자 수 | `NUMBER` | - | 해당 일자에 퇴고/삭제로 줄어든 글자 수 |

#### ⑪ `WRITING_DAY_RULE` (반복 집필/휴식 규칙)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `rule_id` | 규칙 고유번호 | `NUMBER` | PK | 반복 요일 규칙 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 적용 대상 작품 ID (NULL이면 전체 작품 공통 적용) |
| `day_of_week` | 요일 번호 | `NUMBER` | - | 매주 반복될 요일 (예: 1=월요일 ~ 7=일요일) |
| `day_type` | 일정 유형 | `VARCHAR2` | - | 휴식일(`REST`) 또는 집필일(`WORK`) 구분 |
| `memo` | 규칙 메모 | `VARCHAR2` | - | 정기 휴무 사유 등 메모 |
| `is_active` | 활성화 여부 | `NUMBER` | - | 규칙 사용 여부 (`1`: 활성, `0`: 비활성) |

#### ⑫ `WRITING_DAY_EXCEPTION` (특정일 집필/휴식 예외)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `exception_id` | 예외 고유번호 | `NUMBER` | PK | 특정 날짜 예외 일정 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 적용 대상 작품 ID (NULL이면 전체 작품 공통 적용) |
| `target_date` | 적용 대상 날짜 | `DATE` | - | 일회성 휴식 또는 예외 근무를 적용할 특정 날짜 |
| `day_type` | 일정 유형 | `VARCHAR2` | - | 휴식일(`REST`) 또는 예외 집필일(`WORK`) 구분 |
| `reason` | 사유 분류 | `VARCHAR2` | - | 개인 일정, 건강, 여행, 휴재 등 사유 |
| `memo` | 상세 메모 | `VARCHAR2` | - | 예외 일정에 대한 세부 기록 |
| `is_active` | 활성화 여부 | `NUMBER` | - | 예외 일정 유효 여부 (`1`: 활성, `0`: 비활성) |

---

### 3.5 캐릭터 및 세계관 설정

#### ⑬ `CHARACTER` (캐릭터 기본 정보)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `character_id` | 캐릭터 고유번호 | `NUMBER` | PK | 등장인물 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 등장 작품 ID (`NOVEL` 참조) |
| `name` | 이름 | `VARCHAR2` | - | 캐릭터 이름 |
| `age` | 나이 | `NUMBER` | - | 캐릭터 연령 |
| `height` | 키(신장) | `NUMBER` | - | 캐릭터 신장 수치 |
| `weight` | 몸무게(체중) | `NUMBER` | - | 캐릭터 체중 수치 |

#### ⑭ `CHARACTER_FIELD` (캐릭터 사용자 정의 항목)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `field_id` | 항목 정의 ID | `NUMBER` | PK | 커스텀 속성 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 해당 항목을 사용하는 작품 ID (`NOVEL` 참조) |
| `field_name` | 항목명 | `VARCHAR2` | - | 작가가 추가한 항목 이름 (예: 소속 길드, 주무기) |
| `field_type` | 데이터 형식 | `VARCHAR2` | - | 텍스트, 숫자, 날짜, 선택형 등 입력 타입 |
| `display_order` | 표시 순서 | `NUMBER` | - | 캐릭터 시트 내 항목 노출 순서 |

#### ⑮ `CHARACTER_FIELD_VALUE` (캐릭터 사용자 정의 값)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `value_id` | 값 고유번호 | `NUMBER` | PK | 캐릭터별 커스텀 값 식별자 |
| `character_id` | 캐릭터 고유번호 | `NUMBER` | FK | 대상 캐릭터 ID (`CHARACTER` 참조) |
| `field_id` | 항목 정의 ID | `NUMBER` | FK | 대상 항목 정의 ID (`CHARACTER_FIELD` 참조) |
| `field_value` | 입력된 값 | `CLOB` | - | 해당 캐릭터의 커스텀 항목에 작성된 내용 |

#### ⑯ `CHARACTER_SHEET_TEMPLATE` (캐릭터 속성 양식)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `template_id` | 양식 고유번호 | `NUMBER` | PK | 시퀀스로 생성되는 양식 식별자 |
| `member_id` | 회원 고유번호 | `NUMBER` | FK | 양식 소유자 (`MEMBER` 참조) |
| `template_name` | 양식명 | `VARCHAR2(100)` | - | 작가가 지정한 양식 이름 |
| `description` | 양식 설명 | `VARCHAR2(1000)` | - | 양식 용도 및 설명 |
| `created_at` | 생성일시 | `TIMESTAMP` | - | 양식 생성 시각 |
| `updated_at` | 수정일시 | `TIMESTAMP` | - | 마지막 수정 시각 |

#### ⑰ `CHARACTER_SHEET_TEMPLATE_FIELD` (캐릭터 속성 양식 항목)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `template_field_id` | 양식 항목 ID | `NUMBER` | PK | 양식 내 속성 식별자 |
| `template_id` | 양식 고유번호 | `NUMBER` | FK | 소속 양식 (`CHARACTER_SHEET_TEMPLATE` 참조) |
| `field_name` | 속성명 | `VARCHAR2(100)` | - | 예: 마나량, 소속, 무기 |
| `field_type` | 입력 타입 | `VARCHAR2(30)` | - | TEXT, TEXTAREA, NUMBER, DATE, SELECT, CHECKBOX 등 |
| `is_required` | 필수 여부 | `NUMBER(1)` | - | 필수 입력이면 1 |
| `help_text` | 도움말 | `VARCHAR2(500)` | - | 속성 입력 안내 |
| `options_data` | 선택지 데이터 | `CLOB` | - | 선택형 필드의 선택지. 서버에서 형식 검증 |
| `display_order` | 표시 순서 | `NUMBER` | - | 양식 내 속성 순서 |

#### ⑱ `WORLD_SETTING` (세계관 설정)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `setting_id` | 세계관 설정 ID | `NUMBER` | PK | 세계관 항목 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 소속 작품 ID (`NOVEL` 참조) |
| `category` | 카테고리 | `VARCHAR2` | - | 국가/지역, 장소, 종족, 세력, 역사, 마법 체계 등 |
| `title` | 설정 제목 | `VARCHAR2` | - | 세계관 요소 이름 |
| `content` | 상세 내용 | `CLOB` | - | 세계관 설정에 대한 상세 설명 |

#### ⑰ `WORLD_RELATION` (세계관 관계)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `relation_id` | 관계 고유번호 | `NUMBER` | PK | 세계관 요소 간 관계 식별자 |
| `source_setting_id` | 주체 설정 ID | `NUMBER` | FK | 관계의 기준이 되는 세계관 요소 (`WORLD_SETTING` 참조) |
| `target_setting_id` | 대상 설정 ID | `NUMBER` | FK | 연결되는 상대 세계관 요소 (`WORLD_SETTING` 참조) |
| `relation_type` | 관계 유형 | `VARCHAR2` | - | 적대, 동맹, 소속 지역, 파생 사건 등 관계 성격 |

---

### 3.6 출판사, 정산 및 내보내기

#### ⑱ `PUBLISHER` (출판사)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `publisher_id` | 출판사 고유번호 | `NUMBER` | PK | 출판사 식별자 |
| `publisher_name` | 출판사명 | `VARCHAR2` | - | 출판사 또는 에이전시 이름 |
| `email` | 대표 이메일 | `VARCHAR2` | - | 투고 및 담당자 연락용 이메일 주소 |

#### `PUBLISHER_MAIL` (출판사 메일 기록)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `mail_id` | 메일 기록 고유번호 | `NUMBER` | PK | 메일 기록 식별자 |
| `publisher_id` | 출판사 고유번호 | `NUMBER` | FK | 관련 출판사 (`PUBLISHER` 참조) |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK/NULL | 작품별 기록이면 작품 ID, 공통 기록이면 NULL |
| `contact_name` | 담당자명 | `VARCHAR2(100)` | - | 담당자 또는 부서명 |
| `email_address` | 이메일 주소 | `VARCHAR2(320)` | - | 해당 메일의 발신자/수신자 주소 |
| `mail_type` | 메일 유형 | `VARCHAR2(30)` | - | 투고, 회신, 계약, 수정 요청, 정산, 기타 |
| `direction` | 수발신 구분 | `VARCHAR2(10)` | - | INBOUND 또는 OUTBOUND |
| `subject` | 메일 제목 | `VARCHAR2(500)` | - | 메일 제목 또는 기록 제목 |
| `mail_at` | 메일 일시 | `TIMESTAMP` | - | 수신/발신 일시 |
| `process_status` | 처리 상태 | `VARCHAR2(30)` | - | 확인 전, 확인 완료, 후속 조치 필요 등 |
| `memo` | 메모 | `CLOB` | - | 메일 요약 및 후속 조치 |

#### `PUBLISHER_MAIL_FILE` (메일 첨부 파일)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `mail_file_id` | 파일 고유번호 | `NUMBER` | PK | 첨부 파일 식별자 |
| `mail_id` | 메일 기록 고유번호 | `NUMBER` | FK | 소속 메일 기록 (`PUBLISHER_MAIL` 참조) |
| `original_file_name` | 원본 파일명 | `VARCHAR2(255)` | - | 업로드 당시 파일명 |
| `stored_file_key` | 저장 파일 키 | `VARCHAR2(500)` | - | 서버 파일 저장소의 UUID 기반 키/경로 |
| `content_type` | MIME 타입 | `VARCHAR2(150)` | - | 서버에서 검증한 파일 MIME 타입 |
| `file_size` | 파일 크기(Byte) | `NUMBER` | - | 업로드 파일 크기 |
| `uploaded_at` | 업로드 일시 | `TIMESTAMP` | - | 파일 등록 시각 |

#### ⑳ `PUBLISHER_CONTRACT` (출판 계약)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `contract_id` | 계약 고유번호 | `NUMBER` | PK | 작품-출판사 계약 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 계약 대상 작품 ID (`NOVEL` 참조) |
| `publisher_id` | 출판사 고유번호 | `NUMBER` | FK | 계약 체결 출판사 ID (`PUBLISHER` 참조) |
| `royalty_rate` | 작가 수익 배분율 | `NUMBER` | - | 인세 비율(%) |
| `contract_date` | 계약 체결일 | `DATE` | - | 출판 계약을 맺은 날짜 |
| `contract_status` | 계약 상태 | `VARCHAR2(20)` | - | NEGOTIATING(협의 중), ACTIVE(유효), ENDED(종료), CANCELLED(해지) |
| `contract_end_date` | 계약 종료일 | `DATE` | - | 계약 종료 또는 만료일 |

#### ㉑ `SETTLEMENT` (정산 내역)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `settlement_id` | 정산 고유번호 | `NUMBER` | PK | 월별 정산 내역 식별자 |
| `contract_id` | 계약 고유번호 | `NUMBER` | FK | 정산 기준 계약 ID (`PUBLISHER_CONTRACT` 참조) |
| `settlement_month` | 정산 대상 월 | `VARCHAR2` | - | 정산 기준 연월 (예: `2026-11`) |
| `gross_amount` | 총매출액 | `NUMBER` | - | 플랫폼 정산 전 또는 세전 총 발생 매출 |
| `deduction_amount` | 공제액 | `NUMBER` | - | 출판사 수수료, 원천징수세 등 공제 금액 |
| `net_amount` | 실수령액 | `NUMBER` | - | 작가에게 실제 지급되는 정산 금액 |
| `payment_status` | 지급 상태 | `VARCHAR2` | - | 정산 예정, 지급 완료, 보류 등 상태 |

#### ㉒ `EXPORT_HISTORY` (원고 내보내기 이력)
| 영문 컬럼명 | 한글 컬럼명 | Oracle 데이터 타입 | 키 구분 | 설명 |
| :--- | :--- | :--- | :--- | :--- |
| `export_id` | 내보내기 이력 ID | `NUMBER` | PK | 파일 변환 및 출력 이력 식별자 |
| `novel_id` | 작품 고유번호 | `NUMBER` | FK | 내보내기 대상 작품 ID (`NOVEL` 참조) |
| `file_type` | 파일 형식 | `VARCHAR2` | - | 출력 포맷 (`TXT`, `DOCX`, `PDF`) |
| `file_path` | 저장 파일 경로 | `VARCHAR2` | - | 서버 파일 저장소 내 생성된 파일 위치 |
| `created_at` | 생성일시 | `TIMESTAMP` | - | 원고 파일을 변환/생성한 시각 |

## 4. v4.0 추가 설계 원칙

### 4.1 캐릭터 속성 양식 재사용

- 속성 양식은 회원이 소유하며 여러 작품에서 재사용할 수 있습니다.
- 양식을 작품에 적용할 때는 양식 항목을 해당 작품의 `CHARACTER_FIELD`로 복사합니다.
- 따라서 양식 원본을 수정해도 이미 적용된 작품의 필드 정의는 자동 변경되지 않습니다.
- 기존 작품에 변경을 반영할 때는 사용자가 명시적으로 재적용/동기화를 선택해야 합니다.
- 기존 캐릭터 값이 존재하는 속성을 삭제하거나 타입을 변경할 때는 데이터 손실 가능성을 안내합니다.

### 4.2 출판사 메일 정리함

- 메일 정리함은 이메일 본문 템플릿이 아니라, 메일 관련 메타데이터와 업로드 파일을 보관하는 기록 기능입니다.
- `PUBLISHER_MAIL.NOVEL_ID`가 NULL이면 특정 작품에 연결되지 않은 공통 기록이며, 값이 있으면 해당 작품 상세 화면에서도 조회할 수 있습니다.
- 파일 원본은 서버 파일 저장소에 두고 DB에는 저장 키와 메타데이터를 보관합니다.
- 한 메일 기록에 여러 파일을 연결할 수 있습니다.
- 실제 메일 자동 수집/발송은 초기 범위에 포함하지 않습니다.

### 4.3 계약 출판사 표시 및 필터

- 계약 여부는 출판사 자체의 고정 속성이 아니라 **작품-출판사 조합**에 따라 판단합니다.
- `PUBLISHER_CONTRACT.CONTRACT_STATUS`를 기준으로 협의 중, 계약 유효, 종료, 해지 등을 구분합니다.
- 작품별 출판사 목록과 메일 정리함에서 계약 상태를 필터링합니다.
- `ACTIVE` 계약이 있는 작품-출판사 조합에는 `계약 출판사` 표시를 제공합니다.
