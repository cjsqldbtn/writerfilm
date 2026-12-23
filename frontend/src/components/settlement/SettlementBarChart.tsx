import { useState } from 'react';
import type { MonthTotals } from '../../api/settlements';
import { won } from '../../api/settlements';

interface Props {
  year: number;
  months: MonthTotals[];
  /** 선택한 월 (막대 강조) */
  selectedMonth: number | null;
  /** 막대를 누르면 그 월로 목록을 거른다. 같은 월을 다시 누르면 해제 */
  onSelectMonth?: (month: number | null) => void;
}

/**
 * 월별 실수령액 막대 그래프 (지급 완료 초록 + 지급 예정 주황 누적). 차트 라이브러리 없이 div로 그린다.
 * 집필 통계의 WritingBarChart와 같은 모양을 따른다.
 */
export default function SettlementBarChart({ year, months, selectedMonth, onSelectMonth }: Props) {
  const [active, setActive] = useState<MonthTotals | null>(null);
  const positive = (n: number) => Math.max(0, n);
  const max = Math.max(1, ...months.map((m) => positive(m.paidNet) + positive(m.pendingNet)));
  const empty = months.every((m) => m.count === 0);

  if (empty) {
    return (
      <div className="h-40 flex items-center justify-center text-xs text-slate-400 rounded-xl bg-slate-50 dark:bg-slate-850">
        {year}년 정산 내역이 없습니다.
      </div>
    );
  }

  const shown = active ?? (selectedMonth != null ? months[selectedMonth - 1] : null);

  return (
    <div>
      <div className="flex gap-2">
        <div className="h-40 flex flex-col justify-between text-[9px] text-slate-400 text-right shrink-0 w-16">
          <span>{won(max)}</span>
          <span>{won(Math.round(max / 2))}</span>
          <span>0</span>
        </div>
        <div className="flex-1 min-w-0">
          <div className="relative h-40">
            <div className="absolute inset-0 flex flex-col justify-between pointer-events-none">
              <div className="border-t border-dashed border-slate-200 dark:border-slate-800" />
              <div className="border-t border-dashed border-slate-200 dark:border-slate-800" />
              <div className="border-t border-slate-300 dark:border-slate-700" />
            </div>
            <div className="absolute inset-0 flex items-end gap-1 sm:gap-2">
              {months.map((m) => {
                const paidH = (positive(m.paidNet) / max) * 100;
                const pendingH = (positive(m.pendingNet) / max) * 100;
                const selected = selectedMonth === m.month;
                return (
                  <button
                    key={m.month}
                    type="button"
                    onMouseEnter={() => setActive(m)}
                    onMouseLeave={() => setActive(null)}
                    onFocus={() => setActive(m)}
                    onBlur={() => setActive(null)}
                    onClick={() => onSelectMonth?.(selected ? null : m.month)}
                    title={`${year}년 ${m.month}월 · 실수령 ${won(m.net)} (지급 완료 ${won(m.paidNet)} · 지급 예정 ${won(m.pendingNet)})`}
                    aria-label={`${m.month}월 실수령 ${won(m.net)}`}
                    aria-pressed={selected}
                    className={`flex-1 h-full flex flex-col justify-end items-center rounded-t hover:bg-slate-100/70 dark:hover:bg-slate-800/50 ${
                      selected ? 'bg-indigo-50 dark:bg-indigo-950/40' : ''
                    }`}
                  >
                    <span
                      className="w-2/3 max-w-8 bg-amber-400 dark:bg-amber-500 rounded-t-sm"
                      style={{ height: `${pendingH}%` }}
                    />
                    <span
                      className={`w-2/3 max-w-8 bg-emerald-500 ${pendingH > 0 ? '' : 'rounded-t-sm'}`}
                      style={{ height: `${paidH}%` }}
                    />
                  </button>
                );
              })}
            </div>
          </div>
          <div className="flex gap-1 sm:gap-2 mt-1">
            {months.map((m) => (
              <span
                key={m.month}
                className={`flex-1 text-center text-[10px] whitespace-nowrap ${
                  selectedMonth === m.month ? 'text-indigo-600 dark:text-indigo-400 font-bold' : 'text-slate-400'
                }`}
              >
                {m.month}월
              </span>
            ))}
          </div>
        </div>
      </div>
      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px]">
        <div className="flex items-center gap-3 text-slate-500 dark:text-slate-400">
          <span className="inline-flex items-center gap-1">
            <span className="w-2.5 h-2.5 rounded-sm bg-emerald-500" />
            지급 완료
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="w-2.5 h-2.5 rounded-sm bg-amber-400" />
            지급 예정
          </span>
        </div>
        <span className="text-slate-500 dark:text-slate-400 min-h-4">
          {shown ? (
            <>
              <strong className="text-slate-700 dark:text-slate-200">{shown.month}월</strong> · 총매출 {won(shown.gross)} · 공제{' '}
              {won(shown.deduction)} · 실수령 <strong className="text-slate-700 dark:text-slate-200">{won(shown.net)}</strong> (
              {shown.count}건)
            </>
          ) : (
            '막대를 누르면 그 달의 정산 내역만 볼 수 있습니다.'
          )}
        </span>
      </div>
    </div>
  );
}
