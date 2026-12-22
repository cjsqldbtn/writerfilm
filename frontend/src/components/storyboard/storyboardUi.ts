import type { StoryboardItemStatus, StoryboardItemType, StoryboardRelationType } from '../../api/storyboard';

export const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500';

export const iconBtn =
  'p-1 rounded-md text-slate-400 hover:text-slate-700 hover:bg-slate-100 dark:hover:text-slate-200 dark:hover:bg-slate-800 disabled:opacity-30 disabled:pointer-events-none';

/** 제목 최대 길이 (VARCHAR2(200) BYTE, 한글 3바이트 기준 약 66자) */
export const TITLE_MAX_BYTES = 200;

export function utf8Length(s: string): number {
  return new TextEncoder().encode(s).length;
}

export const ITEM_TYPE_BADGE: Record<StoryboardItemType, string> = {
  EVENT: 'bg-sky-50 text-sky-700 dark:bg-sky-950 dark:text-sky-400',
  FORESHADOW: 'bg-indigo-50 text-indigo-600 dark:bg-indigo-950 dark:text-indigo-400',
  PAYOFF: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-400',
  CHARACTER: 'bg-violet-50 text-violet-700 dark:bg-violet-950 dark:text-violet-400',
  ETC: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
};

export const ITEM_STATUS_TEXT: Record<StoryboardItemStatus, string> = {
  PLANNED: 'text-slate-400',
  IN_PROGRESS: 'text-amber-600 dark:text-amber-400',
  DONE: 'text-emerald-600 dark:text-emerald-400',
};

export const RELATION_TYPES: StoryboardRelationType[] = ['CLUE', 'PAYOFF', 'RESOLUTION'];
