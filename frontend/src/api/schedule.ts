import { api } from './client';

/** 백엔드 schedule.domain.DayType: REST(휴식) / WORK(집필 가능 규칙 · 예외 집필일) */
export type DayType = 'REST' | 'WORK';
/** 백엔드 schedule.domain.Scope: novelId가 null이면 GLOBAL(전체 작품 공통) */
export type Scope = 'GLOBAL' | 'NOVEL';
/** 백엔드 schedule.engine.DayKind */
export type DayKind = 'WRITING_DAY' | 'REGULAR_REST' | 'ONE_TIME_REST' | 'EXCEPTION_WORK';
/** 백엔드 schedule.engine.SourceType */
export type SourceType = 'DATE_EXCEPTION' | 'WEEKLY_RULE' | 'DEFAULT';

/** CalendarDayResponse.OverriddenSetting: 우선순위에 밀려 무시된 설정 (DEFAULT는 들어오지 않으므로 scope/id는 항상 있음) */
export interface OverriddenSetting {
  sourceType: SourceType;
  scope: Scope;
  id: number;
  dayType: DayType;
  description: string;
  reason: string | null;
  memo: string | null;
}

/** CalendarDayResponse.CalendarMemo */
export interface CalendarMemo {
  memoId: number;
  novelId: number | null;
  scope: Scope;
  content: string;
  /** 일정 탭 캘린더에서는 항상 null */
  novelTitle: string | null;
}

/** CalendarDayResponse: 캘린더 하루 셀 */
export interface CalendarDay {
  /** YYYY-MM-DD */
  date: string;
  /** 월=1 ~ 일=7 */
  dayOfWeek: number;
  writable: boolean;
  kind: DayKind;
  kindLabel: string;
  sourceType: SourceType;
  /** DEFAULT이면 null */
  sourceScope: Scope | null;
  /** RULE_ID 또는 EXCEPTION_ID (DEFAULT이면 null) */
  sourceId: number | null;
  sourceDayType: DayType;
  /** 예: "작품 전용 일회성 휴식" */
  sourceDescription: string;
  reason: string | null;
  sourceMemo: string | null;
  conflict: boolean;
  overridden: OverriddenSetting[];
  memos: CalendarMemo[];
  hasMemo: boolean;
}

/** CalendarResponse: 월간 캘린더 */
export interface CalendarResponse {
  year: number;
  month: number;
  novelId: number | null;
  writableDays: number;
  restDays: number;
  days: CalendarDay[];
}

/** RuleResponse: 요일 규칙 */
export interface DayRule {
  ruleId: number;
  novelId: number | null;
  scope: Scope;
  dayOfWeek: number;
  dayType: DayType;
  memo: string | null;
}

/** ExceptionResponse: 날짜 예외 (일회성 휴식 / 예외 집필일) */
export interface DayException {
  exceptionId: number;
  novelId: number | null;
  scope: Scope;
  targetDate: string;
  dayOfWeek: number;
  dayType: DayType;
  reason: string | null;
  memo: string | null;
}

/** MemoResponse: 날짜별 메모 */
export interface DayMemo {
  memoId: number;
  novelId: number | null;
  scope: Scope;
  memoDate: string;
  content: string;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface RuleUpsertRequest {
  novelId: number | null;
  dayOfWeek: number;
  dayType: DayType;
  memo: string | null;
}

export interface ExceptionCreateRequest {
  novelId: number | null;
  targetDate: string;
  dayType: DayType;
  reason: string | null;
  memo: string | null;
}

export interface ExceptionRangeRequest {
  novelId: number | null;
  startDate: string;
  endDate: string;
  /** 생략 시 REST */
  dayType?: DayType;
  reason: string | null;
  memo: string | null;
}

/** 적용 범위는 수정할 수 없다 */
export interface ExceptionUpdateRequest {
  targetDate: string;
  dayType: DayType;
  reason: string | null;
  memo: string | null;
}

export interface MemoCreateRequest {
  novelId: number | null;
  memoDate: string;
  content: string;
}

/** novelId가 null이면 파라미터를 생략한다(= 전체 공통 범위) */
const scopeParam = (novelId: number | null) => (novelId == null ? {} : { novelId });

export const scheduleApi = {
  calendar: (year: number, month: number, novelId: number | null) =>
    api
      .get<CalendarResponse>('/schedule/calendar', { params: { year, month, ...scopeParam(novelId) } })
      .then((r) => r.data),

  /** novelId를 주면 전체 공통 + 해당 작품 규칙을 함께 돌려준다 */
  rules: (novelId: number | null) =>
    api.get<DayRule[]>('/schedule/rules', { params: scopeParam(novelId) }).then((r) => r.data),
  upsertRule: (body: RuleUpsertRequest) => api.put<DayRule>('/schedule/rules', body).then((r) => r.data),
  deleteRule: (ruleId: number) => api.delete<void>(`/schedule/rules/${ruleId}`),

  exceptions: (from: string, to: string, novelId: number | null) =>
    api
      .get<DayException[]>('/schedule/exceptions', { params: { from, to, ...scopeParam(novelId) } })
      .then((r) => r.data),
  createException: (body: ExceptionCreateRequest) =>
    api.post<DayException>('/schedule/exceptions', body).then((r) => r.data),
  /** 범위 내 한 날짜라도 같은 범위의 예외가 있으면 409(충돌 날짜 목록 메시지) */
  createExceptionRange: (body: ExceptionRangeRequest) =>
    api.post<DayException[]>('/schedule/exceptions/range', body).then((r) => r.data),
  updateException: (exceptionId: number, body: ExceptionUpdateRequest) =>
    api.put<DayException>(`/schedule/exceptions/${exceptionId}`, body).then((r) => r.data),
  deleteException: (exceptionId: number) => api.delete<void>(`/schedule/exceptions/${exceptionId}`),

  memos: (from: string, to: string, novelId: number | null) =>
    api.get<DayMemo[]>('/schedule/memos', { params: { from, to, ...scopeParam(novelId) } }).then((r) => r.data),
  createMemo: (body: MemoCreateRequest) => api.post<DayMemo>('/schedule/memos', body).then((r) => r.data),
  updateMemo: (memoId: number, content: string) =>
    api.put<DayMemo>(`/schedule/memos/${memoId}`, { content }).then((r) => r.data),
  deleteMemo: (memoId: number) => api.delete<void>(`/schedule/memos/${memoId}`),
};

/**
 * 백엔드는 VARCHAR2 바이트 기준(UTF-8, 한글 3바이트)으로도 길이를 검사한다.
 * 화면에서 미리 바이트 수를 보여주기 위한 계산.
 */
export function utf8Bytes(value: string): number {
  return new TextEncoder().encode(value).length;
}

/** 백엔드 ScheduleServiceImpl의 컬럼 바이트 제한 */
export const SCHEDULE_LIMITS = {
  ruleMemo: 200,
  exceptionReason: 100,
  exceptionMemo: 500,
  memoContent: 2000,
} as const;

/** 휴식 사유 선택지 (설계서 5.3-8, 공휴일은 수동 등록) */
export const REST_REASONS = ['개인 일정', '건강', '여행', '휴재', '공휴일', '기타'] as const;

/** 월=1 ~ 일=7 */
export const WEEKDAY_LABEL: Record<number, string> = { 1: '월', 2: '화', 3: '수', 4: '목', 5: '금', 6: '토', 7: '일' };
