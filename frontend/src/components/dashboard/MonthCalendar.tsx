import { StickyNote } from 'lucide-react';
import type { CalendarDay, CalendarResponse, DayKind } from '../../api/dashboard';

/**
 * 화면에서 다루는 일정 유형. v4.2의 WEEKEND_REST(주말 제외)를 포함한다
 * (schedule.ts의 DayKind에 아직 없더라도 동작하도록 합집합으로 둔다).
 */
export type ViewDayKind = DayKind;

type KindStyle = { cell: string; badge: string; dot: string };

/** 일정 유형별 셀/배지 색상 (설계서 5.1: 집필일/정기 휴식/일회성 휴식/주말 제외/예외 집필일) */
export const DAY_KIND_STYLE: Record<ViewDayKind, KindStyle> = {
  WRITING_DAY: {
    cell: 'bg-slate-50/50 dark:bg-slate-850/60 border-slate-200/70 dark:border-slate-800',
    badge: 'text-indigo-600 dark:text-indigo-400 font-medium',
    dot: 'bg-indigo-400',
  },
  REGULAR_REST: {
    cell: 'bg-sky-50/80 dark:bg-sky-950/40 border-sky-200 dark:border-sky-800/80',
    badge: 'px-1.5 py-0.5 rounded bg-sky-200/80 dark:bg-sky-900 text-sky-800 dark:text-sky-200 font-bold',
    dot: 'bg-sky-500',
  },
  ONE_TIME_REST: {
    cell: 'bg-violet-50/80 dark:bg-violet-950/40 border-violet-200 dark:border-violet-800/80',
    badge: 'px-1.5 py-0.5 rounded bg-violet-200/80 dark:bg-violet-900 text-violet-800 dark:text-violet-200 font-bold',
    dot: 'bg-violet-500',
  },
  WEEKEND_REST: {
    cell: 'bg-teal-50/80 dark:bg-teal-950/40 border-teal-200 dark:border-teal-800/80',
    badge: 'px-1.5 py-0.5 rounded bg-teal-200/80 dark:bg-teal-900 text-teal-800 dark:text-teal-200 font-bold',
    dot: 'bg-teal-500',
  },
  EXCEPTION_WORK: {
    cell: 'bg-emerald-50/80 dark:bg-emerald-950/40 border-emerald-300 dark:border-emerald-800',
    badge: 'px-1.5 py-0.5 rounded bg-emerald-200/80 dark:bg-emerald-900 text-emerald-800 dark:text-emerald-200 font-bold',
    dot: 'bg-emerald-500',
  },
};

export const DAY_KIND_LABEL: Record<ViewDayKind, string> = {
  WRITING_DAY: '집필일',
  REGULAR_REST: '정기 휴식',
  ONE_TIME_REST: '일회성 휴식',
  WEEKEND_REST: '주말 제외',
  EXCEPTION_WORK: '예외 집필일',
};

/** 알 수 없는 유형이 오면 휴식/집필 여부에 따라 기본 스타일로 대체한다 */
export function dayKindStyle(kind: string, writable = false): KindStyle {
  return DAY_KIND_STYLE[kind as ViewDayKind] ?? (writable ? DAY_KIND_STYLE.WRITING_DAY : DAY_KIND_STYLE.REGULAR_REST);
}

const WEEK_HEADER = ['일', '월', '화', '수', '목', '금', '토'];

interface Props {
  calendar: CalendarResponse;
  /** 기준일 'YYYY-MM-DD' (오늘 강조) */
  today: string;
  selectedDate: string | null;
  onSelect: (day: CalendarDay) => void;
}

/** 읽기 전용 월간 캘린더. 날짜를 누르면 onSelect만 호출하며 일정을 바꾸지 않는다. */
export default function MonthCalendar({ calendar, today, selectedDate, onSelect }: Props) {
  // dayOfWeek: 월=1 ~ 일=7 -> 일요일 시작 열 번호 0~6
  const lead = calendar.days.length > 0 ? calendar.days[0].dayOfWeek % 7 : 0;

  return (
    <div>
      <div className="grid grid-cols-7 gap-1 sm:gap-1.5 text-center text-[11px] font-bold text-slate-400 pb-2">
        {WEEK_HEADER.map((w, i) => (
          <div key={w} className={i === 0 ? 'text-red-500' : i === 6 ? 'text-indigo-500' : ''}>
            {w}
          </div>
        ))}
      </div>
      <div className="grid grid-cols-7 gap-1 sm:gap-1.5">
        {Array.from({ length: lead }, (_, i) => (
          <div key={`lead-${i}`} />
        ))}
        {calendar.days.map((d) => {
          const style = dayKindStyle(d.kind, d.writable);
          const isToday = d.date === today;
          const isSelected = d.date === selectedDate;
          const dayNo = Number(d.date.slice(8));
          return (
            <button
              key={d.date}
              type="button"
              onClick={() => onSelect(d)}
              aria-label={`${d.date} ${d.kindLabel}${d.hasMemo ? `, 메모 ${d.memos.length}개` : ''}`}
              aria-pressed={isSelected}
              className={`relative p-1 sm:p-1.5 rounded-lg sm:rounded-xl border text-left min-h-[48px] sm:min-h-[64px] flex flex-col justify-between transition-all hover:shadow-sm hover:border-indigo-300 ${style.cell} ${
                isSelected ? 'ring-2 ring-indigo-500' : isToday ? 'ring-2 ring-indigo-300 dark:ring-indigo-700' : ''
              }`}
            >
              <div className="flex items-center justify-between w-full gap-0.5">
                <span className={`text-xs font-bold ${d.dayOfWeek === 7 ? 'text-red-500' : ''}`}>{dayNo}</span>
                {isToday && (
                  <span className="hidden sm:inline text-[9px] font-bold px-1 rounded bg-indigo-600 text-white">오늘</span>
                )}
              </div>
              <div className="flex items-end justify-between gap-0.5 mt-0.5">
                <span className={`hidden md:inline text-[10px] truncate ${style.badge}`}>{d.kindLabel}</span>
                <span className={`md:hidden w-1.5 h-1.5 rounded-full ${style.dot}`} />
                {d.hasMemo && (
                  <span
                    className="inline-flex items-center gap-0.5 px-1 rounded bg-amber-100 dark:bg-amber-950 text-amber-700 dark:text-amber-300 text-[9px] font-bold shrink-0"
                    title={`메모 ${d.memos.length}개`}
                  >
                    <StickyNote className="w-2.5 h-2.5" />
                    <span className="hidden sm:inline">{d.memos.length}</span>
                  </span>
                )}
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}

/** 일정 유형 범례 */
export function DayKindLegend() {
  return (
    <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
      {(Object.keys(DAY_KIND_STYLE) as ViewDayKind[]).map((k) => (
        <span key={k} className="inline-flex items-center gap-1 text-slate-500 dark:text-slate-400">
          <span className={`w-2 h-2 rounded-full ${DAY_KIND_STYLE[k].dot}`} />
          {DAY_KIND_LABEL[k]}
        </span>
      ))}
      <span className="inline-flex items-center gap-1 text-amber-600 dark:text-amber-400">
        <StickyNote className="w-3 h-3" />
        메모
      </span>
    </div>
  );
}
