import type { ContractStatus, Publisher } from '../../api/publishers';

export const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-400 disabled:opacity-60';
export const labelCls = 'block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5';

export const CONTRACT_STATUS_BADGE: Record<ContractStatus, string> = {
  NEGOTIATING: 'bg-amber-100 dark:bg-amber-950 text-amber-700 dark:text-amber-300',
  ACTIVE: 'bg-emerald-100 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-300',
  ENDED: 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300',
  CANCELLED: 'bg-rose-100 dark:bg-rose-950 text-rose-700 dark:text-rose-300',
};

/** 출판사 계약 라벨 색 (계약 출판사 / 계약 협의중 / 계약 종료 / 미계약) */
export function publisherLabelClass(p: Pick<Publisher, 'contracted' | 'contractState'>): string {
  if (p.contracted) return 'bg-emerald-600 text-white';
  if (p.contractState === 'ACTIVE') return 'bg-amber-100 dark:bg-amber-950 text-amber-700 dark:text-amber-300';
  if (p.contractState === 'ENDED') return 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300';
  return 'border border-slate-200 dark:border-slate-700 text-slate-500 dark:text-slate-400';
}

/** 수익 배분율 표시 (소수 끝 0 제거) */
export const rateText = (r: number) => `${Number(r).toString()}%`;
