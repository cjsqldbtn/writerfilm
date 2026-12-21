import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Activity, AlertTriangle, BookOpen, CheckCircle2, Clock, Coffee, Flame, Hourglass, Library, PenTool, RefreshCw, Target,
  TrendingUp,
} from 'lucide-react';
import {
  dashboardApi, GOAL_STATUS_LABEL, GOAL_STATUS_STYLE, type DashboardResponse, type GoalStatus,
} from '../api/dashboard';
import { errorMessage } from '../api/client';
import { NOVEL_STATUS_LABEL, type NovelStatus } from '../api/novels';
import { dday, num, shortDateTime } from '../lib/format';
import { Card, KpiCard, ProgressBar, StateBox } from '../components/dashboard/Card';
import DashboardCalendar from '../components/dashboard/DashboardCalendar';
import HabitGrass, { HabitLegend } from '../components/habit/HabitGrass';

const novelStatusLabel = (s: string) => NOVEL_STATUS_LABEL[s as NovelStatus] ?? s;

function StatusBadge({ status, label }: { status: GoalStatus; label?: string }) {
  return (
    <span className={`text-[10px] font-semibold px-1.5 py-0.5 rounded whitespace-nowrap ${GOAL_STATUS_STYLE[status]}`}>
      {label ?? GOAL_STATUS_LABEL[status]}
    </span>
  );
}

const barColor = (s: GoalStatus) =>
  s === 'COMPLETED' ? 'bg-emerald-500' : s === 'OVERDUE' ? 'bg-red-500' : s === 'NO_SCHEDULE' ? 'bg-amber-500' : 'bg-indigo-600';

/** 대시보드 (설계서 5.1) - 모든 영역 읽기 전용 */
export default function DashboardPage() {
  const navigate = useNavigate();
  const [data, setData] = useState<DashboardResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await dashboardApi.get());
    } catch (e) {
      setError(errorMessage(e, '대시보드를 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (!data) {
    return (
      <div className="p-4 lg:p-7 max-w-7xl mx-auto">
        <StateBox loading={loading} error={error} onRetry={load} />
      </div>
    );
  }

  const { summary, todayGoal, habit, novels, deadlines, recentWork } = data;
  const todayGoals = todayGoal.novels ?? [];
  const goalRate = todayGoal.targetCount > 0 ? (todayGoal.writtenCount / todayGoal.targetCount) * 100 : null;
  const habitTotal = habit.days.reduce((s, d) => s + d.addedCount, 0);

  return (
    <div className="p-4 lg:p-7 space-y-5 lg:space-y-6 max-w-7xl mx-auto">
      {error && (
        <div className="px-4 py-2.5 rounded-xl bg-red-50 dark:bg-red-950/40 text-xs text-red-600 dark:text-red-300 flex justify-between">
          <span>{error}</span>
          <button type="button" onClick={load} className="underline">
            다시 시도
          </button>
        </div>
      )}

      <div className="flex items-center justify-between">
        <p className="text-xs text-slate-500 dark:text-slate-400">
          기준일 <strong className="text-slate-700 dark:text-slate-200">{data.today}</strong>
        </p>
        <button
          type="button"
          onClick={load}
          disabled={loading}
          className="inline-flex items-center gap-1 text-xs text-slate-500 hover:text-indigo-600 disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          새로고침
        </button>
      </div>

      {/* 상단 KPI 카드 */}
      <div className="grid grid-cols-2 xl:grid-cols-4 gap-3 sm:gap-4">
        <KpiCard label="전체 작품 수" icon={Library} tone="violet" value={`${num(summary.novelCount)}작품`}>
          <Link to="/novels" className="mt-2.5 inline-block text-xs text-indigo-600 dark:text-indigo-400 font-semibold hover:underline">
            작품 관리 →
          </Link>
        </KpiCard>
        <KpiCard label="누적 집필량" icon={BookOpen} tone="indigo" value={`${num(summary.totalWordCount)}자`}>
          <p className="mt-2.5 text-xs text-slate-500 dark:text-slate-400">전체 작품 현재 글자 수 합계</p>
        </KpiCard>
        <KpiCard
          label="오늘 작성량"
          icon={PenTool}
          tone="emerald"
          value={`${num(summary.todayWritten)}자`}
          sub={
            goalRate != null ? (
              <span className={goalRate >= 100 ? 'text-emerald-600 dark:text-emerald-400 font-semibold' : ''}>
                {goalRate.toFixed(1)}% 달성
              </span>
            ) : undefined
          }
        >
          <div className="mt-3">
            <ProgressBar rate={goalRate ?? 0} color="bg-emerald-500" />
          </div>
        </KpiCard>
        <KpiCard
          label="현재 스트릭"
          icon={Flame}
          tone="amber"
          value={`${num(habit.currentStreak)}일 연속`}
          sub={`최장 ${num(habit.longestStreak)}일`}
        >
          <p className="mt-2.5 text-xs text-slate-500 dark:text-slate-400">
            하루 {num(habit.minDailyCount)}자 이상 · 등록 휴식일은 스트릭 유지{' '}
            <Link to="/account" className="text-indigo-600 dark:text-indigo-400 font-semibold hover:underline">
              기준 변경
            </Link>
          </p>
        </KpiCard>
      </div>

      {/* 오늘의 목표 + 집필 습관 */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
        <Card className="lg:col-span-5 flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-sm flex items-center gap-1.5">
              <Target className="w-4 h-4 text-indigo-600" />
              오늘의 목표
            </h3>
            {todayGoal.targetCount > 0 &&
              (todayGoal.achieved ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-emerald-600 dark:text-emerald-400">
                  <CheckCircle2 className="w-3.5 h-3.5" />
                  달성
                </span>
              ) : (
                <span className="text-[11px] font-semibold text-amber-600 dark:text-amber-400">진행 중</span>
              ))}
          </div>
          {todayGoal.targetCount > 0 ? (
            <>
              <div className="flex items-baseline gap-2">
                <span className="text-2xl font-bold tracking-tight">{num(todayGoal.writtenCount)}자</span>
                <span className="text-xs text-slate-500 dark:text-slate-400">/ 목표 {num(todayGoal.targetCount)}자</span>
              </div>
              <ProgressBar rate={goalRate} color={todayGoal.achieved ? 'bg-emerald-500' : 'bg-indigo-600'} />
              {!todayGoal.achieved && todayGoal.writtenCount < todayGoal.targetCount && (
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  목표까지 <strong className="text-indigo-600 dark:text-indigo-400">{num(todayGoal.targetCount - todayGoal.writtenCount)}자</strong> 남았습니다.
                </p>
              )}
            </>
          ) : (
            <div className="py-3">
              <div className="flex items-baseline gap-2">
                <span className="text-2xl font-bold tracking-tight">{num(todayGoal.writtenCount)}자</span>
                <span className="text-xs text-slate-500 dark:text-slate-400">오늘 작성</span>
              </div>
              <p className="mt-2 text-xs text-slate-500 dark:text-slate-400">
                오늘 정해진 목표가 없습니다. (휴식일이거나 마감일·목표 글자 수가 설정된 진행 중 작품이 없습니다)
              </p>
            </div>
          )}
          {todayGoals.length > 0 && (
            <ul className="mt-auto pt-3 border-t border-slate-100 dark:border-slate-800 space-y-1.5">
              <li className="text-[11px] font-semibold text-slate-500 dark:text-slate-400">작품별 오늘 목표</li>
              {todayGoals.map((d) => (
                <li key={d.novelId} className="flex justify-between gap-2 text-xs">
                  <span className="truncate text-slate-600 dark:text-slate-300">{d.title}</span>
                  <span className="font-semibold shrink-0">{d.todayRestDay ? '오늘 휴식일' : `${num(d.todayGoal)}자`}</span>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card className="lg:col-span-7 flex flex-col justify-between">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
            <div>
              <h3 className="font-bold text-sm flex items-center gap-1.5">
                <Activity className="w-4 h-4 text-emerald-600" />
                집필 습관 (최근 12주)
              </h3>
              <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
                일별 추가 글자 수 · 하늘색은 등록된 휴식일입니다.
              </p>
            </div>
            <HabitLegend />
          </div>
          <HabitGrass days={habit.days} minDailyCount={habit.minDailyCount} size="sm" />
          <div className="mt-3 pt-2.5 border-t border-slate-100 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500 dark:text-slate-400">
            <span>
              최근 12주 누적 추가: <strong className="text-slate-800 dark:text-slate-200">{num(habitTotal)}자</strong> · 현재 스트릭{' '}
              <strong className="text-amber-600 dark:text-amber-400">{num(habit.currentStreak)}일</strong>
            </span>
            <Link to="/stats" className="text-indigo-600 dark:text-indigo-400 font-semibold hover:underline">
              전체 통계 보기 →
            </Link>
          </div>
        </Card>
      </div>

      {/* 작품 목록 + 마감 임박 */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <Card className="space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-sm">작품 목록</h3>
            <span className="text-xs text-slate-400">총 {novels.length}작품</span>
          </div>
          {novels.length === 0 ? (
            <div className="py-8 text-center text-xs text-slate-400 space-y-2">
              <p>아직 등록한 작품이 없습니다.</p>
              <Link to="/novels" className="inline-block font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
                + 첫 작품 만들기
              </Link>
            </div>
          ) : (
            <div className="space-y-2.5 max-h-[420px] overflow-y-auto pr-1">
              {novels.map((n) => (
                <div
                  key={n.novelId}
                  className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800"
                >
                  <div className="flex justify-between items-center gap-2 mb-1.5">
                    <div className="flex items-center gap-1.5 min-w-0">
                      <span className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 shrink-0">
                        {novelStatusLabel(n.status)}
                      </span>
                      <StatusBadge status={n.goalStatus} />
                    </div>
                    <span className="text-xs font-bold shrink-0">
                      {num(n.currentWordCount)} / {n.targetWordCount > 0 ? `${num(n.targetWordCount)}자` : '목표 없음'}
                    </span>
                  </div>
                  <div className="flex justify-between items-baseline gap-2 mb-2">
                    <h4 className="font-bold text-sm truncate">{n.title}</h4>
                    <span className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 shrink-0">
                      {n.progressRate != null ? `${n.progressRate.toFixed(1)}%` : '-'}
                    </span>
                  </div>
                  <ProgressBar rate={n.progressBarRate} color={barColor(n.goalStatus)} />
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card className="space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="font-bold text-sm flex items-center gap-1.5">
              <Hourglass className="w-4 h-4 text-amber-500" />
              마감 임박
              {deadlines.some((d) => d.important) && (
                <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-red-600 text-white">
                  지연 {deadlines.filter((d) => d.important).length}
                </span>
              )}
            </h3>
            <span className="text-[11px] text-slate-400">휴식일 제외 일일 목표</span>
          </div>
          {deadlines.length === 0 ? (
            <p className="py-8 text-center text-xs text-slate-400">다가오는 마감이 없습니다. 작품에 마감일을 설정해 보세요.</p>
          ) : (
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {deadlines.map((d) => (
                <div
                  key={d.novelId}
                  className={`py-3 flex items-center gap-3 ${
                    d.important
                      ? '-mx-2 px-2 my-1 rounded-xl bg-red-50/80 dark:bg-red-950/30 border border-red-200 dark:border-red-900/70'
                      : ''
                  }`}
                >
                  <div
                    className={`w-14 shrink-0 text-center py-1.5 rounded-lg text-sm font-extrabold ${
                      d.important
                        ? 'bg-red-600 text-white'
                        : d.dDay != null && d.dDay <= 7
                        ? 'bg-red-50 dark:bg-red-950/50 text-red-600 dark:text-red-400'
                        : 'bg-amber-50 dark:bg-amber-950/50 text-amber-600 dark:text-amber-400'
                    }`}
                  >
                    {dday(d.dDay)}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <p className={`text-xs font-bold truncate ${d.important ? 'text-red-700 dark:text-red-300' : ''}`}>
                        {d.title}
                      </p>
                      {d.important ? (
                        <span className="inline-flex items-center gap-0.5 text-[10px] font-bold px-1.5 py-0.5 rounded bg-red-600 text-white whitespace-nowrap">
                          <AlertTriangle className="w-3 h-3" />
                          지연
                        </span>
                      ) : (
                        <StatusBadge status={d.status} label={d.statusLabel} />
                      )}
                      {d.todayRestDay && (
                        <span className="inline-flex items-center gap-0.5 text-[10px] font-semibold px-1.5 py-0.5 rounded bg-sky-100 dark:bg-sky-950 text-sky-700 dark:text-sky-300 whitespace-nowrap">
                          <Coffee className="w-3 h-3" />
                          오늘 휴식일
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
                      마감 {d.deadline} · 남은 {num(d.remainingCount)}자
                      {d.writableDaysLeft != null && ` · 집필 가능 ${d.writableDaysLeft}일`}
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <p className="text-[10px] text-slate-400">일일 목표</p>
                    <p className="text-sm font-bold text-indigo-600 dark:text-indigo-400">
                      {d.dailyTarget != null ? `${num(d.dailyTarget)}자` : '-'}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* 읽기 전용 월간 캘린더 + 날짜 요약 */}
      <DashboardCalendar initial={data.calendar} today={data.today} />

      {/* 최근 작업 */}
      <Card>
        <div className="flex items-center justify-between mb-2">
          <h3 className="font-bold text-sm flex items-center gap-1.5">
            <Clock className="w-4 h-4 text-slate-500" />
            최근 작업
          </h3>
          <Link to="/editor" className="text-xs text-indigo-600 dark:text-indigo-400 font-semibold hover:underline">
            집필 에디터 →
          </Link>
        </div>
        {recentWork.length === 0 ? (
          <p className="py-6 text-center text-xs text-slate-400">최근 수정한 회차가 없습니다.</p>
        ) : (
          <div className="divide-y divide-slate-100 dark:divide-slate-800">
            {recentWork.map((r, i) => (
              <button
                key={r.chapterId}
                type="button"
                onClick={() => navigate(`/editor/${r.chapterId}`)}
                className="w-full py-3 flex items-center justify-between gap-3 text-left group"
              >
                <div className="min-w-0">
                  <p className="text-xs font-bold truncate group-hover:text-indigo-600 dark:group-hover:text-indigo-400">
                    {r.chapterNo}화. {r.chapterTitle}
                  </p>
                  <p className="text-[11px] text-slate-400 mt-0.5 truncate">
                    {r.novelTitle} · {shortDateTime(r.updatedAt)} 수정
                  </p>
                </div>
                <span
                  className={`px-3 py-1.5 rounded-lg text-xs font-semibold shrink-0 transition-colors ${
                    i === 0
                      ? 'bg-indigo-600 text-white group-hover:bg-indigo-700'
                      : 'bg-slate-100 dark:bg-slate-800 group-hover:bg-indigo-600 group-hover:text-white'
                  }`}
                >
                  {i === 0 ? '이어쓰기' : '열기'}
                </span>
              </button>
            ))}
          </div>
        )}
      </Card>

      <p className="flex items-center gap-1 text-[11px] text-slate-400">
        <TrendingUp className="w-3 h-3" />
        대시보드는 조회 전용입니다. 일정·메모 수정은 집필 일정 탭에서 할 수 있습니다.
      </p>
    </div>
  );
}
