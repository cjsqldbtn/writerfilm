import { useCallback, useEffect, useRef, useState } from 'react';
import { AlertTriangle, CalendarDays, ChevronLeft, ChevronRight, Loader2, MousePointerClick, RotateCw, StickyNote } from 'lucide-react';
import { errorMessage } from '../api/client';
import { scheduleApi, type CalendarResponse } from '../api/schedule';
import { useNovels } from '../auth/NovelContext';
import { ymd } from '../lib/format';
import DayPanel from '../components/calendar/DayPanel';
import MonthGrid from '../components/calendar/MonthGrid';
import RangeRestForm from '../components/calendar/RangeRestForm';
import RegularRestPanel from '../components/calendar/RegularRestPanel';
import { btnGhost, card, ErrorText, KIND_ORDER, KIND_STYLE } from '../components/calendar/ui';

type ViewScope = 'GLOBAL' | 'NOVEL';
const SCOPE_KEY = 'writerfilm.calendarScope';
const NOVEL_MEMOS_KEY = 'writerfilm.calendarIncludeNovelMemos';

export default function CalendarPage() {
  const { selected } = useNovels();
  const today = ymd(new Date());
  const [scopePref, setScopePref] = useState<ViewScope>(() =>
    localStorage.getItem(SCOPE_KEY) === 'NOVEL' ? 'NOVEL' : 'GLOBAL',
  );
  const scope: ViewScope = scopePref === 'NOVEL' && selected ? 'NOVEL' : 'GLOBAL';
  const novelId = scope === 'NOVEL' && selected ? selected.novelId : null;
  const scopeName = scope === 'GLOBAL' ? '전체 작품 공통' : `현재 작품 전용 (${selected?.title ?? ''})`;
  // 전체 공통 보기에서 작품별 메모도 함께 볼지 (기본: 함께 보기)
  const [includeNovelMemosPref, setIncludeNovelMemosPref] = useState(
    () => localStorage.getItem(NOVEL_MEMOS_KEY) !== 'false',
  );
  const includeNovelMemos = scope === 'GLOBAL' && includeNovelMemosPref;

  const [ym, setYm] = useState(() => {
    const d = new Date();
    return { year: d.getFullYear(), month: d.getMonth() + 1 };
  });
  const [data, setData] = useState<CalendarResponse | null>(null);
  /** data를 받아온 요청의 includeNovelMemos 값 (토글 직후 이전 데이터를 보여주지 않기 위함) */
  const [dataWithNovelMemos, setDataWithNovelMemos] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedDate, setSelectedDate] = useState<string | null>(today);
  const requestId = useRef(0);

  const load = useCallback(async () => {
    const id = ++requestId.current;
    setLoading(true);
    try {
      const res = await scheduleApi.calendar(ym.year, ym.month, novelId, includeNovelMemos);
      if (id !== requestId.current) return;
      setData(res);
      setDataWithNovelMemos(includeNovelMemos);
      setError(null);
    } catch (e) {
      if (id !== requestId.current) return;
      setError(errorMessage(e, '캘린더를 불러오지 못했습니다.'));
    } finally {
      if (id === requestId.current) setLoading(false);
    }
  }, [ym.year, ym.month, novelId, includeNovelMemos]);

  useEffect(() => {
    void load();
  }, [load]);

  const changeScope = (s: ViewScope) => {
    setScopePref(s);
    localStorage.setItem(SCOPE_KEY, s);
  };

  const toggleNovelMemos = (v: boolean) => {
    setIncludeNovelMemosPref(v);
    localStorage.setItem(NOVEL_MEMOS_KEY, String(v));
  };

  const moveMonth = (delta: number) => {
    const d = new Date(ym.year, ym.month - 1 + delta, 1);
    const next = { year: d.getFullYear(), month: d.getMonth() + 1 };
    setYm(next);
    setData(null);
    const prefix = `${next.year}-${String(next.month).padStart(2, '0')}`;
    setSelectedDate(today.startsWith(prefix) ? today : null);
  };

  const goToday = () => {
    const d = new Date();
    setYm({ year: d.getFullYear(), month: d.getMonth() + 1 });
    setSelectedDate(today);
  };

  const isCurrentData =
    data != null &&
    data.year === ym.year &&
    data.month === ym.month &&
    data.novelId === novelId &&
    dataWithNovelMemos === includeNovelMemos;
  const days = isCurrentData ? data.days : [];
  const selectedDay = days.find((d) => d.date === selectedDate) ?? null;
  const conflictCount = days.filter((d) => d.conflict).length;
  const memoDays = days.filter((d) => d.hasMemo).length;

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-7xl mx-auto">
      {/* 범위 선택 */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="inline-flex p-1 rounded-xl bg-slate-100 dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 self-start">
          {(['GLOBAL', 'NOVEL'] as const).map((s) => {
            const disabled = s === 'NOVEL' && !selected;
            return (
              <button
                key={s}
                type="button"
                disabled={disabled}
                aria-pressed={scope === s}
                onClick={() => changeScope(s)}
                title={disabled ? '작품을 먼저 만들거나 선택하세요' : undefined}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors disabled:opacity-40 disabled:cursor-not-allowed max-w-[60vw] truncate ${
                  scope === s
                    ? 'bg-white dark:bg-slate-800 text-indigo-600 dark:text-indigo-400 shadow-sm'
                    : 'text-slate-500 dark:text-slate-400 hover:text-slate-700 dark:hover:text-slate-200'
                }`}
              >
                {s === 'GLOBAL' ? '전체 작품 공통' : `현재 작품 전용${selected ? ` · ${selected.title}` : ''}`}
              </button>
            );
          })}
        </div>
        <p className="text-[11px] text-slate-500 dark:text-slate-400 break-keep">
          {scope === 'GLOBAL'
            ? '모든 작품에 공통으로 적용되는 일정을 보고 편집합니다.'
            : '전체 공통 일정 위에 이 작품 전용 설정을 더한 최종 일정입니다. 새로 등록하는 항목은 이 작품에만 적용됩니다.'}
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
        {/* 달력 */}
        <div className={`lg:col-span-8 ${card}`}>
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <div className="min-w-0">
              <h3 className="font-bold text-base flex items-center gap-2">
                <CalendarDays className="w-4 h-4 text-indigo-600" />
                {ym.year}년 {ym.month}월 집필 & 휴식일 캘린더
                {loading && <Loader2 className="w-3.5 h-3.5 animate-spin text-slate-400" />}
              </h3>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                날짜를 클릭하면 휴식일 · 예외 집필일 · 메모를 관리할 수 있습니다.
              </p>
            </div>
            <div className="flex items-center gap-1">
              <button type="button" className={`${btnGhost} px-2`} onClick={() => moveMonth(-1)} aria-label="이전 달">
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button type="button" className={btnGhost} onClick={goToday}>
                오늘
              </button>
              <button type="button" className={`${btnGhost} px-2`} onClick={() => moveMonth(1)} aria-label="다음 달">
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-1.5 text-[11px] mb-3">
            {KIND_ORDER.map((k) => (
              <span key={k} className={`inline-flex items-center px-2 py-0.5 rounded font-semibold ${KIND_STYLE[k].badge}`}>
                {KIND_STYLE[k].label}
              </span>
            ))}
            <span className="inline-flex items-center gap-1 text-slate-500 dark:text-slate-400 ml-1">
              <AlertTriangle className="w-3 h-3 text-rose-500" /> 설정 충돌
            </span>
            <span className="inline-flex items-center gap-1 text-slate-500 dark:text-slate-400">
              <StickyNote className="w-3 h-3 text-amber-500" /> 메모
            </span>
            {scope === 'GLOBAL' && (
              <label className="ml-auto inline-flex items-center gap-1.5 text-slate-500 dark:text-slate-400 cursor-pointer select-none">
                <input
                  type="checkbox"
                  className="accent-indigo-600"
                  checked={includeNovelMemosPref}
                  onChange={(e) => toggleNovelMemos(e.target.checked)}
                />
                작품별 메모도 보기
              </label>
            )}
          </div>

          {error && !isCurrentData ? (
            <div className="py-10 flex flex-col items-center gap-3">
              <ErrorText message={error} />
              <button type="button" className={btnGhost} onClick={() => void load()}>
                <RotateCw className="w-3.5 h-3.5" /> 다시 시도
              </button>
            </div>
          ) : !isCurrentData ? (
            <div className="py-16 flex justify-center text-slate-400">
              <Loader2 className="w-6 h-6 animate-spin" />
            </div>
          ) : (
            <>
              {error && <div className="mb-3"><ErrorText message={error} /></div>}
              <MonthGrid
                days={days}
                selectedDate={selectedDate}
                today={today}
                novelView={scope === 'NOVEL'}
                onSelect={setSelectedDate}
              />
              <div className="mt-4 grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
                <Stat label="이번 달 집필일" value={`${data.writableDays}일`} tone="text-indigo-600 dark:text-indigo-400" />
                <Stat label="이번 달 휴식일" value={`${data.restDays}일`} tone="text-sky-600 dark:text-sky-400" />
                <Stat label="설정 충돌" value={`${conflictCount}일`} tone={conflictCount ? 'text-rose-600 dark:text-rose-400' : ''} />
                <Stat label="메모 있는 날" value={`${memoDays}일`} tone="text-amber-600 dark:text-amber-400" />
              </div>
            </>
          )}
        </div>

        {/* 날짜 상세 */}
        <div className="lg:col-span-4 lg:sticky lg:top-4">
          {selectedDay ? (
            <DayPanel
              key={`${selectedDay.date}-${novelId ?? 'global'}`}
              day={selectedDay}
              novelId={novelId}
              novelTitle={scope === 'NOVEL' ? selected?.title ?? null : null}
              showMemoNovelTitle={includeNovelMemos}
              onChanged={load}
              onClose={() => setSelectedDate(null)}
            />
          ) : (
            <div className={`${card} text-center py-10 space-y-2`}>
              <MousePointerClick className="w-6 h-6 mx-auto text-slate-300 dark:text-slate-600" />
              <p className="text-sm font-semibold">날짜를 선택하세요</p>
              <p className="text-xs text-slate-500 dark:text-slate-400 break-keep">
                달력에서 날짜를 누르면 최종 일정과 적용 근거를 확인하고, 일회성 휴식 · 예외 집필일 · 메모를 등록할 수 있습니다.
              </p>
            </div>
          )}
        </div>
      </div>

      {/* 정기 휴식 / 기간 휴식 */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
        <div className="lg:col-span-8">
          <RegularRestPanel key={novelId ?? 'global'} novelId={novelId} scopeName={scopeName} onChanged={load} />
        </div>
        <div className="lg:col-span-4">
          <RangeRestForm
            key={novelId ?? 'global'}
            novelId={novelId}
            scopeName={scopeName}
            defaultDate={selectedDate}
            onChanged={load}
          />
          <p className="mt-3 px-1 text-[11px] text-slate-400 break-keep">
            공휴일은 자동으로 등록되지 않습니다. 쉬려는 공휴일은 일회성 휴식이나 기간 휴식에서 사유를 '공휴일'로 선택해 등록하세요.
          </p>
        </div>
      </div>
    </div>
  );
}

function Stat({ label, value, tone }: { label: string; value: string; tone: string }) {
  return (
    <div className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800">
      <div className="text-[11px] text-slate-500 dark:text-slate-400">{label}</div>
      <div className={`text-sm font-extrabold ${tone}`}>{value}</div>
    </div>
  );
}
