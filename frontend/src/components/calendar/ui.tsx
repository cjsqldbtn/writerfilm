import type { DayKind, Scope } from '../../api/schedule';
import { utf8Bytes } from '../../api/schedule';

export const card =
  'p-4 sm:p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card';
export const input =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-400 disabled:opacity-60';
export const label = 'block text-[11px] font-semibold text-slate-500 dark:text-slate-400 mb-1';
export const btnPrimary =
  'inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50 disabled:cursor-not-allowed';
export const btnGhost =
  'inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed';
export const btnDanger =
  'inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg text-xs font-semibold text-rose-600 dark:text-rose-400 border border-rose-200 dark:border-rose-900 hover:bg-rose-50 dark:hover:bg-rose-950/50 disabled:opacity-50 disabled:cursor-not-allowed';

/** 날짜 유형별 색상 (목업 tab-calendar 기준 + 일회성 휴식은 구분을 위해 amber, 주말 제외는 옅은 sky) */
export const KIND_STYLE: Record<DayKind, { cell: string; badge: string; dot: string; label: string }> = {
  WRITING_DAY: {
    cell: 'bg-slate-50/50 dark:bg-slate-850/60 border-slate-200/70 dark:border-slate-800 hover:border-indigo-300 dark:hover:border-indigo-700',
    badge: 'text-indigo-600 dark:text-indigo-400 bg-indigo-50 dark:bg-indigo-950',
    dot: 'bg-indigo-500',
    label: '집필일',
  },
  REGULAR_REST: {
    cell: 'bg-sky-50/80 dark:bg-sky-950/40 border-sky-200 dark:border-sky-800/80 hover:border-sky-400',
    badge: 'bg-sky-200/80 dark:bg-sky-900 text-sky-800 dark:text-sky-200',
    dot: 'bg-sky-500',
    label: '정기 휴식',
  },
  ONE_TIME_REST: {
    cell: 'bg-amber-50/80 dark:bg-amber-950/30 border-amber-200 dark:border-amber-800/80 hover:border-amber-400',
    badge: 'bg-amber-200/80 dark:bg-amber-900 text-amber-800 dark:text-amber-200',
    dot: 'bg-amber-500',
    label: '일회성 휴식',
  },
  EXCEPTION_WORK: {
    cell: 'bg-emerald-50/80 dark:bg-emerald-950/40 border-emerald-300 dark:border-emerald-800 hover:border-emerald-400',
    badge: 'bg-emerald-200/80 dark:bg-emerald-900 text-emerald-800 dark:text-emerald-200',
    dot: 'bg-emerald-500',
    label: '예외 집필일',
  },
  /** 회원 설정의 주말 제외 옵션: 정기 휴식과 비슷하지만 더 옅은 색 + 점선 테두리 (v4.2) */
  WEEKEND_REST: {
    cell: 'bg-sky-50/30 dark:bg-sky-950/20 border-dashed border-sky-200/80 dark:border-sky-900 hover:border-sky-300',
    badge: 'bg-sky-100/70 dark:bg-sky-950 text-sky-600 dark:text-sky-300',
    dot: 'bg-sky-300',
    label: '주말 제외',
  },
};

/** 범례 표시 순서 */
export const KIND_ORDER: DayKind[] = ['WRITING_DAY', 'REGULAR_REST', 'WEEKEND_REST', 'ONE_TIME_REST', 'EXCEPTION_WORK'];

/** 'YYYY-MM-DD' → 'M월 D일' */
export const shortDate = (d: string) => `${Number(d.slice(5, 7))}월 ${Number(d.slice(8, 10))}일`;

export function ScopeBadge({ scope }: { scope: Scope | null }) {
  if (scope == null) return null;
  return scope === 'NOVEL' ? (
    <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-violet-100 dark:bg-violet-950 text-violet-700 dark:text-violet-300">
      작품 전용
    </span>
  ) : (
    <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
      전체 공통
    </span>
  );
}

/** 입력 길이를 바이트 기준 제한과 함께 보여준다 (백엔드는 UTF-8 바이트로 검사) */
export function ByteCounter({ value, max }: { value: string; max: number }) {
  const bytes = utf8Bytes(value.trim());
  const over = bytes > max;
  return (
    <span className={`text-[10px] ${over ? 'text-rose-600 font-bold' : 'text-slate-400'}`}>
      {value.length}자 · {bytes}/{max}바이트{over ? ' (초과)' : ''}
    </span>
  );
}

export const isOverBytes = (value: string, max: number) => utf8Bytes(value.trim()) > max;

/** 빈 문자열은 null로 보낸다 */
export const blankToNull = (v: string) => (v.trim() === '' ? null : v.trim());

export function ErrorText({ message }: { message: string | null }) {
  if (!message) return null;
  return (
    <p className="text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 border border-rose-200/70 dark:border-rose-900 rounded-lg px-3 py-2 break-keep whitespace-pre-line">
      {message}
    </p>
  );
}
