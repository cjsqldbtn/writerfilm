import { AlarmClock } from 'lucide-react';
import { dday } from '../../lib/format';
import { won, type UpcomingPayment } from '../../api/settlements';

interface Props {
  items: UpcomingPayment[];
  onMarkPaid: (settlementId: number) => void;
  busyId: number | null;
}

/** 지급 예정일이 지났거나 30일 안에 오는 지급 예정 건 (연도와 무관) */
export default function UpcomingPayments({ items, onMarkPaid, busyId }: Props) {
  return (
    <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3 min-w-0">
      <h3 className="font-bold text-sm flex items-center gap-2">
        <AlarmClock className="w-4 h-4 text-amber-500" />
        지급 예정 · 지연
        <span className="text-[11px] font-normal text-slate-400">(예정일 지남 또는 30일 이내)</span>
      </h3>
      {items.length === 0 ? (
        <p className="py-6 text-center text-xs text-slate-400">곧 받을 정산이나 지연된 정산이 없습니다.</p>
      ) : (
        <ul className="divide-y divide-slate-100 dark:divide-slate-800">
          {items.map((u) => (
            <li key={u.settlementId} className="py-2.5 flex items-center gap-3 text-xs">
              <span
                className={`shrink-0 w-14 text-center px-1.5 py-1 rounded-md font-bold text-[11px] ${
                  u.overdue
                    ? 'bg-rose-50 dark:bg-rose-950 text-rose-600 dark:text-rose-400'
                    : u.daysUntilDue <= 7
                      ? 'bg-amber-50 dark:bg-amber-950 text-amber-600 dark:text-amber-400'
                      : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                }`}
              >
                {dday(u.daysUntilDue)}
              </span>
              <div className="min-w-0 flex-1">
                <p className="font-semibold truncate">
                  {u.publisherName} · {u.novelTitle}
                </p>
                <p className="text-[11px] text-slate-400">
                  {u.settlementMonth} 정산 · 예정일 {u.paymentDueDate}
                  {u.overdue && <span className="ml-1 text-rose-500 font-semibold">지연</span>}
                </p>
              </div>
              <span className="shrink-0 font-bold">{won(u.netAmount)}</span>
              <button
                type="button"
                onClick={() => onMarkPaid(u.settlementId)}
                disabled={busyId === u.settlementId}
                className="shrink-0 px-2 py-1 rounded-md text-[11px] font-semibold bg-emerald-50 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-400 hover:bg-emerald-100 dark:hover:bg-emerald-900 disabled:opacity-50"
              >
                지급 완료
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
