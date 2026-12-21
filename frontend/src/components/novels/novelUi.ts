import type { NovelStatus } from '../../api/novels';
import { ymd } from '../../lib/format';

/** 작품 상태 배지 색상 */
export const STATUS_BADGE: Record<NovelStatus, string> = {
  PLANNING: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  WRITING: 'bg-indigo-50 text-indigo-600 dark:bg-indigo-950 dark:text-indigo-400',
  PAUSED: 'bg-amber-50 text-amber-700 dark:bg-amber-950 dark:text-amber-400',
  COMPLETED: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-400',
};

/** 오늘(로컬)부터 마감일('YYYY-MM-DD')까지 남은 일수. 마감일 당일 0, 지나면 음수 */
export function daysUntil(deadline: string): number {
  const today = new Date(ymd(new Date()) + 'T00:00:00');
  const due = new Date(deadline + 'T00:00:00');
  return Math.round((due.getTime() - today.getTime()) / 86_400_000);
}
