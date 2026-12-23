import type { LucideIcon } from 'lucide-react';
import { ProgressBar } from '../dashboard/Card';
import { won, type AmountTotals } from '../../api/settlements';

export interface BreakdownItem extends AmountTotals {
  id: number;
  label: string;
  badge?: string;
}

interface Props {
  title: string;
  icon: LucideIcon;
  items: BreakdownItem[];
  /** 현재 필터로 선택된 항목 */
  selectedId: number | null;
  onSelect: (id: number | null) => void;
  emptyText: string;
}

/** 출판사별 · 작품별 실수령액 비중 (연간). 항목을 누르면 목록 필터로 쓴다 */
export default function BreakdownList({ title, icon: Icon, items, selectedId, onSelect, emptyText }: Props) {
  const totalNet = items.reduce((s, i) => s + Math.max(0, i.net), 0);
  return (
    <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3 min-w-0">
      <h3 className="font-bold text-sm flex items-center gap-2">
        <Icon className="w-4 h-4 text-indigo-600" />
        {title}
      </h3>
      {items.length === 0 ? (
        <p className="py-6 text-center text-xs text-slate-400">{emptyText}</p>
      ) : (
        <ul className="space-y-1">
          {items.map((i) => {
            const selected = selectedId === i.id;
            return (
              <li key={i.id}>
                <button
                  type="button"
                  onClick={() => onSelect(selected ? null : i.id)}
                  aria-pressed={selected}
                  title={`총매출 ${won(i.gross)} · 공제 ${won(i.deduction)} · 지급 완료 ${won(i.paidNet)} · 지급 예정 ${won(i.pendingNet)}`}
                  className={`w-full text-left space-y-1 px-2 py-1.5 rounded-lg ${
                    selected ? 'bg-indigo-50 dark:bg-indigo-950/40' : 'hover:bg-slate-50 dark:hover:bg-slate-850'
                  }`}
                >
                  <div className="flex justify-between gap-2 text-xs">
                    <span className="font-semibold truncate">
                      {i.label}
                      {i.badge && (
                        <span className="ml-1.5 inline-block align-middle text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-400">
                          {i.badge}
                        </span>
                      )}
                    </span>
                    <span className="shrink-0 text-slate-500 dark:text-slate-400">
                      {i.count}건 · <strong className="text-slate-700 dark:text-slate-200">{won(i.net)}</strong>
                    </span>
                  </div>
                  <ProgressBar rate={totalNet > 0 ? (Math.max(0, i.net) / totalNet) * 100 : 0} color="bg-indigo-500" />
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
