import { api } from './client';
import type { GoalStatus } from './goal';
import { scheduleApi, type CalendarMemo, type CalendarResponse } from './schedule';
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
}

export interface TodayGoal {
  targetCount: number;
  writtenCount: number;
  achieved: boolean;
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
 * 다른 달의 읽기 전용 캘린더를 대시보드와 같은 형태로 만든다.
 * GET /api/schedule/calendar(novelId 없음)는 전체 공통 메모만 포함하므로, 작품별 메모를 따로 조회해 작품 제목과 함께 합친다.
 */
export async function loadDashboardCalendar(
  year: number,
  month: number,
  novels: { novelId: number; title: string }[],
): Promise<CalendarResponse> {
  const p = (x: number) => String(x).padStart(2, '0');
  const from = `${year}-${p(month)}-01`;
  const to = `${year}-${p(month)}-${p(new Date(year, month, 0).getDate())}`;
  const [calendar, memoLists] = await Promise.all([
    scheduleApi.calendar(year, month, null),
    Promise.all(novels.map((n) => scheduleApi.memos(from, to, n.novelId))),
  ]);
  const byDate = new Map<string, CalendarMemo[]>();
  memoLists.forEach((list, i) => {
    for (const m of list) {
      if (m.novelId == null) continue; // 전체 공통 메모는 캘린더에 이미 있음
      const arr = byDate.get(m.memoDate) ?? [];
      arr.push({ memoId: m.memoId, novelId: m.novelId, scope: m.scope, content: m.content, novelTitle: novels[i].title });
      byDate.set(m.memoDate, arr);
    }
  });
  if (byDate.size === 0) return calendar;
  return {
    ...calendar,
    days: calendar.days.map((d) => {
      const extra = byDate.get(d.date);
      return extra ? { ...d, memos: [...d.memos, ...extra], hasMemo: true } : d;
    }),
  };
}
