import { AlertTriangle, StickyNote } from 'lucide-react';
import type { CalendarDay } from '../../api/schedule';
import { KIND_STYLE } from './ui';

const HEADERS = ['일', '월', '화', '수', '목', '금', '토'];

interface Props {
  days: CalendarDay[];
  selectedDate: string | null;
  today: string;
  /** 작품 범위 보기일 때 작품 전용 설정이 적용된 날을 표시 */
  novelView: boolean;
  onSelect: (date: string) => void;
}

export default function MonthGrid({ days, selectedDate, today, novelView, onSelect }: Props) {
  if (days.length === 0) return null;
  // 일요일 시작 달력: dayOfWeek(월=1~일=7) % 7 = 앞쪽 빈 칸 수
  const leading = days[0].dayOfWeek % 7;

  return (
    <div>
      <div className="grid grid-cols-7 gap-1 sm:gap-1.5 text-center text-[11px] font-bold text-slate-400 pb-2">
        {HEADERS.map((h, i) => (
          <div key={h} className={i === 0 ? 'text-red-500' : i === 6 ? 'text-indigo-500' : ''}>
            {h}
          </div>
        ))}
      </div>
      <div className="grid grid-cols-7 gap-1 sm:gap-1.5">
        {Array.from({ length: leading }, (_, i) => (
          <div key={`blank-${i}`} aria-hidden />
        ))}
        {days.map((d) => {
          const style = KIND_STYLE[d.kind];
          const dayNo = Number(d.date.slice(8, 10));
          const isToday = d.date === today;
          const isSelected = d.date === selectedDate;
          const memoCount = d.memos.length;
          return (
            <button
              key={d.date}
              type="button"
              onClick={() => onSelect(d.date)}
              aria-pressed={isSelected}
              aria-label={`${d.date} ${d.kindLabel}${d.conflict ? ', 설정 충돌' : ''}${memoCount ? `, 메모 ${memoCount}개` : ''}`}
              title={`${d.sourceDescription}${d.reason ? ` · ${d.reason}` : ''}${
                d.rangeGroupId != null && d.rangeStart && d.rangeEnd ? ` · 기간 ${d.rangeStart}~${d.rangeEnd}` : ''
              }${d.snapshotApplied ? ' · 과거 일정(고정됨)' : ''}`}
              className={`relative p-1 sm:p-2 rounded-lg sm:rounded-xl border text-left min-h-[54px] sm:min-h-[76px] flex flex-col justify-between transition-all hover:shadow-sm ${
                style.cell
              } ${isSelected ? 'ring-2 ring-indigo-500 ring-offset-1 ring-offset-white dark:ring-offset-slate-900' : isToday ? 'ring-1 ring-indigo-400' : ''}`}
            >
              <div className="flex items-center justify-between w-full gap-0.5">
                <span
                  className={`text-xs font-bold ${
                    d.dayOfWeek === 7 ? 'text-red-500' : d.dayOfWeek === 6 ? 'text-indigo-500' : ''
                  }`}
                >
                  {dayNo}
                </span>
                <span className="flex items-center gap-0.5">
                  {d.conflict && <AlertTriangle className="w-3 h-3 text-rose-500" aria-hidden />}
                  {memoCount > 0 && (
                    <span className="inline-flex items-center text-[9px] font-bold text-amber-600 dark:text-amber-400">
                      <StickyNote className="w-3 h-3" aria-hidden />
                      <span className="hidden sm:inline">{memoCount}</span>
                    </span>
                  )}
                </span>
              </div>
              <div className="mt-1 flex flex-wrap items-center gap-1">
                {/* 휴대폰: 색 점만, 태블릿 이상: 라벨 배지 */}
                <span className={`sm:hidden w-2 h-2 rounded-full ${style.dot}`} aria-hidden />
                <span className={`hidden sm:inline text-[10px] font-bold px-1.5 py-0.5 rounded ${style.badge}`}>
                  {style.label}
                </span>
                {novelView && d.sourceScope === 'NOVEL' && (
                  <span className="hidden md:inline text-[9px] font-bold px-1 rounded bg-violet-100 dark:bg-violet-950 text-violet-700 dark:text-violet-300">
                    작품
                  </span>
                )}
                {isToday && (
                  <span className="hidden sm:inline text-[9px] font-bold px-1 rounded bg-indigo-600 text-white">오늘</span>
                )}
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}
