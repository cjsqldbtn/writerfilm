import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { BarChart3, BookOpen, CalendarRange, Filter, ListOrdered } from 'lucide-react';
import { statsApi, MAX_PERIOD_DAYS, type WritingLogRow } from '../api/stats';
import { errorMessage } from '../api/client';
import { useNovels } from '../auth/NovelContext';
import { num, ymd } from '../lib/format';
import { ProgressBar } from '../components/dashboard/Card';
import WritingBarChart, { type BarDatum } from '../components/habit/WritingBarChart';
import HabitSection from '../components/habit/HabitSection';
import PeriodSummarySection from '../components/stats/PeriodSummarySection';

const WEEKDAYS = ['일', '월', '화', '수', '목', '금', '토'];

function parseDate(s: string): Date {
  const [y, m, d] = s.split('-').map(Number);
  return new Date(y, m - 1, d);
}

/** 양 끝 포함 일수 */
function daysBetween(from: string, to: string): number {
  return Math.round((parseDate(to).getTime() - parseDate(from).getTime()) / 86_400_000) + 1;
}

type Preset = 'thisMonth' | 'lastMonth' | 'last7' | 'last30' | 'thisYear';

function presetRange(p: Preset): { from: string; to: string } {
  const t = new Date();
  const y = t.getFullYear();
  const m = t.getMonth();
  switch (p) {
    case 'thisMonth':
      return { from: ymd(new Date(y, m, 1)), to: ymd(new Date(y, m + 1, 0)) };
    case 'lastMonth':
      return { from: ymd(new Date(y, m - 1, 1)), to: ymd(new Date(y, m, 0)) };
    case 'last7':
      return { from: ymd(new Date(y, m, t.getDate() - 6)), to: ymd(t) };
    case 'last30':
      return { from: ymd(new Date(y, m, t.getDate() - 29)), to: ymd(t) };
    case 'thisYear':
      return { from: ymd(new Date(y, 0, 1)), to: ymd(t) };
  }
}

const PRESETS: { key: Preset; label: string }[] = [
  { key: 'thisMonth', label: '이번 달' },
  { key: 'lastMonth', label: '지난 달' },
  { key: 'last7', label: '최근 7일' },
  { key: 'last30', label: '최근 30일' },
  { key: 'thisYear', label: '올해' },
];

const inputCls =
  'px-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-400';

/** 전체 작업 확인 페이지 (설계서 5.4) + 집필 습관·휴식일 통계 (설계서 5.7) */
export default function StatsPage() {
  const { novels } = useNovels();
  const initial = useMemo(() => presetRange('thisMonth'), []);
  const [from, setFrom] = useState(initial.from);
  const [to, setTo] = useState(initial.to);
  const [novelId, setNovelId] = useState<number | null>(null);
  const [rows, setRows] = useState<WritingLogRow[] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [unit, setUnit] = useState<'day' | 'month'>('day');

  const rangeError = useMemo(() => {
    if (!from || !to) return '조회 시작일과 종료일을 입력하세요.';
    if (from > to) return '조회 시작일은 종료일보다 늦을 수 없습니다.';
    if (daysBetween(from, to) > MAX_PERIOD_DAYS) return `조회 기간은 최대 ${MAX_PERIOD_DAYS}일까지 가능합니다.`;
    return null;
  }, [from, to]);

  /** 늦게 도착한 이전 조건의 응답을 무시하기 위한 요청 번호 */
  const requestRef = useRef(0);
  const load = useCallback(async () => {
    if (rangeError) return;
    const id = ++requestRef.current;
    setLoading(true);
    setError(null);
    try {
      const result = await statsApi.writingLogs(from, to, novelId);
      if (id === requestRef.current) setRows(result);
    } catch (e) {
      if (id === requestRef.current) setError(errorMessage(e, '집필 기록을 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [from, to, novelId, rangeError]);

  useEffect(() => {
    load();
  }, [load]);

  // 기간이 길면 월별 그래프를 기본으로
  const totalDays = rangeError ? 0 : daysBetween(from, to);
  useEffect(() => {
    setUnit(totalDays > 62 ? 'month' : 'day');
  }, [totalDays]);

  const list = useMemo(() => rows ?? [], [rows]);

  const totals = useMemo(() => {
    const added = list.reduce((s, r) => s + r.addedCount, 0);
    const deleted = list.reduce((s, r) => s + r.deletedCount, 0);
    const days = new Set(list.filter((r) => r.addedCount > 0 || r.deletedCount > 0).map((r) => r.date)).size;
    return { added, deleted, net: added - deleted, days };
  }, [list]);

  const chartData = useMemo<BarDatum[]>(() => {
    if (rangeError) return [];
    const byDate = new Map<string, { added: number; deleted: number }>();
    for (const r of list) {
      const k = unit === 'day' ? r.date : r.date.slice(0, 7);
      const v = byDate.get(k) ?? { added: 0, deleted: 0 };
      v.added += r.addedCount;
      v.deleted += r.deletedCount;
      byDate.set(k, v);
    }
    const out: BarDatum[] = [];
    const end = parseDate(to);
    if (unit === 'day') {
      for (let d = parseDate(from); d <= end; d = new Date(d.getFullYear(), d.getMonth(), d.getDate() + 1)) {
        const k = ymd(d);
        const v = byDate.get(k);
        out.push({
          key: k,
          label: `${d.getMonth() + 1}/${d.getDate()}`,
          title: `${k} (${WEEKDAYS[d.getDay()]})`,
          added: v?.added ?? 0,
          deleted: v?.deleted ?? 0,
        });
      }
    } else {
      const start = parseDate(from);
      for (let d = new Date(start.getFullYear(), start.getMonth(), 1); d <= end; d = new Date(d.getFullYear(), d.getMonth() + 1, 1)) {
        const k = ymd(d).slice(0, 7);
        const v = byDate.get(k);
        out.push({
          key: k,
          label: `${d.getMonth() + 1}월`,
          title: `${d.getFullYear()}년 ${d.getMonth() + 1}월`,
          added: v?.added ?? 0,
          deleted: v?.deleted ?? 0,
        });
      }
    }
    return out;
  }, [list, unit, from, to, rangeError]);

  // 작품별 작성량
  const byNovel = useMemo(() => {
    const map = new Map<number, { novelId: number; title: string; novelDeleted: boolean; added: number; deleted: number }>();
    for (const r of list) {
      const v =
        map.get(r.novelId) ?? { novelId: r.novelId, title: r.novelTitle, novelDeleted: r.novelDeleted, added: 0, deleted: 0 };
      v.added += r.addedCount;
      v.deleted += r.deletedCount;
      map.set(r.novelId, v);
    }
    return [...map.values()].sort((a, b) => b.added - a.added);
  }, [list]);

  const sortedRows = useMemo(
    () => [...list].sort((a, b) => b.date.localeCompare(a.date) || a.novelTitle.localeCompare(b.novelTitle)),
    [list],
  );

  // 목표 대비 달성률 (현재 원고 글자 수 기준, 필터한 작품 또는 전체)
  const progressNovels = novelId == null ? novels : novels.filter((n) => n.novelId === novelId);

  const applyPreset = (p: Preset) => {
    const r = presetRange(p);
    setFrom(r.from);
    setTo(r.to);
  };

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-6xl mx-auto">
      {/* 필터 */}
      <div className="p-4 sm:p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3">
        <div className="flex flex-wrap items-end gap-3">
          <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
            <span className="flex items-center gap-1">
              <CalendarRange className="w-3.5 h-3.5" />
              조회 기간
            </span>
            <span className="flex items-center gap-1.5">
              <input type="date" value={from} max={to} onChange={(e) => setFrom(e.target.value)} className={inputCls} />
              <span>~</span>
              <input type="date" value={to} min={from} onChange={(e) => setTo(e.target.value)} className={inputCls} />
            </span>
          </label>
          <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
            <span className="flex items-center gap-1">
              <Filter className="w-3.5 h-3.5" />
              작품
            </span>
            <select
              value={novelId ?? ''}
              onChange={(e) => setNovelId(e.target.value ? Number(e.target.value) : null)}
              className={`${inputCls} min-w-40 max-w-64`}
            >
              <option value="">전체 작품</option>
              {novels.map((n) => (
                <option key={n.novelId} value={n.novelId}>
                  {n.title}
                </option>
              ))}
            </select>
          </label>
          <div className="flex flex-wrap gap-1">
            {PRESETS.map((p) => (
              <button
                key={p.key}
                type="button"
                onClick={() => applyPreset(p.key)}
                className="px-2.5 py-1.5 rounded-lg text-xs font-semibold bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700"
              >
                {p.label}
              </button>
            ))}
          </div>
        </div>
        {rangeError && <p className="text-xs text-red-500">{rangeError}</p>}
      </div>

      {rangeError ? null : error ? (
        <div className="p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 text-center text-sm text-red-500 space-y-2">
          <p>{error}</p>
          <button type="button" onClick={load} className="text-xs underline">
            다시 시도
          </button>
        </div>
      ) : rows == null ? (
        <div className="py-16 text-center text-sm text-slate-400">불러오는 중…</div>
      ) : (
        <div className={`space-y-5 transition-opacity ${loading ? 'opacity-50' : ''}`}>
          {/* 기간 합계 */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
            <SumCard label="총 추가 글자" value={`+${num(totals.added)}자`} tone="text-emerald-600 dark:text-emerald-400" />
            <SumCard label="총 삭제 글자" value={`-${num(totals.deleted)}자`} tone="text-rose-500" />
            <SumCard label="순증가" value={`${num(totals.net)}자`} />
            <SumCard label="기록 있는 날" value={`${num(totals.days)}일`} sub={`/ ${num(totalDays)}일`} />
          </div>

          {/* 그래프 */}
          <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 className="font-bold text-base flex items-center gap-2">
                <BarChart3 className="w-4 h-4 text-indigo-600" />
                {unit === 'day' ? '일별' : '월별'} 작성량
              </h3>
              <div className="inline-flex rounded-lg bg-slate-100 dark:bg-slate-800 p-0.5 text-xs font-semibold">
                {(['day', 'month'] as const).map((u) => (
                  <button
                    key={u}
                    type="button"
                    onClick={() => setUnit(u)}
                    className={`px-2.5 py-1 rounded-md ${
                      unit === u ? 'bg-white dark:bg-slate-900 shadow-sm text-indigo-600 dark:text-indigo-400' : 'text-slate-500'
                    }`}
                  >
                    {u === 'day' ? '일별' : '월별'}
                  </button>
                ))}
              </div>
            </div>
            <WritingBarChart data={chartData} />
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
            {/* 작품별 작성량 */}
            <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3">
              <h3 className="font-bold text-sm flex items-center gap-2">
                <BookOpen className="w-4 h-4 text-indigo-600" />
                작품별 작성량 (기간)
              </h3>
              {byNovel.length === 0 ? (
                <p className="py-6 text-center text-xs text-slate-400">이 기간에는 집필 기록이 없습니다.</p>
              ) : (
                <ul className="space-y-3">
                  {byNovel.map((n) => (
                    <li key={n.novelId} className="space-y-1">
                      <div className="flex justify-between gap-2 text-xs">
                        <span className="font-semibold truncate">
                          {n.title}
                          {n.novelDeleted && <DeletedBadge />}
                        </span>
                        <span className="shrink-0 text-slate-500 dark:text-slate-400">
                          <span className="text-emerald-600 dark:text-emerald-400">+{num(n.added)}</span> /{' '}
                          <span className="text-rose-500">-{num(n.deleted)}</span> ·{' '}
                          <strong className="text-slate-700 dark:text-slate-200">{num(n.added - n.deleted)}자</strong>
                        </span>
                      </div>
                      <ProgressBar rate={totals.added > 0 ? (n.added / totals.added) * 100 : 0} color="bg-emerald-500" />
                    </li>
                  ))}
                </ul>
              )}
            </div>

            {/* 목표 대비 달성률 */}
            <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3">
              <h3 className="font-bold text-sm">목표 대비 달성률 (현재 원고 기준)</h3>
              {progressNovels.length === 0 ? (
                <p className="py-6 text-center text-xs text-slate-400">등록한 작품이 없습니다.</p>
              ) : (
                <ul className="space-y-3">
                  {progressNovels.map((n) => (
                    <li key={n.novelId} className="space-y-1">
                      <div className="flex justify-between gap-2 text-xs">
                        <span className="font-semibold truncate">{n.title}</span>
                        <span className="shrink-0 text-slate-500 dark:text-slate-400">
                          {num(n.currentWordCount)} / {n.targetWordCount > 0 ? `${num(n.targetWordCount)}자` : '목표 없음'} ·{' '}
                          <strong className="text-indigo-600 dark:text-indigo-400">
                            {n.progressRate != null ? `${n.progressRate.toFixed(1)}%` : '-'}
                          </strong>
                        </span>
                      </div>
                      <ProgressBar rate={n.progressRate} />
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>

          {/* 집필 기록 표 */}
          <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-4">
            <h3 className="font-bold text-base flex items-center gap-2">
              <ListOrdered className="w-4 h-4 text-indigo-600" />
              일별 집필 활동 로그 (추가 · 삭제 · 순증가)
            </h3>
            {sortedRows.length === 0 ? (
              <p className="py-8 text-center text-xs text-slate-400">이 기간에는 집필 기록이 없습니다.</p>
            ) : (
              <div className="overflow-x-auto max-h-[520px] overflow-y-auto">
                <table className="w-full min-w-[480px] text-xs text-left border-collapse">
                  <thead className="sticky top-0 bg-white dark:bg-slate-900">
                    <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-400">
                      <th className="py-2.5 font-semibold">날짜</th>
                      <th className="py-2.5 font-semibold">작품명</th>
                      <th className="py-2.5 font-semibold text-right">추가 글자</th>
                      <th className="py-2.5 font-semibold text-right">삭제 글자</th>
                      <th className="py-2.5 font-semibold text-right">순증가</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {sortedRows.map((r) => (
                      <tr key={`${r.date}-${r.novelId}`}>
                        <td className="py-3 font-semibold whitespace-nowrap">{r.date}</td>
                        <td className={`py-3 pr-2 ${r.novelDeleted ? 'text-slate-400 dark:text-slate-500' : ''}`}>
                          {r.novelTitle}
                          {r.novelDeleted && <DeletedBadge />}
                        </td>
                        <td className="py-3 text-right text-emerald-600 dark:text-emerald-400 font-semibold whitespace-nowrap">
                          +{num(r.addedCount)}자
                        </td>
                        <td className="py-3 text-right text-rose-500 whitespace-nowrap">-{num(r.deletedCount)}자</td>
                        <td className={`py-3 text-right font-bold whitespace-nowrap ${r.netCount < 0 ? 'text-rose-500' : ''}`}>
                          {num(r.netCount)}자
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot className="sticky bottom-0 bg-slate-50 dark:bg-slate-850">
                    <tr className="border-t-2 border-slate-200 dark:border-slate-700 font-bold">
                      <td className="py-3 px-1" colSpan={2}>
                        합계 ({num(sortedRows.length)}건)
                      </td>
                      <td className="py-3 text-right text-emerald-600 dark:text-emerald-400">+{num(totals.added)}자</td>
                      <td className="py-3 text-right text-rose-500">-{num(totals.deleted)}자</td>
                      <td className="py-3 text-right">{num(totals.net)}자</td>
                    </tr>
                  </tfoot>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      <PeriodSummarySection
        novelId={novelId}
        novelTitle={novelId == null ? undefined : novels.find((n) => n.novelId === novelId)?.title}
      />

      <HabitSection />
    </div>
  );
}

/** 소프트 삭제된 작품의 기록 표시 (기록은 통계에 계속 포함된다) */
function DeletedBadge() {
  return (
    <span
      className="ml-1.5 inline-block align-middle text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-500 dark:text-slate-400 whitespace-nowrap"
      title="삭제된 작품의 기록입니다. 집필 기록은 통계에 그대로 포함됩니다."
    >
      삭제된 작품
    </span>
  );
}

function SumCard({ label, value, sub, tone = '' }: { label: string; value: string; sub?: string; tone?: string }) {
  return (
    <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card min-w-0">
      <p className="text-xs text-slate-500 dark:text-slate-400 mb-1">{label}</p>
      <p className={`text-lg sm:text-xl font-bold tracking-tight truncate ${tone}`}>
        {value}
        {sub && <span className="ml-1 text-xs font-medium text-slate-400">{sub}</span>}
      </p>
    </div>
  );
}
