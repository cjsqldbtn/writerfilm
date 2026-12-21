import { useMemo, useState } from 'react';
import type { HabitDay } from '../../api/stats';
import { num } from '../../lib/format';

/** 잔디 단계별 색상 (설계서 5.7: 0 / 1~499 / 500~999 / 1,000~1,999 / 2,000~2,999 / 3,000+) */
export const GRASS_LEVEL_CLASS = [
  'bg-slate-100 dark:bg-slate-800 border border-slate-200/70 dark:border-slate-700',
  'bg-emerald-100 dark:bg-emerald-950',
  'bg-emerald-200 dark:bg-emerald-900',
  'bg-emerald-400 dark:bg-emerald-700',
  'bg-emerald-500 dark:bg-emerald-600',
  'bg-emerald-700 dark:bg-emerald-400',
];

const REST_CLASS = 'bg-sky-200 dark:bg-sky-900/90 border border-sky-400 dark:border-sky-600';
const LEVEL_RANGE = ['0자', '1~499자', '500~999자', '1,000~1,999자', '2,000~2,999자', '3,000자 이상'];
const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'];

/** 'YYYY-MM-DD'를 로컬 날짜로 파싱 (UTC 해석으로 하루 밀리는 것 방지) */
function parseDate(s: string): Date {
  const [y, m, d] = s.split('-').map(Number);
  return new Date(y, m - 1, d);
}

function cellClass(day: HabitDay): string {
  // 휴식일에 집필했다면 단계 색상을 우선하고, 휴식일 표시는 테두리로 남긴다
  if (day.level > 0) return `${GRASS_LEVEL_CLASS[Math.min(day.level, 5)]}${day.restDay ? ' ring-1 ring-sky-400' : ''}`;
  return day.restDay ? REST_CLASS : GRASS_LEVEL_CLASS[0];
}

function describe(day: HabitDay, minDailyCount: number): string {
  const d = parseDate(day.date);
  const head = `${day.date} (${WEEKDAYS[d.getDay()]})`;
  const amount = `추가 ${num(day.addedCount)}자 · 삭제 ${num(day.deletedCount)}자`;
  let tag: string;
  if (day.restDay) tag = day.writingDay ? '휴식일 집필' : '휴식일';
  else if (day.writingDay) tag = '집필일';
  else tag = day.addedCount > 0 ? `기준 미달 (${num(minDailyCount)}자 미만)` : '미집필';
  return `${head} · ${amount} · ${tag}`;
}

interface Props {
  days: HabitDay[];
  minDailyCount: number;
  /** sm: 대시보드(작게), md: 통계(연간) */
  size?: 'sm' | 'md';
}

/** GitHub 잔디 형태의 집필 습관 달력. 열 = 주(일~토), 행 = 요일. 셀을 누르거나 올리면 상세 정보를 보여준다. */
export default function HabitGrass({ days, minDailyCount, size = 'md' }: Props) {
  const [active, setActive] = useState<HabitDay | null>(null);

  const { weeks, monthLabels } = useMemo(() => {
    const sorted = [...days].sort((a, b) => a.date.localeCompare(b.date));
    const cells: (HabitDay | null)[] = [];
    if (sorted.length > 0) {
      const lead = parseDate(sorted[0].date).getDay();
      for (let i = 0; i < lead; i++) cells.push(null);
    }
    cells.push(...sorted);
    while (cells.length % 7 !== 0) cells.push(null);
    const weeks: (HabitDay | null)[][] = [];
    for (let i = 0; i < cells.length; i += 7) weeks.push(cells.slice(i, i + 7));
    // 각 주(열)에 그 주에서 새 달이 시작되면 월 라벨
    let prevMonth = -1;
    const monthLabels = weeks.map((w) => {
      const first = w.find((c) => c != null);
      if (!first) return '';
      const m = parseDate(first.date).getMonth();
      if (m === prevMonth) return '';
      prevMonth = m;
      return `${m + 1}월`;
    });
    return { weeks, monthLabels };
  }, [days]);

  const cell = size === 'sm' ? 'w-2.5 h-2.5' : 'w-3 h-3';
  const colW = size === 'sm' ? 'w-2.5' : 'w-3';

  if (days.length === 0) {
    return <p className="text-xs text-slate-400 py-4">표시할 집필 기록이 없습니다.</p>;
  }

  return (
    <div>
      <div className="overflow-x-auto pb-1">
        <div className="inline-flex gap-1.5">
          {/* 요일 라벨 */}
          <div className="flex flex-col gap-1 pt-4 text-[9px] leading-none text-slate-400 shrink-0">
            {WEEKDAYS.map((w, i) => (
              <span key={w} className={`${cell} flex items-center ${i % 2 === 1 ? '' : 'invisible'}`}>
                {w}
              </span>
            ))}
          </div>
          <div>
            <div className="flex gap-1 h-4 text-[9px] text-slate-400">
              {weeks.map((_, i) => (
                <span key={i} className={`${colW} whitespace-nowrap overflow-visible`}>
                  {monthLabels[i]}
                </span>
              ))}
            </div>
            <div className="flex gap-1">
              {weeks.map((week, wi) => (
                <div key={wi} className="flex flex-col gap-1">
                  {week.map((day, di) =>
                    day == null ? (
                      <span key={di} className={cell} />
                    ) : (
                      <button
                        key={day.date}
                        type="button"
                        title={describe(day, minDailyCount)}
                        aria-label={describe(day, minDailyCount)}
                        onMouseEnter={() => setActive(day)}
                        onFocus={() => setActive(day)}
                        onClick={() => setActive(day)}
                        className={`${cell} rounded-[2px] transition-transform hover:scale-125 ${cellClass(day)} ${
                          active?.date === day.date ? 'outline-2 outline-indigo-500' : ''
                        }`}
                      />
                    ),
                  )}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
      <p className="mt-1.5 min-h-4 text-[11px] text-slate-500 dark:text-slate-400">
        {active ? describe(active, minDailyCount) : '칸을 누르거나 마우스를 올리면 날짜별 기록을 볼 수 있습니다.'}
      </p>
    </div>
  );
}

/** 잔디 범례 (0 ~ 3천+ / 휴식) */
export function HabitLegend() {
  return (
    <div className="flex flex-wrap items-center gap-1.5 text-[10px] text-slate-400">
      <span>0</span>
      {GRASS_LEVEL_CLASS.map((c, i) => (
        <span key={i} title={LEVEL_RANGE[i]} className={`w-2.5 h-2.5 rounded-[2px] ${c}`} />
      ))}
      <span>3천+</span>
      <span className="ml-1.5 pl-1.5 border-l border-slate-200 dark:border-slate-700 flex items-center gap-1 text-sky-600 dark:text-sky-400 font-medium">
        <span className={`w-2.5 h-2.5 rounded-[2px] ${REST_CLASS}`} />
        휴식
      </span>
    </div>
  );
}
