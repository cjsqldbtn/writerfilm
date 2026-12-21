import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, CalendarDays, ChevronLeft, ChevronRight, Loader2, Pencil, StickyNote } from 'lucide-react';
import { loadDashboardCalendar, type CalendarDay, type CalendarResponse } from '../../api/dashboard';
import { errorMessage } from '../../api/client';
import { useNovels } from '../../auth/NovelContext';
import MonthCalendar, { DAY_KIND_STYLE, DayKindLegend } from './MonthCalendar';

const WEEKDAY = ['', '월', '화', '수', '목', '금', '토', '일'];
const key = (y: number, m: number) => `${y}-${m}`;

interface Props {
  /** 대시보드 응답에 포함된 이번 달 캘린더 */
  initial: CalendarResponse;
  today: string;
}

/**
 * 대시보드 읽기 전용 월간 캘린더 + 날짜 요약 카드 (설계서 5.1 대시보드 읽기 전용 캘린더 정책).
 * 휴식일 토글·메모 편집은 하지 않으며 '일정 편집' 버튼으로 집필 일정 탭에 위임한다.
 */
export default function DashboardCalendar({ initial, today }: Props) {
  const { novels } = useNovels();
  // 값: 캘린더 + 조회 당시 작품 목록 서명 (null = 대시보드 응답, 항상 유효)
  const cache = useRef(new Map<string, { cal: CalendarResponse; sig: string | null }>());
  const novelSig = novels.map((n) => `${n.novelId}:${n.title}`).join('|');
  const [ym, setYm] = useState({ year: initial.year, month: initial.month });
  const [calendar, setCalendar] = useState<CalendarResponse>(initial);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [selectedDate, setSelectedDate] = useState<string | null>(today);

  // 대시보드가 새로 로드되면 이번 달 캐시를 갱신
  useEffect(() => {
    cache.current = new Map([[key(initial.year, initial.month), { cal: initial, sig: null }]]);
    setYm({ year: initial.year, month: initial.month });
    setCalendar(initial);
    setError(null);
  }, [initial]);

  useEffect(() => {
    const k = key(ym.year, ym.month);
    const cached = cache.current.get(k);
    if (cached && (cached.sig === null || cached.sig === novelSig)) {
      setCalendar(cached.cal);
      setError(null);
      return;
    }
    let cancelled = false;
    setLoading(true);
    setError(null);
    loadDashboardCalendar(ym.year, ym.month, novels)
      .then((c) => {
        if (cancelled) return;
        cache.current.set(k, { cal: c, sig: novelSig });
        setCalendar(c);
      })
      .catch((e) => !cancelled && setError(errorMessage(e, '캘린더를 불러오지 못했습니다.')))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
    // novelSig가 바뀔 때만 다시 조회하면 충분하다 (novels는 같은 서명이면 같은 내용)
  }, [ym, novelSig]);

  const move = (delta: number) => {
    setYm(({ year, month }) => {
      const d = new Date(year, month - 1 + delta, 1);
      return { year: d.getFullYear(), month: d.getMonth() + 1 };
    });
  };

  const shown = calendar.year === ym.year && calendar.month === ym.month ? calendar : null;
  const selected = shown?.days.find((d) => d.date === selectedDate) ?? null;
  const isCurrentMonth = ym.year === initial.year && ym.month === initial.month;

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
      <div className="lg:col-span-8 p-4 sm:p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="font-bold text-sm flex items-center gap-1.5">
              <CalendarDays className="w-4 h-4 text-indigo-600" />
              월간 일정 요약
              <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-400">
                읽기 전용
              </span>
            </h3>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
              전체 공통 일정 기준입니다. 날짜를 누르면 오른쪽에 일정과 메모가 표시됩니다.
            </p>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => move(-1)}
              className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
              aria-label="이전 달"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <span className="text-sm font-bold w-24 text-center">
              {ym.year}년 {ym.month}월
            </span>
            <button
              type="button"
              onClick={() => move(1)}
              className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
              aria-label="다음 달"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
            {!isCurrentMonth && (
              <button
                type="button"
                onClick={() => {
                  setYm({ year: initial.year, month: initial.month });
                  setSelectedDate(today);
                }}
                className="ml-1 px-2 py-1 rounded-lg text-[11px] font-semibold bg-slate-100 dark:bg-slate-800 hover:bg-slate-200 dark:hover:bg-slate-700"
              >
                이번 달
              </button>
            )}
          </div>
        </div>

        {error ? (
          <div className="py-12 text-center text-xs text-red-500">
            {error}
            <button
              type="button"
              className="ml-2 underline"
              onClick={() => {
                setError(null);
                setYm((v) => ({ ...v }));
              }}
            >
              다시 시도
            </button>
          </div>
        ) : !shown || loading ? (
          <div className="py-16 flex justify-center text-slate-400">
            <Loader2 className="w-5 h-5 animate-spin" />
          </div>
        ) : (
          <MonthCalendar
            calendar={shown}
            today={today}
            selectedDate={selectedDate}
            onSelect={(d) => setSelectedDate(d.date)}
          />
        )}

        <div className="mt-4 pt-3 border-t border-slate-100 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2">
          <DayKindLegend />
          {shown && (
            <span className="text-[11px] text-slate-500 dark:text-slate-400">
              집필 가능 <strong className="text-slate-800 dark:text-slate-200">{shown.writableDays}일</strong> · 휴식{' '}
              <strong className="text-sky-600 dark:text-sky-400">{shown.restDays}일</strong>
            </span>
          )}
        </div>
      </div>

      <div className="lg:col-span-4">
        <DaySummaryCard day={selected} />
      </div>
    </div>
  );
}

/** 선택한 날짜의 일정 유형 + 메모 요약 (읽기 전용) */
function DaySummaryCard({ day }: { day: CalendarDay | null }) {
  return (
    <div className="h-full p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <h4 className="font-bold text-sm">날짜 요약</h4>
        <Link
          to="/calendar"
          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-[11px] font-semibold"
        >
          <Pencil className="w-3 h-3" />
          일정 편집
        </Link>
      </div>

      {!day ? (
        <p className="text-xs text-slate-400 py-6 text-center">캘린더에서 날짜를 선택하세요.</p>
      ) : (
        <>
          <div className={`p-3.5 rounded-xl border ${DAY_KIND_STYLE[day.kind].cell} space-y-1.5`}>
            <div className="flex items-center justify-between">
              <span className="text-sm font-bold">
                {Number(day.date.slice(5, 7))}월 {Number(day.date.slice(8))}일 ({WEEKDAY[day.dayOfWeek]})
              </span>
              <span className={`text-[11px] ${DAY_KIND_STYLE[day.kind].badge}`}>{day.kindLabel}</span>
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              {day.writable ? '집필 가능일 (일일 목표 계산에 포함)' : '휴식일 (일일 목표 계산에서 제외)'}
            </p>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">적용 설정: {day.sourceDescription}</p>
            {day.reason && <p className="text-[11px] text-slate-600 dark:text-slate-300">사유: {day.reason}</p>}
            {day.sourceMemo && <p className="text-[11px] text-slate-600 dark:text-slate-300">설정 메모: {day.sourceMemo}</p>}
            {day.conflict && (
              <p className="text-[11px] text-amber-600 dark:text-amber-400 flex items-start gap-1">
                <AlertTriangle className="w-3 h-3 mt-0.5 shrink-0" />
                우선순위가 낮아 적용되지 않은 다른 설정이 있습니다.
              </p>
            )}
          </div>

          <div>
            <div className="text-xs font-bold mb-2 flex items-center gap-1">
              <StickyNote className="w-3.5 h-3.5 text-amber-500" />
              날짜 메모 {day.memos.length > 0 && <span className="text-slate-400 font-medium">{day.memos.length}개</span>}
            </div>
            {day.memos.length === 0 ? (
              <p className="text-[11px] text-slate-400">등록된 메모가 없습니다.</p>
            ) : (
              <ul className="space-y-2">
                {day.memos.map((m) => (
                  <li
                    key={m.memoId}
                    className="p-2.5 rounded-lg bg-amber-50/70 dark:bg-amber-950/30 border border-amber-200/60 dark:border-amber-900/60"
                  >
                    <span
                      className={`inline-block mb-1 text-[10px] font-semibold px-1.5 py-0.5 rounded ${
                        m.scope === 'NOVEL'
                          ? 'bg-indigo-100 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                          : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                      }`}
                    >
                      {m.scope === 'NOVEL' ? (m.novelTitle ?? '작품 전용') : '전체 공통'}
                    </span>
                    <p className="text-xs whitespace-pre-wrap break-words">{m.content}</p>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </>
      )}
    </div>
  );
}
