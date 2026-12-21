import { useState } from 'react';
import { num } from '../../lib/format';

export interface BarDatum {
  /** 고유 키 (날짜 'YYYY-MM-DD' 또는 월 'YYYY-MM') */
  key: string;
  /** 축 라벨 */
  label: string;
  /** 상세 표시용 라벨 */
  title: string;
  added: number;
  deleted: number;
}

interface Props {
  data: BarDatum[];
  /** 축 라벨을 몇 개마다 하나씩 보여줄지 (기본: 자동) */
  labelEvery?: number;
}

/**
 * 추가(초록) · 삭제(빨강) 글자 수 막대 그래프. 차트 라이브러리 없이 div로 그린다.
 * 막대에 마우스를 올리거나 누르면 아래에 수치가 표시된다.
 */
export default function WritingBarChart({ data, labelEvery }: Props) {
  const [active, setActive] = useState<BarDatum | null>(null);
  const max = Math.max(1, ...data.map((d) => Math.max(d.added, d.deleted)));
  const every = labelEvery ?? Math.max(1, Math.ceil(data.length / 12));
  const empty = data.every((d) => d.added === 0 && d.deleted === 0);

  if (empty) {
    return (
      <div className="h-40 flex items-center justify-center text-xs text-slate-400 rounded-xl bg-slate-50 dark:bg-slate-850">
        이 기간에는 집필 기록이 없습니다.
      </div>
    );
  }

  return (
    <div>
      <div className="flex gap-2">
        {/* y축 */}
        <div className="h-40 flex flex-col justify-between text-[9px] text-slate-400 text-right shrink-0 w-10">
          <span>{num(max)}</span>
          <span>{num(Math.round(max / 2))}</span>
          <span>0</span>
        </div>
        <div className="flex-1 min-w-0 overflow-x-auto">
          <div className="relative h-40" style={{ minWidth: `${data.length * 8}px` }}>
            <div className="absolute inset-0 flex flex-col justify-between pointer-events-none">
              <div className="border-t border-dashed border-slate-200 dark:border-slate-800" />
              <div className="border-t border-dashed border-slate-200 dark:border-slate-800" />
              <div className="border-t border-slate-300 dark:border-slate-700" />
            </div>
            <div className="absolute inset-0 flex items-end gap-px sm:gap-0.5">
              {data.map((d) => (
                <button
                  key={d.key}
                  type="button"
                  onMouseEnter={() => setActive(d)}
                  onFocus={() => setActive(d)}
                  onClick={() => setActive(d)}
                  title={`${d.title} · 추가 ${num(d.added)}자 · 삭제 ${num(d.deleted)}자 · 순증가 ${num(d.added - d.deleted)}자`}
                  aria-label={`${d.title} 추가 ${d.added}자 삭제 ${d.deleted}자`}
                  className={`flex-1 h-full flex items-end justify-center gap-px rounded-t hover:bg-slate-100/70 dark:hover:bg-slate-800/50 ${
                    active?.key === d.key ? 'bg-indigo-50 dark:bg-indigo-950/40' : ''
                  }`}
                >
                  <span
                    className="w-1/2 max-w-4 bg-emerald-500 dark:bg-emerald-500 rounded-t-sm"
                    style={{ height: `${(d.added / max) * 100}%` }}
                  />
                  <span
                    className="w-1/3 max-w-2.5 bg-rose-400 dark:bg-rose-500 rounded-t-sm"
                    style={{ height: `${(d.deleted / max) * 100}%` }}
                  />
                </button>
              ))}
            </div>
          </div>
          <div className="flex gap-px sm:gap-0.5 mt-1" style={{ minWidth: `${data.length * 8}px` }}>
            {data.map((d, i) => (
              <span key={d.key} className="flex-1 text-center text-[9px] text-slate-400 whitespace-nowrap overflow-visible">
                {i % every === 0 ? d.label : ''}
              </span>
            ))}
          </div>
        </div>
      </div>
      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[11px]">
        <div className="flex items-center gap-3 text-slate-500 dark:text-slate-400">
          <span className="inline-flex items-center gap-1">
            <span className="w-2.5 h-2.5 rounded-sm bg-emerald-500" />
            추가
          </span>
          <span className="inline-flex items-center gap-1">
            <span className="w-2.5 h-2.5 rounded-sm bg-rose-400" />
            삭제
          </span>
        </div>
        <span className="text-slate-500 dark:text-slate-400 min-h-4">
          {active ? (
            <>
              <strong className="text-slate-700 dark:text-slate-200">{active.title}</strong> · 추가{' '}
              <span className="text-emerald-600 dark:text-emerald-400">+{num(active.added)}자</span> · 삭제{' '}
              <span className="text-rose-500">-{num(active.deleted)}자</span> · 순증가 {num(active.added - active.deleted)}자
            </>
          ) : (
            '막대에 마우스를 올리거나 누르면 수치가 표시됩니다.'
          )}
        </span>
      </div>
    </div>
  );
}
