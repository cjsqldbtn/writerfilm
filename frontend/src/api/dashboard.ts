import { api } from './client';
import type { GoalStatus } from './goal';
import { scheduleApi, type CalendarResponse } from './schedule';
import type { HabitDay } from './stats';

// 월간 캘린더·목표 상태 타입은 schedule.ts / goal.ts가 원본이다 (같은 엔드포인트 타입 중복 방지).
export type { GoalStatus } from './goal';
export type {
  CalendarDay, CalendarMemo, CalendarResponse, DayKind, DayType, OverriddenSetting, Scope, SourceType,
} from './schedule';

export const GOAL_STATUS_LABEL: Record<GoalStatus, string> = {
  COMPLETED: '완료',
  NO_DEADLINE: '마감일 없음',
  NO_TARGET: '목표 미설정',
  OVERDUE: '지연',
  NO_SCHEDULE: '집필 일정 없음',
  IN_PROGRESS: '진행 중',
};

/** 상태 배지 색상 */
export const GOAL_STATUS_STYLE: Record<GoalStatus, string> = {
  COMPLETED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300',
  NO_DEADLINE: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  NO_TARGET: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  OVERDUE: 'bg-red-50 text-red-600 dark:bg-red-950 dark:text-red-300',
  NO_SCHEDULE: 'bg-amber-50 text-amber-700 dark:bg-amber-950 dark:text-amber-300',
  IN_PROGRESS: 'bg-indigo-50 text-indigo-600 dark:bg-indigo-950 dark:text-indigo-300',
};

// ---------- 대시보드 (DashboardResponse) ----------

export interface DashboardSummary {
  novelCount: number;
  totalWordCount: number;
  todayWritten: number;
}

export interface DashboardNovelItem {
  novelId: number;
  title: string;
  /** NOVEL.STATUS (PLANNING/WRITING/PAUSED/COMPLETED) */
  status: string;
  goalStatus: GoalStatus;
  currentWordCount: number;
  targetWordCount: number;
  /** 실제 달성률(100 초과 가능), 목표 0이면 null */
  progressRate: number | null;
  /** 막대용 달성률(최대 100), 목표 0이면 null */
  progressBarRate: number | null;
}

export interface DeadlineItem {
  novelId: number;
  title: string;
  deadline: string;
  dDay: number | null;
  remainingCount: number;
  dailyTarget: number | null;
  todayGoal: number | null;
  writableDaysLeft: number | null;
  status: GoalStatus;
  statusLabel: string;
  /** 지연(OVERDUE) 작품이면 true - 목록 맨 앞에 오며 강조 표시한다 (v4.2 B2) */
  important: boolean;
  /** 작품 일정(전체 공통 + 작품 전용 + 주말 제외 옵션)상 오늘이 휴식일인지 (v4.2 B3) */
  todayRestDay: boolean;
}

/** 진행 중 작품 하나의 오늘 목표 */
export interface NovelTodayGoal {
  novelId: number;
  title: string;
  todayGoal: number;
  todayNet: number;
  todayRestDay: boolean;
  achieved: boolean;
}

export interface TodayGoal {
  targetCount: number;
  writtenCount: number;
  achieved: boolean;
  /** 진행 중 작품별 오늘 목표와 휴식일 여부 */
  novels: NovelTodayGoal[];
}

export interface DashboardHabit {
  currentStreak: number;
  longestStreak: number;
  minDailyCount: number;
  days: HabitDay[];
}

/** 백엔드 RecentWorkRow */
export interface RecentWork {
  chapterId: number;
  chapterNo: number;
  chapterTitle: string;
  novelId: number;
  novelTitle: string;
  updatedAt: string;
}

export interface DashboardResponse {
  today: string;
  summary: DashboardSummary;
  novels: DashboardNovelItem[];
  deadlines: DeadlineItem[];
  todayGoal: TodayGoal;
  habit: DashboardHabit;
  calendar: CalendarResponse;
  recentWork: RecentWork[];
}

export const dashboardApi = {
  get: () => api.get<DashboardResponse>('/dashboard').then((r) => r.data),
};

/**
 * 다른 달의 읽기 전용 캘린더를 대시보드와 같은 형태로 조회한다.
 * includeNovelMemos=true이면 백엔드가 전체 공통 메모와 모든 작품 메모(작품 제목 포함)를 합쳐 내려준다 (v4.2 B1).
 */
export function loadDashboardCalendar(year: number, month: number): Promise<CalendarResponse> {
  return scheduleApi.calendar(year, month, null, true);
}
