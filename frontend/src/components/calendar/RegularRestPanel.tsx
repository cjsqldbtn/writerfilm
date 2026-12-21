import { useCallback, useEffect, useState } from 'react';
import { Loader2, Repeat } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { scheduleApi, SCHEDULE_LIMITS, WEEKDAY_LABEL, type DayRule, type DayType } from '../../api/schedule';
import { blankToNull, btnGhost, ByteCounter, card, ErrorText, input, isOverBytes, ScopeBadge } from './ui';

const WEEKDAYS = [1, 2, 3, 4, 5, 6, 7];

interface Props {
  /** null = 전체 작품 공통 */
  novelId: number | null;
  scopeName: string;
  onChanged: () => Promise<void>;
}

export default function RegularRestPanel({ novelId, scopeName, onChanged }: Props) {
  const scope = novelId == null ? 'GLOBAL' : 'NOVEL';
  const [rules, setRules] = useState<DayRule[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busyDay, setBusyDay] = useState<number | null>(null);
  const [drafts, setDrafts] = useState<Record<number, string>>({});

  const load = useCallback(async () => {
    try {
      const list = await scheduleApi.rules(novelId);
      setRules(list);
      setLoadError(null);
      const d: Record<number, string> = {};
      for (const r of list) if (r.scope === scope) d[r.dayOfWeek] = r.memo ?? '';
      setDrafts(d);
    } catch (e) {
      setLoadError(errorMessage(e, '정기 휴식 규칙을 불러오지 못했습니다.'));
    }
  }, [novelId, scope]);

  useEffect(() => {
    setRules(null);
    setError(null);
    void load();
  }, [load]);

  async function mutate(dow: number, action: () => Promise<unknown>) {
    setBusyDay(dow);
    setError(null);
    try {
      await action();
      await Promise.all([load(), onChanged()]);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusyDay(null);
    }
  }

  const upsert = (dow: number, dayType: DayType) =>
    mutate(dow, () => scheduleApi.upsertRule({ novelId, dayOfWeek: dow, dayType, memo: blankToNull(drafts[dow] ?? '') }));

  const remove = (rule: DayRule, confirmText: string) => {
    if (!window.confirm(confirmText)) return;
    void mutate(rule.dayOfWeek, () => scheduleApi.deleteRule(rule.ruleId));
  };

  return (
    <div className={`${card} space-y-3`}>
      <div>
        <h4 className="font-bold text-sm flex items-center gap-2">
          <Repeat className="w-4 h-4 text-sky-500" /> 정기 휴식일 (매주 반복)
        </h4>
        <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
          범위: {scopeName}. 요일을 켜면 매주 그 요일이 휴식일이 되어 일일 목표 계산에서 빠집니다.
        </p>
      </div>

      <ErrorText message={loadError ?? error} />

      {rules == null && !loadError ? (
        <div className="py-6 flex justify-center text-slate-400">
          <Loader2 className="w-5 h-5 animate-spin" />
        </div>
      ) : rules == null ? null : (
        <ul className="divide-y divide-slate-100 dark:divide-slate-800">
          {WEEKDAYS.map((dow) => {
            const own = rules.find((r) => r.scope === scope && r.dayOfWeek === dow) ?? null;
            const inherited = scope === 'NOVEL' ? rules.find((r) => r.scope === 'GLOBAL' && r.dayOfWeek === dow) ?? null : null;
            const on = own?.dayType === 'REST';
            // 작품 전용 규칙이 없고 전체 공통 규칙이 휴식이면 이 작품에서도 실제로는 휴식일이다 (설계서 5.3 범위 상속)
            const inheritedRest = own == null && inherited?.dayType === 'REST';
            const effectiveRest = on || inheritedRest;
            const busy = busyDay === dow;
            const draft = drafts[dow] ?? '';
            const memoChanged = own != null && (own.memo ?? '') !== draft.trim();
            const memoOver = isOverBytes(draft, SCHEDULE_LIMITS.ruleMemo);
            const dayLabel = `${WEEKDAY_LABEL[dow]}요일`;

            return (
              <li key={dow} className="py-2.5 flex flex-col sm:flex-row sm:items-center gap-2">
                <div className="flex items-center gap-3 sm:w-56 shrink-0">
                  <span className={`w-8 text-sm font-bold ${dow === 7 ? 'text-red-500' : dow === 6 ? 'text-indigo-500' : ''}`}>
                    {WEEKDAY_LABEL[dow]}
                  </span>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={effectiveRest}
                    aria-label={inheritedRest ? `${dayLabel} 정기 휴식 (전체 공통 규칙 적용 중)` : `${dayLabel} 정기 휴식`}
                    title={inheritedRest ? "전체 공통 규칙으로 휴식일입니다. '이 작품은 집필일로'로 재정의할 수 있습니다." : undefined}
                    disabled={inheritedRest || busy || busyDay != null || (!on && memoOver)}
                    onClick={() =>
                      on && own ? remove(own, `${dayLabel} 정기 휴식을 해제할까요?`) : void upsert(dow, 'REST')
                    }
                    className={`relative w-10 h-6 rounded-full transition-colors shrink-0 disabled:opacity-50 ${
                      on ? 'bg-sky-500' : inheritedRest ? 'bg-sky-300 dark:bg-sky-800' : 'bg-slate-200 dark:bg-slate-700'
                    }`}
                  >
                    <span
                      className={`absolute top-0.5 left-0.5 w-5 h-5 rounded-full bg-white shadow transition-transform ${
                        effectiveRest ? 'translate-x-4' : ''
                      }`}
                    />
                  </button>
                  <span className="text-xs min-w-0">
                    {busy ? (
                      <Loader2 className="w-3.5 h-3.5 animate-spin text-slate-400" />
                    ) : on ? (
                      <span className="font-semibold text-sky-700 dark:text-sky-300">정기 휴식</span>
                    ) : inheritedRest ? (
                      <span className="font-semibold text-sky-600 dark:text-sky-400">정기 휴식 (전체 공통)</span>
                    ) : own?.dayType === 'WORK' ? (
                      <span className="font-semibold text-emerald-700 dark:text-emerald-300">집필일 (공통 휴식 재정의)</span>
                    ) : (
                      <span className="text-slate-400">집필일</span>
                    )}
                  </span>
                </div>

                <div className="flex-1 min-w-0 space-y-1">
                  {inherited && (
                    <div className="flex flex-wrap items-center gap-1.5 text-[11px] text-slate-500 dark:text-slate-400">
                      <ScopeBadge scope="GLOBAL" />
                      <span>{inherited.dayType === 'REST' ? '정기 휴식' : '정기 집필일'}{inherited.memo ? ` · ${inherited.memo}` : ''}</span>
                      {own == null && inherited.dayType === 'REST' && (
                        <button
                          type="button"
                          className="text-emerald-600 dark:text-emerald-400 font-semibold hover:underline disabled:opacity-50"
                          disabled={busyDay != null}
                          onClick={() => void upsert(dow, 'WORK')}
                        >
                          이 작품은 집필일로
                        </button>
                      )}
                      {own?.dayType === 'WORK' && (
                        <button
                          type="button"
                          className="text-slate-600 dark:text-slate-300 font-semibold hover:underline disabled:opacity-50"
                          disabled={busyDay != null}
                          onClick={() => remove(own, `${dayLabel}의 작품 전용 집필일 설정을 해제할까요? (전체 공통 휴식이 다시 적용됩니다)`)}
                        >
                          재정의 해제
                        </button>
                      )}
                    </div>
                  )}
                  <div className="flex items-center gap-2">
                    <input
                      className={`${input} py-1.5 text-xs`}
                      placeholder={own ? '사유 / 메모 (선택)' : '사유 / 메모 (선택, 켤 때 함께 저장)'}
                      value={draft}
                      disabled={busy}
                      aria-label={`${dayLabel} 사유 메모`}
                      onChange={(e) => setDrafts({ ...drafts, [dow]: e.target.value })}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' && own && memoChanged && !memoOver) void upsert(dow, own.dayType);
                      }}
                    />
                    {own && memoChanged && (
                      <button
                        type="button"
                        className={`${btnGhost} py-1.5 shrink-0`}
                        disabled={busyDay != null || memoOver}
                        onClick={() => void upsert(dow, own.dayType)}
                      >
                        저장
                      </button>
                    )}
                  </div>
                  {draft && <ByteCounter value={draft} max={SCHEDULE_LIMITS.ruleMemo} />}
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
