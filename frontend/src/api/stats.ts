import { api } from './client';

/** 백엔드 WritingLogRowDto - 날짜별·작품별 집필 기록 한 행 (설계서 5.4) */
export interface WritingLogRow {
  /** 'YYYY-MM-DD' */
  date: string;
  novelId: number;
  novelTitle: string;
  addedCount: number;
  deletedCount: number;
  /** 순증가 = 추가 - 삭제 */
  netCount: number;
}

/** 백엔드 HabitDayResponse - 잔디 하루 셀 */
export interface HabitDay {
  /** 'YYYY-MM-DD' */
  date: string;
  addedCount: number;
  deletedCount: number;
  /** 잔디 단계 0~5 (GrassLevel: 0 / 1~499 / 500~999 / 1,000~1,999 / 2,000~2,999 / 3,000+) */
  level: number;
  /** 전체 공통 일정상 등록된 휴식일(정기/일회성) */
  restDay: boolean;
  /** 총 추가 글자 수가 하루 최소 집필량 이상 */
  writingDay: boolean;
}

/** 백엔드 HabitResponse - 집필 습관(잔디) + 통계 (설계서 5.7) */
export interface HabitResponse {
  from: string;
  to: string;
  minDailyCount: number;
  days: HabitDay[];
  currentStreak: number;
  longestStreak: number;
  totalAdded: number;
  totalDeleted: number;
  net: number;
  avgPerWritingDay: number;
  maxPerDay: number;
  writingDays: number;
  restDays: number;
  writableDays: number;
  missedDays: number;
  restWritingDays: number;
  restIdleDays: number;
  /** 집필 가능 일수 대비 실제 집필일 비율(%) - 집필 가능 일수 0이면 null */
  writingRate: number | null;
}

/** 조회 기간 최대 일수 (WritingLogPeriod / HabitPeriod.MAX_DAYS, 양 끝 포함) */
export const MAX_PERIOD_DAYS = 366;

export const statsApi = {
  /** GET /api/writing-logs?from&to[&novelId] */
  writingLogs: (from: string, to: string, novelId?: number | null) =>
    api
      .get<WritingLogRow[]>('/writing-logs', { params: { from, to, ...(novelId != null ? { novelId } : {}) } })
      .then((r) => r.data),
  /** GET /api/habit[?from&to] - 기본: 오늘로 끝나는 최근 365일 */
  habit: (from?: string, to?: string) =>
    api
      .get<HabitResponse>('/habit', { params: { ...(from ? { from } : {}), ...(to ? { to } : {}) } })
      .then((r) => r.data),
};
