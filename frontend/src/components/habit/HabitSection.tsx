import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity, BarChart2, CalendarCheck, CalendarOff, Coffee, Flame, Gauge, Minus, PenTool, Percent, Plus, Trophy,
  TrendingUp, type LucideIcon,
} from 'lucide-react';
import { statsApi, type HabitResponse } from '../../api/stats';
import { errorMessage } from '../../api/client';
import { num, ymd } from '../../lib/format';
import HabitGrass, { HabitLegend } from './HabitGrass';

type PeriodKey = 'recent' | `${number}`;

/** 집필 습관(잔디) + 집필 통계 (설계서 5.7). 기본 기간: 오늘로 끝나는 최근 365일 */
export default function HabitSection() {
  const today = useMemo(() => new Date(), []);
  const thisYear = today.getFullYear();
  const [period, setPeriod] = useState<PeriodKey>('recent');
  const [data, setData] = useState<HabitResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  /** 늦게 도착한 이전 기간의 응답을 무시하기 위한 요청 번호 */
  const requestRef = useRef(0);
  const load = useCallback(async () => {
    const id = ++requestRef.current;
    setLoading(true);
    setError(null);
    try {
      let result: HabitResponse;
      if (period === 'recent') {
        result = await statsApi.habit();
      } else {
        const y = Number(period);
        // 올해는 오늘까지만 조회 (미래 날짜 칸을 그리지 않음)
        result = await statsApi.habit(`${y}-01-01`, y === thisYear ? ymd(today) : `${y}-12-31`);
      }
      if (id === requestRef.current) setData(result);
    } catch (e) {
      if (id === requestRef.current) setError(errorMessage(e, '집필 습관 정보를 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [period, thisYear, today]);

  useEffect(() => {
    load();
  }, [load]);

  const periods: { key: PeriodKey; label: string }[] = [
    { key: 'recent', label: '최근 365일' },
    ...[0, 1, 2].map((i) => ({ key: `${thisYear - i}` as PeriodKey, label: `${thisYear - i}년` })),
  ];

  return (
    <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h3 className="font-bold text-base flex items-center gap-2">
            <Activity className="w-4 h-4 text-emerald-600" />
            집필 습관 (Git 잔디) · 휴식일 통계
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            전체 작품의 일별 총 추가 글자 수 기준입니다. 휴식일은 전체 공통 일정 기준이며, 휴식일에 집필했다면 집필량 색상(하늘색 테두리)으로 표시합니다.
          </p>
        </div>
        <div className="flex flex-wrap gap-1">
          {periods.map((p) => (
            <button
              key={p.key}
              type="button"
              onClick={() => setPeriod(p.key)}
              className={`px-2.5 py-1 rounded-lg text-xs font-semibold transition-colors ${
                period === p.key
                  ? 'bg-indigo-600 text-white'
                  : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-700'
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {error ? (
        <div className="py-10 text-center text-sm text-red-500 space-y-2">
          <p>{error}</p>
          <button type="button" onClick={load} className="text-xs underline">
            다시 시도
          </button>
        </div>
      ) : !data ? (
        <div className="py-10 text-center text-sm text-slate-400">불러오는 중…</div>
      ) : (
        <div className={`space-y-5 transition-opacity ${loading ? 'opacity-50' : ''}`}>
          <div>
            <div className="flex flex-wrap items-center justify-between gap-2 mb-2 text-[11px] text-slate-500 dark:text-slate-400">
              <span>
                {data.from} ~ {data.to} · 집필일 기준 하루 {num(data.minDailyCount)}자 이상
              </span>
              <HabitLegend />
            </div>
            <HabitGrass days={data.days} minDailyCount={data.minDailyCount} size="md" />
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-6 gap-3">
            <Stat icon={Flame} tone="text-amber-500" label="현재 스트릭" value={`${num(data.currentStreak)}일`} />
            <Stat icon={Trophy} tone="text-amber-500" label="최장 스트릭" value={`${num(data.longestStreak)}일`} />
            <Stat icon={PenTool} tone="text-indigo-500" label="총 집필일" value={`${num(data.writingDays)}일`} />
            <Stat icon={Plus} tone="text-emerald-500" label="총 추가" value={`${num(data.totalAdded)}자`} />
            <Stat icon={Minus} tone="text-rose-500" label="총 삭제" value={`${num(data.totalDeleted)}자`} />
            <Stat icon={TrendingUp} tone="text-indigo-500" label="순증가" value={`${num(data.net)}자`} />
            <Stat icon={Gauge} tone="text-slate-500" label="하루 평균 (집필일)" value={`${num(data.avgPerWritingDay)}자`} />
            <Stat icon={BarChart2} tone="text-slate-500" label="하루 최대" value={`${num(data.maxPerDay)}자`} />
            <Stat icon={Coffee} tone="text-sky-500" label="휴식일 수" value={`${num(data.restDays)}일`} />
            <Stat icon={CalendarCheck} tone="text-emerald-500" label="집필 가능일" value={`${num(data.writableDays)}일`} />
            <Stat
              icon={Percent}
              tone="text-violet-500"
              label="집필률"
              value={data.writingRate != null ? `${data.writingRate.toFixed(1)}%` : '-'}
              hint="집필 가능일 대비 실제 집필일"
            />
            <Stat icon={CalendarOff} tone="text-red-500" label="미집필일 (휴식일 아님)" value={`${num(data.missedDays)}일`} />
          </div>

          <div className="flex flex-wrap gap-x-5 gap-y-1 text-[11px] text-slate-500 dark:text-slate-400 pt-3 border-t border-slate-100 dark:border-slate-800">
            <span>
              휴식일 집필: <strong className="text-slate-700 dark:text-slate-200">{num(data.restWritingDays)}일</strong>
            </span>
            <span>
              휴식일 미집필(쉰 날): <strong className="text-slate-700 dark:text-slate-200">{num(data.restIdleDays)}일</strong>
            </span>
            <span>등록 휴식일은 스트릭을 늘리지도 끊지도 않습니다.</span>
          </div>
        </div>
      )}
    </div>
  );
}

function Stat({
  icon: Icon,
  tone,
  label,
  value,
  hint,
}: {
  icon: LucideIcon;
  tone: string;
  label: string;
  value: string;
  hint?: string;
}) {
  return (
    <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800 min-w-0" title={hint}>
      <div className="flex items-center gap-1 text-[11px] text-slate-500 dark:text-slate-400">
        <Icon className={`w-3.5 h-3.5 shrink-0 ${tone}`} />
        <span className="truncate">{label}</span>
      </div>
      <div className="mt-1 text-base sm:text-lg font-bold tracking-tight truncate">{value}</div>
    </div>
  );
}
