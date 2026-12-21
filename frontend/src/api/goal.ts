import { api } from './client';
import type { NovelStatus } from './novels';

/** 백엔드 GoalStatus (판정 순서: COMPLETED > NO_DEADLINE > NO_TARGET > OVERDUE > NO_SCHEDULE > IN_PROGRESS) */
export type GoalStatus = 'COMPLETED' | 'NO_DEADLINE' | 'NO_TARGET' | 'OVERDUE' | 'NO_SCHEDULE' | 'IN_PROGRESS';

/** 상태별 화면 설명 문구 */
export const GOAL_STATUS_DESCRIPTION: Record<GoalStatus, string> = {
  COMPLETED: '목표 글자 수를 달성했습니다.',
  NO_DEADLINE: '마감일이 없어 일일 목표를 계산하지 않습니다. 작품 수정에서 마감일을 설정해 주세요.',
  NO_TARGET: '목표 글자 수가 0이라 일일 목표와 지연 여부를 판정하지 않습니다.',
  OVERDUE: '마감일이 지났지만 목표 글자 수에 도달하지 못했습니다.',
  NO_SCHEDULE: '마감일까지 남은 날이 모두 휴식일이라 집필 가능일이 없습니다. 일정을 조정해 주세요.',
  IN_PROGRESS: '마감일까지 휴식일을 제외한 집필 가능일에 나눠 일일 목표를 계산합니다.',
};

/** 백엔드 GoalResponse (GET /api/novels/{novelId}/goal) */
export interface GoalResponse {
  novelId: number;
  title: string;
  novelStatus: NovelStatus;
  targetWordCount: number;
  currentWordCount: number;
  remainingCount: number;
  overAchievedCount: number;
  /** 목표 0이면 null, 100 초과 가능 */
  progressRate: number | null;
  /** 진행 막대용 (최대 100) */
  progressBarRate: number | null;
  deadline: string | null;
  /** 마감일까지 남은 일수 (지나면 음수). 마감일 없으면 null */
  dDay: number | null;
  /** 오늘~마감일(포함) 달력상 남은 날 */
  calendarDaysLeft: number | null;
  /** 휴식일을 뺀 남은 집필 가능일 */
  writableDaysLeft: number | null;
  restDaysLeft: number | null;
  dailyTarget: number | null;
  /** 오늘의 목표 (오늘이 휴식일이면 0) */
  todayGoal: number | null;
  todayWritten: number;
  todayDeleted: number;
  todayNet: number;
  todayRestDay: boolean;
  todayGoalAchieved: boolean | null;
  status: GoalStatus;
  statusLabel: string;
}

export const goalApi = {
  get: (novelId: number) => api.get<GoalResponse>(`/novels/${novelId}/goal`).then((r) => r.data),
};
