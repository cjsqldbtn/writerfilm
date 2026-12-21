import { useEffect, useState } from 'react';
import { AlertTriangle, CalendarClock, CheckCircle2, Coffee, RefreshCw, Target } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { GOAL_STATUS_DESCRIPTION, goalApi, type GoalResponse, type GoalStatus } from '../../api/goal';
import { dday, num } from '../../lib/format';

interface Props {
  novelId: number;
  /** 값이 바뀌면 다시 불러온다 (작품 수정·회차 변경 후) */
  refreshKey: number;
}

const STATUS_STYLE: Record<GoalStatus, string> = {
  IN_PROGRESS: 'bg-indigo-50 text-indigo-700 border-indigo-200 dark:bg-indigo-950/50 dark:text-indigo-300 dark:border-indigo-900',
  COMPLETED: 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/50 dark:text-emerald-300 dark:border-emerald-900',
  OVERDUE: 'bg-red-50 text-red-700 border-red-200 dark:bg-red-950/50 dark:text-red-300 dark:border-red-900',
  NO_SCHEDULE: 'bg-amber-50 text-amber-800 border-amber-200 dark:bg-amber-950/50 dark:text-amber-300 dark:border-amber-900',
  NO_DEADLINE: 'bg-slate-50 text-slate-600 border-slate-200 dark:bg-slate-850 dark:text-slate-300 dark:border-slate-700',
  NO_TARGET: 'bg-slate-50 text-slate-600 border-slate-200 dark:bg-slate-850 dark:text-slate-300 dark:border-slate-700',
};

function Stat({ label, value, sub }: { label: string; value: string; sub?: string }) {
  return (
    <div className="p-3 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-100 dark:border-slate-800">
      <div className="text-[11px] text-slate-500 dark:text-slate-400">{label}</div>
      <div className="mt-0.5 text-base font-bold tracking-tight">{value}</div>
      {sub && <div className="text-[11px] text-slate-400 mt-0.5">{sub}</div>}
    </div>
  );
}

export default function GoalCard({ novelId, refreshKey }: Props) {
  const [goal, setGoal] = useState<GoalResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    goalApi
      .get(novelId)
      .then((g) => {
        if (!cancelled) setGoal(g);
      })
      .catch((err) => {
        if (!cancelled) {
          setGoal(null);
          setError(errorMessage(err, '목표 정보를 불러오지 못했습니다.'));
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [novelId, refreshKey, retry]);

  return (
    <div className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card">
      <div className="flex items-center justify-between mb-3">
        <h3 className="font-bold text-sm flex items-center gap-1.5">
          <Target className="w-4 h-4 text-indigo-600" />
          마감 목표 · 일일 목표
        </h3>
        {goal && (
          <span className={`text-[11px] font-bold px-2 py-0.5 rounded-full border ${STATUS_STYLE[goal.status]}`}>
            {goal.statusLabel}
          </span>
        )}
      </div>

      {loading && !goal ? (
        <div className="py-8 text-center text-xs text-slate-400">불러오는 중…</div>
      ) : error ? (
        <div className="py-6 text-center space-y-2">
          <p className="text-xs text-red-600 dark:text-red-400">{error}</p>
          <button
            onClick={() => setRetry((n) => n + 1)}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            <RefreshCw className="w-3 h-3" /> 다시 시도
          </button>
        </div>
      ) : goal ? (
        <GoalBody goal={goal} />
      ) : null}
    </div>
  );
}

function GoalBody({ goal }: { goal: GoalResponse }) {
  const hasDeadline = goal.deadline != null;
  const overdue = goal.status === 'OVERDUE';
  const bar = goal.progressBarRate ?? 0;
  const todayRate =
    goal.todayGoal != null && goal.todayGoal > 0 ? Math.min(Math.round((goal.todayNet / goal.todayGoal) * 100), 100) : null;

  return (
    <div className="space-y-4">
      <div className={`flex items-start gap-2 p-3 rounded-xl border text-xs ${STATUS_STYLE[goal.status]}`}>
        {goal.status === 'COMPLETED' ? (
          <CheckCircle2 className="w-4 h-4 shrink-0 mt-px" />
        ) : overdue || goal.status === 'NO_SCHEDULE' ? (
          <AlertTriangle className="w-4 h-4 shrink-0 mt-px" />
        ) : (
          <CalendarClock className="w-4 h-4 shrink-0 mt-px" />
        )}
        <span>{GOAL_STATUS_DESCRIPTION[goal.status]}</span>
      </div>

      {/* 진행률 */}
      <div>
        <div className="flex items-baseline justify-between text-xs mb-1.5">
          <span className="text-slate-500 dark:text-slate-400">
            <strong className="text-slate-800 dark:text-slate-200">{num(goal.currentWordCount)}</strong>
            {' / '}
            {goal.targetWordCount > 0 ? `${num(goal.targetWordCount)}자` : '목표 미설정'}
          </span>
          <span className="font-bold text-indigo-600 dark:text-indigo-400">
            {goal.progressRate == null ? '-' : `${goal.progressRate}%`}
          </span>
        </div>
        <div className="h-2 bg-slate-100 dark:bg-slate-800 rounded-full overflow-hidden">
          <div
            className={`h-full rounded-full ${goal.status === 'COMPLETED' ? 'bg-emerald-500' : 'bg-indigo-600'}`}
            style={{ width: `${bar}%` }}
          />
        </div>
        {goal.overAchievedCount > 0 && (
          <p className="mt-1.5 text-[11px] font-semibold text-emerald-600 dark:text-emerald-400">
            목표보다 {num(goal.overAchievedCount)}자 초과 달성했습니다.
          </p>
        )}
      </div>

      <div className="grid grid-cols-2 gap-2.5">
        <Stat
          label="마감 D-Day"
          value={hasDeadline ? dday(goal.dDay) : '-'}
          sub={hasDeadline ? `마감일 ${goal.deadline}` : '마감일 없음'}
        />
        <Stat label="남은 글자 수" value={`${num(goal.remainingCount)}자`} />
        <Stat
          label="남은 집필 가능일"
          value={goal.writableDaysLeft == null ? '-' : `${num(goal.writableDaysLeft)}일`}
          sub={goal.calendarDaysLeft == null ? undefined : `달력상 남은 날 ${num(goal.calendarDaysLeft)}일`}
        />
        <Stat
          label="남은 휴식일"
          value={goal.restDaysLeft == null ? '-' : `${num(goal.restDaysLeft)}일`}
          sub={overdue ? '마감일 경과' : undefined}
        />
      </div>

      {/* 오늘 */}
      <div className="p-3.5 rounded-xl border border-slate-100 dark:border-slate-800">
        <div className="flex items-center justify-between text-xs">
          <span className="font-semibold">오늘의 집필</span>
          {goal.todayRestDay && (
            <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-sky-600 dark:text-sky-400">
              <Coffee className="w-3.5 h-3.5" /> 오늘은 휴식일
            </span>
          )}
        </div>
        <div className="mt-2 flex items-baseline gap-1.5">
          <span className="text-xl font-bold tracking-tight">{num(goal.todayNet)}자</span>
          <span className="text-xs text-slate-500 dark:text-slate-400">
            / 오늘 목표 {goal.todayGoal == null ? '-' : `${num(goal.todayGoal)}자`}
          </span>
          {goal.todayGoalAchieved === true && goal.todayGoal != null && goal.todayGoal > 0 && (
            <span className="ml-auto text-[11px] font-bold text-emerald-600 dark:text-emerald-400">달성</span>
          )}
        </div>
        {todayRate != null && (
          <div className="mt-2 h-1.5 bg-slate-100 dark:bg-slate-800 rounded-full overflow-hidden">
            <div className="h-full rounded-full bg-indigo-600" style={{ width: `${Math.max(todayRate, 0)}%` }} />
          </div>
        )}
        <p className="mt-2 text-[11px] text-slate-500 dark:text-slate-400">
          추가 {num(goal.todayWritten)}자 · 삭제 {num(goal.todayDeleted)}자 · 순증가 {num(goal.todayNet)}자
          {goal.dailyTarget != null && <> · 일일 목표 {num(goal.dailyTarget)}자</>}
        </p>
      </div>
    </div>
  );
}
