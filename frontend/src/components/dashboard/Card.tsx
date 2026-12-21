import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';

/** 목업 공통 카드 컨테이너 */
export function Card({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div
      className={`p-4 sm:p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card ${className}`}
    >
      {children}
    </div>
  );
}

const TONE: Record<string, string> = {
  indigo: 'bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400',
  amber: 'bg-amber-50 dark:bg-amber-950 text-amber-600 dark:text-amber-400',
  emerald: 'bg-emerald-50 dark:bg-emerald-950 text-emerald-600 dark:text-emerald-400',
  sky: 'bg-sky-50 dark:bg-sky-950 text-sky-600 dark:text-sky-400',
  rose: 'bg-rose-50 dark:bg-rose-950 text-rose-600 dark:text-rose-400',
  violet: 'bg-violet-50 dark:bg-violet-950 text-violet-600 dark:text-violet-400',
  slate: 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300',
};

export type Tone = keyof typeof TONE;

/** KPI/통계 카드 (목업 상단 4종 카드 형태) */
export function KpiCard({
  label,
  icon: Icon,
  tone = 'indigo',
  value,
  sub,
  children,
}: {
  label: string;
  icon: LucideIcon;
  tone?: Tone;
  value: ReactNode;
  sub?: ReactNode;
  children?: ReactNode;
}) {
  return (
    <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card min-w-0">
      <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400 mb-1.5 gap-2">
        <span className="truncate">{label}</span>
        <span className={`p-1.5 rounded-lg shrink-0 ${TONE[tone]}`}>
          <Icon className="w-3.5 h-3.5" />
        </span>
      </div>
      <div className="flex items-baseline gap-2 flex-wrap">
        <span className="text-xl sm:text-2xl font-bold tracking-tight">{value}</span>
        {sub && <span className="text-xs text-slate-400">{sub}</span>}
      </div>
      {children}
    </div>
  );
}

/** 진행 막대 (rate: 0~100, 초과분은 잘라서 표시) */
export function ProgressBar({ rate, color = 'bg-indigo-600' }: { rate: number | null; color?: string }) {
  const w = rate == null ? 0 : Math.max(0, Math.min(100, rate));
  return (
    <div className="w-full h-1.5 bg-slate-200 dark:bg-slate-700 rounded-full overflow-hidden">
      <div className={`${color} h-full rounded-full transition-all`} style={{ width: `${w}%` }} />
    </div>
  );
}

/** 로딩/오류 상태 표시 */
export function StateBox({ loading, error, onRetry }: { loading?: boolean; error?: string | null; onRetry?: () => void }) {
  if (loading) {
    return (
      <div className="py-20 flex flex-col items-center gap-2 text-sm text-slate-400">
        <span className="w-6 h-6 border-2 border-slate-300 border-t-indigo-600 rounded-full animate-spin" />
        불러오는 중…
      </div>
    );
  }
  if (error) {
    return (
      <div className="py-20 text-center text-sm text-red-500 space-y-3">
        <p>{error}</p>
        {onRetry && (
          <button
            type="button"
            onClick={onRetry}
            className="px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 text-xs font-semibold hover:bg-slate-200 dark:hover:bg-slate-700"
          >
            다시 시도
          </button>
        )}
      </div>
    );
  }
  return null;
}
