import type { ReactNode } from 'react';
import { Loader2, RefreshCw, type LucideIcon } from 'lucide-react';

export const primaryBtn =
  'inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-sm transition-colors disabled:opacity-60 disabled:cursor-not-allowed';

export const secondaryBtn =
  'inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800 text-xs font-semibold transition-colors disabled:opacity-60 disabled:cursor-not-allowed';

export type Msg = { kind: 'error' | 'success'; text: string } | null;

/** 계정 화면의 설정 카드 틀 (AccountPage의 카드와 같은 모양) */
export default function AccountCard({
  icon: Icon, title, desc, children,
}: { icon: LucideIcon; title: string; desc?: string; children: ReactNode }) {
  return (
    <section className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm p-5 sm:p-6">
      <div className="flex items-start gap-3 mb-5">
        <div className="w-9 h-9 rounded-lg bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
          <Icon className="w-4 h-4" />
        </div>
        <div>
          <h2 className="text-sm font-bold">{title}</h2>
          {desc && <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">{desc}</p>}
        </div>
      </div>
      {children}
    </section>
  );
}

export function CardLoading() {
  return (
    <div className="py-6 flex justify-center text-slate-400">
      <Loader2 className="w-5 h-5 animate-spin" />
    </div>
  );
}

export function CardLoadError({ text, onRetry }: { text: string; onRetry: () => void }) {
  return (
    <div className="py-4 text-center space-y-2">
      <p className="text-xs text-rose-600 dark:text-rose-400">{text}</p>
      <button
        type="button"
        onClick={onRetry}
        className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
      >
        <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
      </button>
    </div>
  );
}
