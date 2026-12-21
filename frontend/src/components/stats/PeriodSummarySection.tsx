import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { CalendarRange, Table2 } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { statsApi, SUMMARY_MAX_YEARS, type SummaryUnit, type WritingLogSummaryRow } from '../../api/stats';
import { num } from '../../lib/format';
import WritingBarChart, { type BarDatum } from '../habit/WritingBarChart';

const p2 = (x: number) => String(x).padStart(2, '0');

/** 'YYYY-MM' → 해당 월 1일 / 말일 'YYYY-MM-DD' */
const monthStart = (ym: string) => `${ym}-01`;
function monthEnd(ym: string): string {
  const [y, m] = ym.split('-').map(Number);
  return `${ym}-${p2(new Date(y, m, 0).getDate())}`;
}

function monthsBetween(fromYm: string, toYm: string): number {
  const [fy, fm] = fromYm.split('-').map(Number);
  const [ty, tm] = toYm.split('-').map(Number);
  return (ty - fy) * 12 + (tm - fm) + 1;
}

type MonthPreset = 'thisYear' | 'last12' | 'last36' | 'last60';
type YearPreset = 'last5' | 'last10';

function monthPreset(p: MonthPreset): { from: string; to: string } {
  const t = new Date();
  const ym = (d: Date) => `${d.getFullYear()}-${p2(d.getMonth() + 1)}`;
  const back = (n: number) => ym(new Date(t.getFullYear(), t.getMonth() - (n - 1), 1));
  switch (p) {
    case 'thisYear':
      return { from: `${t.getFullYear()}-01`, to: `${t.getFullYear()}-12` };
    case 'last12':
      return { from: back(12), to: ym(t) };
    case 'last36':
      return { from: back(36), to: ym(t) };
    case 'last60':
      return { from: back(60), to: ym(t) };
  }
}

function yearPreset(p: YearPreset): { from: number; to: number } {
  const y = new Date().getFullYear();
  return p === 'last5' ? { from: y - 4, to: y } : { from: y - 9, to: y };
}

const MONTH_PRESETS: { key: MonthPreset; label: string }[] = [
  { key: 'thisYear', label: '올해' },
  { key: 'last12', label: '최근 12개월' },
  { key: 'last36', label: '최근 3년' },
  { key: 'last60', label: '최근 5년' },
];
const YEAR_PRESETS: { key: YearPreset; label: string }[] = [
  { key: 'last5', label: '최근 5년' },
  { key: 'last10', label: '최근 10년' },
];

/** 'YYYY-MM' → 'YYYY년 M월', 'YYYY' → 'YYYY년' */
const periodLabel = (period: string) =>
  period.length === 7 ? `${period.slice(0, 4)}년 ${Number(period.slice(5))}월` : `${period}년`;

const inputCls =
  'px-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-400';
const presetBtn =
  'px-2.5 py-1.5 rounded-lg text-xs font-semibold bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700';

interface Props {
  /** 페이지 상단 작품 필터 (null = 전체 작품) */
  novelId: number | null;
  novelTitle?: string;
}

/** 월별 / 연도별 집필 집계 (GET /api/writing-logs/summary, v4.2 B4). 삭제된 작품의 기록도 포함된다. */
export default function PeriodSummarySection({ novelId, novelTitle }: Props) {
  const [unit, setUnit] = useState<SummaryUnit>('MONTH');
  const initialMonths = useMemo(() => monthPreset('last12'), []);
  const initialYears = useMemo(() => yearPreset('last5'), []);
  const [fromMonth, setFromMonth] = useState(initialMonths.from);
  const [toMonth, setToMonth] = useState(initialMonths.to);
  const [fromYear, setFromYear] = useState(String(initialYears.from));
  const [toYear, setToYear] = useState(String(initialYears.to));
  const [rows, setRows] = useState<WritingLogSummaryRow[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  /** 요청 범위 또는 화면 검증 오류 */
  const range = useMemo<{ from: string; to: string } | { error: string }>(() => {
    const max = SUMMARY_MAX_YEARS[unit];
    if (unit === 'MONTH') {
      if (!/^\d{4}-\d{2}$/.test(fromMonth) || !/^\d{4}-\d{2}$/.test(toMonth)) return { error: '시작 월과 종료 월을 입력하세요.' };
      if (fromMonth > toMonth) return { error: '시작 월은 종료 월보다 늦을 수 없습니다.' };
      if (monthsBetween(fromMonth, toMonth) > max * 12) return { error: `월별 집계 기간은 최대 ${max}년(${max * 12}개월)까지 가능합니다.` };
      return { from: monthStart(fromMonth), to: monthEnd(toMonth) };
    }
    const fy = Number(fromYear);
    const ty = Number(toYear);
    if (!/^\d{4}$/.test(fromYear) || !/^\d{4}$/.test(toYear)) return { error: '시작 연도와 종료 연도를 4자리로 입력하세요.' };
    if (fy > ty) return { error: '시작 연도는 종료 연도보다 늦을 수 없습니다.' };
    if (ty - fy + 1 > max) return { error: `연도별 집계 기간은 최대 ${max}년까지 가능합니다.` };
    return { from: `${fy}-01-01`, to: `${ty}-12-31` };
  }, [unit, fromMonth, toMonth, fromYear, toYear]);

  const rangeError = 'error' in range ? range.error : null;
  const reqFrom = 'error' in range ? null : range.from;
  const reqTo = 'error' in range ? null : range.to;

  const requestRef = useRef(0);
  const load = useCallback(async () => {
    if (reqFrom == null || reqTo == null) return;
    const id = ++requestRef.current;
    setLoading(true);
    setError(null);
    try {
      const result = await statsApi.summary(unit, reqFrom, reqTo, novelId);
      if (id === requestRef.current) setRows(result);
    } catch (e) {
      if (id === requestRef.current) setError(errorMessage(e, '기간별 집계를 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [unit, reqFrom, reqTo, novelId]);

  useEffect(() => {
    load();
  }, [load]);

  const list = useMemo(() => rows ?? [], [rows]);
  const totals = useMemo(
    () => ({
      added: list.reduce((s, r) => s + r.addedCount, 0),
      deleted: list.reduce((s, r) => s + r.deletedCount, 0),
      net: list.reduce((s, r) => s + r.netCount, 0),
      days: list.reduce((s, r) => s + r.writingDays, 0),
    }),
    [list],
  );

  const chartData = useMemo<BarDatum[]>(
    () =>
      list.map((r) => ({
        key: r.period,
        label: r.period.length === 7 ? `${Number(r.period.slice(5))}월` : r.period,
        title: `${periodLabel(r.period)} · 순증가 ${num(r.netCount)}자 · 집필일 ${num(r.writingDays)}일`,
        added: r.addedCount,
        deleted: r.deletedCount,
      })),
    [list],
  );

  return (
    <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="font-bold text-base flex items-center gap-2">
            <Table2 className="w-4 h-4 text-indigo-600" />
            {unit === 'MONTH' ? '월별' : '연도별'} 집계
          </h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
            {novelTitle ? `'${novelTitle}' 작품` : '전체 작품(삭제된 작품 포함)'} 기준 · 집필일은 하루 최소 글자 수(설정) 이상 쓴 날입니다.
          </p>
        </div>
        <div className="inline-flex rounded-lg bg-slate-100 dark:bg-slate-800 p-0.5 text-xs font-semibold">
          {(['MONTH', 'YEAR'] as const).map((u) => (
            <button
              key={u}
              type="button"
              onClick={() => setUnit(u)}
              aria-pressed={unit === u}
              className={`px-2.5 py-1 rounded-md ${
                unit === u ? 'bg-white dark:bg-slate-900 shadow-sm text-indigo-600 dark:text-indigo-400' : 'text-slate-500'
              }`}
            >
              {u === 'MONTH' ? '월별' : '연도별'}
            </button>
          ))}
        </div>
      </div>

      <div className="flex flex-wrap items-end gap-3">
        <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
          <span className="flex items-center gap-1">
            <CalendarRange className="w-3.5 h-3.5" />
            집계 기간 (최대 {SUMMARY_MAX_YEARS[unit]}년)
          </span>
          {unit === 'MONTH' ? (
            <span className="flex items-center gap-1.5">
              <input type="month" value={fromMonth} max={toMonth} onChange={(e) => setFromMonth(e.target.value)} className={inputCls} />
              <span>~</span>
              <input type="month" value={toMonth} min={fromMonth} onChange={(e) => setToMonth(e.target.value)} className={inputCls} />
            </span>
          ) : (
            <span className="flex items-center gap-1.5">
              <input
                type="number" inputMode="numeric" min={1900} max={9999} value={fromYear}
                onChange={(e) => setFromYear(e.target.value)} className={`${inputCls} w-24`} aria-label="시작 연도"
              />
              <span>~</span>
              <input
                type="number" inputMode="numeric" min={1900} max={9999} value={toYear}
                onChange={(e) => setToYear(e.target.value)} className={`${inputCls} w-24`} aria-label="종료 연도"
              />
            </span>
          )}
        </label>
        <div className="flex flex-wrap gap-1">
          {unit === 'MONTH'
            ? MONTH_PRESETS.map((p) => (
                <button
                  key={p.key}
                  type="button"
                  className={presetBtn}
                  onClick={() => {
                    const r = monthPreset(p.key);
                    setFromMonth(r.from);
                    setToMonth(r.to);
                  }}
                >
                  {p.label}
                </button>
              ))
            : YEAR_PRESETS.map((p) => (
                <button
                  key={p.key}
                  type="button"
                  className={presetBtn}
                  onClick={() => {
                    const r = yearPreset(p.key);
                    setFromYear(String(r.from));
                    setToYear(String(r.to));
                  }}
                >
                  {p.label}
                </button>
              ))}
        </div>
      </div>

      {rangeError ? (
        <p className="text-xs text-red-500">{rangeError}</p>
      ) : error ? (
        <div className="py-6 text-center text-sm text-red-500 space-y-2">
          <p>{error}</p>
          <button type="button" onClick={load} className="text-xs underline">
            다시 시도
          </button>
        </div>
      ) : rows == null ? (
        <div className="py-10 text-center text-sm text-slate-400">불러오는 중…</div>
      ) : (
        <div className={`space-y-4 transition-opacity ${loading ? 'opacity-50' : ''}`}>
          <WritingBarChart data={chartData} />
          <div className="overflow-x-auto max-h-[420px] overflow-y-auto">
            <table className="w-full min-w-[480px] text-xs text-left border-collapse">
              <thead className="sticky top-0 bg-white dark:bg-slate-900">
                <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-400">
                  <th className="py-2.5 font-semibold">{unit === 'MONTH' ? '월' : '연도'}</th>
                  <th className="py-2.5 font-semibold text-right">추가 글자</th>
                  <th className="py-2.5 font-semibold text-right">삭제 글자</th>
                  <th className="py-2.5 font-semibold text-right">순증가</th>
                  <th className="py-2.5 font-semibold text-right">집필일</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {[...list].reverse().map((r) => {
                  const empty = r.addedCount === 0 && r.deletedCount === 0;
                  return (
                    <tr key={r.period} className={empty ? 'text-slate-400 dark:text-slate-500' : ''}>
                      <td className="py-2.5 font-semibold whitespace-nowrap">{periodLabel(r.period)}</td>
                      <td className={`py-2.5 text-right whitespace-nowrap ${empty ? '' : 'text-emerald-600 dark:text-emerald-400 font-semibold'}`}>
                        +{num(r.addedCount)}자
                      </td>
                      <td className={`py-2.5 text-right whitespace-nowrap ${empty ? '' : 'text-rose-500'}`}>-{num(r.deletedCount)}자</td>
                      <td className={`py-2.5 text-right font-bold whitespace-nowrap ${r.netCount < 0 ? 'text-rose-500' : ''}`}>
                        {num(r.netCount)}자
                      </td>
                      <td className="py-2.5 text-right whitespace-nowrap">{num(r.writingDays)}일</td>
                    </tr>
                  );
                })}
              </tbody>
              <tfoot className="sticky bottom-0 bg-slate-50 dark:bg-slate-850">
                <tr className="border-t-2 border-slate-200 dark:border-slate-700 font-bold">
                  <td className="py-2.5 px-1">합계</td>
                  <td className="py-2.5 text-right text-emerald-600 dark:text-emerald-400">+{num(totals.added)}자</td>
                  <td className="py-2.5 text-right text-rose-500">-{num(totals.deleted)}자</td>
                  <td className="py-2.5 text-right">{num(totals.net)}자</td>
                  <td className="py-2.5 text-right">{num(totals.days)}일</td>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
