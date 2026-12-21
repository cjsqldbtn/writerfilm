import { useState } from 'react';
import { AlertTriangle, BookOpen, CalendarRange, Coffee, History, Info, Pencil, PenLine, Plus, StickyNote, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  scheduleApi, SCHEDULE_LIMITS, WEEKDAY_LABEL, type CalendarDay, type CalendarMemo, type DayType, type Scope,
} from '../../api/schedule';
import ExceptionFields, {
  emptyFields, fieldsFrom, fieldsInvalid, reasonOf, type ExceptionFieldsValue,
} from './ExceptionFields';
import {
  blankToNull, btnDanger, btnGhost, btnPrimary, ByteCounter, card, ErrorText, input, isOverBytes, KIND_STYLE,
  ScopeBadge, shortDate,
} from './ui';

/** 이 날짜에 걸린 날짜 예외 1건 (최종 적용 또는 무시된 설정에서 추출) */
interface DayExceptionRef {
  id: number;
  scope: Scope;
  dayType: DayType;
  reason: string | null;
  memo: string | null;
  applied: boolean;
  /** 기간 휴식 묶음에 속하면 묶음 ID와 기간 (v4.2 B6) */
  rangeGroupId: number | null;
  rangeStart: string | null;
  rangeEnd: string | null;
}

function exceptionsOf(day: CalendarDay): DayExceptionRef[] {
  const list: DayExceptionRef[] = [];
  if (day.sourceType === 'DATE_EXCEPTION' && day.sourceId != null && day.sourceScope != null) {
    list.push({
      id: day.sourceId, scope: day.sourceScope, dayType: day.sourceDayType, reason: day.reason, memo: day.sourceMemo,
      applied: true,
      rangeGroupId: day.rangeGroupId ?? null, rangeStart: day.rangeStart ?? null, rangeEnd: day.rangeEnd ?? null,
    });
  }
  for (const o of day.overridden) {
    if (o.sourceType === 'DATE_EXCEPTION' && o.id != null && o.scope != null) {
      list.push({
        id: o.id, scope: o.scope, dayType: o.dayType, reason: o.reason, memo: o.memo, applied: false,
        rangeGroupId: o.rangeGroupId ?? null, rangeStart: o.rangeStart ?? null, rangeEnd: o.rangeEnd ?? null,
      });
    }
  }
  return list;
}

const typeLabel = (t: DayType) => (t === 'REST' ? '일회성 휴식' : '예외 집필일');
const periodLabel = (ex: DayExceptionRef) =>
  ex.rangeStart && ex.rangeEnd ? `${shortDate(ex.rangeStart)} ~ ${shortDate(ex.rangeEnd)}` : '기간';

interface Props {
  day: CalendarDay;
  /** 현재 편집 범위 (null = 전체 작품 공통) */
  novelId: number | null;
  novelTitle: string | null;
  onChanged: () => Promise<void>;
  onClose?: () => void;
  /** 전체 공통 보기에서 작품 메모를 함께 받았을 때 메모 옆에 작품 제목을 표시 */
  showMemoNovelTitle?: boolean;
}

export default function DayPanel({ day, novelId, novelTitle, onChanged, onClose, showMemoNovelTitle = false }: Props) {
  const scope: Scope = novelId == null ? 'GLOBAL' : 'NOVEL';
  const scopeName = scope === 'GLOBAL' ? '전체 작품 공통' : `현재 작품 전용${novelTitle ? ` (${novelTitle})` : ''}`;
  const style = KIND_STYLE[day.kind];
  const exceptions = exceptionsOf(day);
  const ownException = exceptions.find((e) => e.scope === scope) ?? null;
  const dateLabel = `${Number(day.date.slice(5, 7))}월 ${Number(day.date.slice(8, 10))}일 (${WEEKDAY_LABEL[day.dayOfWeek]})`;

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [creating, setCreating] = useState<{ dayType: DayType; fields: ExceptionFieldsValue } | null>(null);
  const [editing, setEditing] = useState<{ id: number; dayType: DayType; fields: ExceptionFieldsValue } | null>(null);
  const [newMemo, setNewMemo] = useState('');
  const [memoEdit, setMemoEdit] = useState<{ memoId: number; content: string } | null>(null);

  async function run(action: () => Promise<unknown>, after?: () => void) {
    setBusy(true);
    setError(null);
    try {
      await action();
      after?.();
      await onChanged();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  }

  const createException = () => {
    if (!creating) return;
    void run(
      () =>
        scheduleApi.createException({
          novelId, targetDate: day.date, dayType: creating.dayType,
          reason: reasonOf(creating.dayType, creating.fields), memo: blankToNull(creating.fields.memo),
        }),
      () => setCreating(null),
    );
  };

  const updateException = () => {
    if (!editing) return;
    void run(
      () =>
        scheduleApi.updateException(editing.id, {
          targetDate: day.date, dayType: editing.dayType,
          reason: reasonOf(editing.dayType, editing.fields), memo: blankToNull(editing.fields.memo),
        }),
      () => setEditing(null),
    );
  };

  const deleteException = (ex: DayExceptionRef) => {
    const where = ex.scope === 'GLOBAL' ? '전체 작품 공통' : '이 작품 전용';
    if (!window.confirm(`${dateLabel}의 ${where} ${typeLabel(ex.dayType)}을(를) 삭제할까요?`)) return;
    void run(() => scheduleApi.deleteException(ex.id), () => setEditing(null));
  };

  const deleteExceptionGroup = (ex: DayExceptionRef) => {
    if (ex.rangeGroupId == null) return;
    const where = ex.scope === 'GLOBAL' ? '전체 작품 공통' : '이 작품 전용';
    if (!window.confirm(`${where} 기간 휴식(${periodLabel(ex)}) 전체를 삭제할까요?\n이 기간에 묶인 모든 날짜의 휴식이 함께 삭제됩니다.`)) return;
    const groupId = ex.rangeGroupId;
    void run(() => scheduleApi.deleteExceptionGroup(groupId), () => setEditing(null));
  };

  const addMemo = () => {
    if (!newMemo.trim()) return;
    void run(() => scheduleApi.createMemo({ novelId, memoDate: day.date, content: newMemo.trim() }), () => setNewMemo(''));
  };

  const saveMemo = () => {
    if (!memoEdit || !memoEdit.content.trim()) return;
    void run(() => scheduleApi.updateMemo(memoEdit.memoId, memoEdit.content.trim()), () => setMemoEdit(null));
  };

  const deleteMemo = (m: CalendarMemo) => {
    if (!window.confirm('이 메모를 삭제할까요?')) return;
    void run(() => scheduleApi.deleteMemo(m.memoId), () => setMemoEdit(null));
  };

  const startCreate = (dayType: DayType) => {
    setEditing(null);
    setCreating({ dayType, fields: emptyFields(dayType) });
  };

  return (
    <div className={`${card} space-y-4`}>
      {/* 최종 상태 */}
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <div className="text-[11px] text-slate-500 dark:text-slate-400">선택한 날짜</div>
          <h4 className="font-bold text-base">{dateLabel}</h4>
        </div>
        {onClose && (
          <button type="button" className="p-1 rounded hover:bg-slate-100 dark:hover:bg-slate-800" onClick={onClose} aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      <div className={`p-3 rounded-xl border ${style.cell} space-y-1.5`}>
        <div className="flex flex-wrap items-center gap-1.5">
          <span className={`text-[11px] font-bold px-1.5 py-0.5 rounded ${style.badge}`}>{day.kindLabel}</span>
          <span className="text-xs font-semibold">{day.writable ? '집필 목표에 포함' : '휴식 (목표 계산에서 제외)'}</span>
        </div>
        <div className="text-xs text-slate-600 dark:text-slate-300 flex flex-wrap items-center gap-1.5">
          <span>적용 근거: {day.sourceDescription}</span>
        </div>
        {day.reason && <div className="text-xs text-slate-600 dark:text-slate-300">사유: {day.reason}</div>}
        {day.sourceMemo && (
          <div className="text-xs text-slate-500 dark:text-slate-400 whitespace-pre-wrap break-words">메모: {day.sourceMemo}</div>
        )}
        {day.rangeGroupId != null && day.rangeStart && day.rangeEnd && (
          <div className="text-xs text-slate-600 dark:text-slate-300 flex items-center gap-1">
            <CalendarRange className="w-3.5 h-3.5 text-amber-500" aria-hidden />
            기간 휴식: {shortDate(day.rangeStart)} ~ {shortDate(day.rangeEnd)}
          </div>
        )}
        {day.snapshotApplied && (
          <div
            className="text-[11px] text-slate-500 dark:text-slate-400 flex items-start gap-1"
            title="지난 날짜는 그날 당시의 요일 규칙·주말 제외 설정을 저장해 두고 그대로 보여줍니다."
          >
            <History className="w-3.5 h-3.5 shrink-0 mt-px" aria-hidden />
            <span className="break-keep">
              <span className="font-semibold">과거 일정(고정됨)</span> · 지금 규칙을 바꿔도 이 날짜는 당시 설정(요일 규칙·주말 제외)대로 유지됩니다.
            </span>
          </div>
        )}
      </div>

      {day.sourceType === 'WEEKEND_OPTION' && (
        <div className="p-3 rounded-xl text-xs space-y-1 border bg-sky-50/50 dark:bg-sky-950/20 border-sky-200/80 dark:border-sky-900">
          <div className="flex items-center gap-1.5 font-bold text-sky-700 dark:text-sky-300">
            <Info className="w-3.5 h-3.5" /> 주말 제외 설정으로 쉬는 날
          </div>
          <p className="text-slate-600 dark:text-slate-300 break-keep">
            계정의 '주말 제외' 옵션에 따라 토·일요일이 휴식으로 처리되었습니다. 날짜 예외가 아니므로 여기서 삭제할 수 없으며,
            옵션은 계정 설정에서 변경할 수 있습니다. 이 날만 집필하려면 아래에서 예외 집필일을 등록하세요.
          </p>
        </div>
      )}

      {day.overridden.length > 0 && (
        <div
          className={`p-3 rounded-xl text-xs space-y-1.5 border ${
            day.conflict
              ? 'bg-rose-50 dark:bg-rose-950/30 border-rose-200 dark:border-rose-900'
              : 'bg-slate-50 dark:bg-slate-850 border-slate-200 dark:border-slate-800'
          }`}
        >
          <div className="flex items-center gap-1.5 font-bold">
            {day.conflict ? (
              <AlertTriangle className="w-3.5 h-3.5 text-rose-500" />
            ) : (
              <Info className="w-3.5 h-3.5 text-slate-400" />
            )}
            {day.conflict
              ? `설정 충돌 · 최종 결과는 '${day.sourceDescription}'`
              : '우선순위가 낮아 적용되지 않은 설정'}
          </div>
          <ul className="space-y-1 pl-5 list-disc text-slate-600 dark:text-slate-300">
            {day.overridden.map((o, i) => (
              <li key={`${o.sourceType}-${o.id ?? 'none'}-${i}`}>
                {o.description}
                {o.reason ? ` · ${o.reason}` : ''}
                {o.memo ? ` · ${o.memo}` : ''}
                {o.rangeGroupId != null && o.rangeStart && o.rangeEnd
                  ? ` · 기간 ${shortDate(o.rangeStart)} ~ ${shortDate(o.rangeEnd)}`
                  : ''}
                {o.sourceType === 'WEEKEND_OPTION' ? ' (계정 설정에서 변경)' : ''}
              </li>
            ))}
          </ul>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            우선순위: 작품 전용 날짜 예외 &gt; 전체 공통 날짜 예외 &gt; 작품 전용 요일 규칙 &gt; 전체 공통 요일 규칙 &gt; 주말 제외 옵션
          </p>
        </div>
      )}

      <ErrorText message={error} />

      {/* 날짜 예외 */}
      <section className="space-y-2">
        <h5 className="text-xs font-bold text-slate-700 dark:text-slate-200">이 날짜의 휴식 · 예외 집필일</h5>
        {exceptions.length === 0 && (
          <p className="text-xs text-slate-400">등록된 날짜 예외가 없습니다.</p>
        )}
        {exceptions.map((ex) =>
          editing?.id === ex.id ? (
            <div key={ex.id} className="p-3 rounded-xl border border-indigo-200 dark:border-indigo-900 space-y-2.5">
              <div className="flex items-center gap-1.5">
                <ScopeBadge scope={ex.scope} />
                <span className="text-xs font-bold">예외 수정</span>
              </div>
              <DayTypeSwitch
                value={editing.dayType}
                disabled={busy}
                onChange={(t) => setEditing({ ...editing, dayType: t, fields: { ...emptyFields(t), memo: editing.fields.memo } })}
              />
              <ExceptionFields
                idPrefix={`ex-edit-${ex.id}`}
                dayType={editing.dayType}
                value={editing.fields}
                disabled={busy}
                onChange={(f) => setEditing({ ...editing, fields: f })}
              />
              <div className="flex flex-wrap gap-2 justify-end">
                <button type="button" className={btnGhost} disabled={busy} onClick={() => setEditing(null)}>
                  취소
                </button>
                <button
                  type="button"
                  className={btnPrimary}
                  disabled={busy || fieldsInvalid(editing.dayType, editing.fields)}
                  onClick={updateException}
                >
                  저장
                </button>
              </div>
            </div>
          ) : (
            <div
              key={ex.id}
              className="p-3 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-850/60 space-y-1.5"
            >
              <div className="flex flex-wrap items-center gap-1.5">
                <ScopeBadge scope={ex.scope} />
                <span className={`text-[11px] font-bold px-1.5 py-0.5 rounded ${KIND_STYLE[ex.dayType === 'REST' ? 'ONE_TIME_REST' : 'EXCEPTION_WORK'].badge}`}>
                  {typeLabel(ex.dayType)}
                </span>
                {!ex.applied && <span className="text-[10px] text-slate-400">(적용 안 됨)</span>}
              </div>
              {ex.rangeGroupId != null && (
                <div className="text-xs text-slate-600 dark:text-slate-300 flex items-center gap-1">
                  <CalendarRange className="w-3.5 h-3.5 text-amber-500" aria-hidden />
                  기간 휴식: {periodLabel(ex)}
                </div>
              )}
              {ex.reason && <div className="text-xs">사유: {ex.reason}</div>}
              {ex.memo && <div className="text-xs text-slate-500 dark:text-slate-400 whitespace-pre-wrap break-words">{ex.memo}</div>}
              {ex.scope === 'GLOBAL' && scope === 'NOVEL' && (
                <p className="text-[11px] text-slate-400">전체 공통 설정입니다. 수정하면 모든 작품에 반영됩니다.</p>
              )}
              <div className="flex flex-wrap gap-2 justify-end">
                <button
                  type="button"
                  className={btnGhost}
                  disabled={busy}
                  onClick={() => {
                    setCreating(null);
                    setEditing({ id: ex.id, dayType: ex.dayType, fields: fieldsFrom(ex.dayType, ex.reason, ex.memo) });
                  }}
                >
                  <Pencil className="w-3.5 h-3.5" /> 수정
                </button>
                <button type="button" className={btnDanger} disabled={busy} onClick={() => deleteException(ex)}>
                  <Trash2 className="w-3.5 h-3.5" /> {ex.rangeGroupId != null ? '이 날만 삭제' : '삭제'}
                </button>
                {ex.rangeGroupId != null && (
                  <button type="button" className={btnDanger} disabled={busy} onClick={() => deleteExceptionGroup(ex)}>
                    <CalendarRange className="w-3.5 h-3.5" /> 기간 전체 삭제
                  </button>
                )}
              </div>
            </div>
          ),
        )}

        {creating ? (
          <div className="p-3 rounded-xl border border-indigo-200 dark:border-indigo-900 space-y-2.5">
            <div className="text-xs font-bold">
              {typeLabel(creating.dayType)} 등록 <span className="font-normal text-slate-500">· {scopeName}</span>
            </div>
            <ExceptionFields
              idPrefix="ex-new"
              dayType={creating.dayType}
              value={creating.fields}
              disabled={busy}
              onChange={(f) => setCreating({ ...creating, fields: f })}
            />
            <div className="flex flex-wrap gap-2 justify-end">
              <button type="button" className={btnGhost} disabled={busy} onClick={() => setCreating(null)}>
                취소
              </button>
              <button
                type="button"
                className={btnPrimary}
                disabled={busy || fieldsInvalid(creating.dayType, creating.fields)}
                onClick={createException}
              >
                등록
              </button>
            </div>
          </div>
        ) : ownException ? (
          <p className="text-[11px] text-slate-400">
            {scopeName} 범위에는 이 날짜에 예외가 이미 있습니다. 위에서 수정하거나 삭제하세요.
          </p>
        ) : (
          <div className="grid grid-cols-2 gap-2">
            <button type="button" className={btnGhost} disabled={busy} onClick={() => startCreate('REST')}>
              <Coffee className="w-3.5 h-3.5 text-amber-500" /> 일회성 휴식
            </button>
            <button
              type="button"
              className={day.writable ? btnGhost : `${btnGhost} border-emerald-300 dark:border-emerald-800`}
              disabled={busy}
              onClick={() => startCreate('WORK')}
            >
              <PenLine className="w-3.5 h-3.5 text-emerald-500" /> 예외 집필일
            </button>
            <p className="col-span-2 text-[11px] text-slate-400">등록 범위: {scopeName}</p>
          </div>
        )}
      </section>

      {/* 날짜별 메모 */}
      <section className="space-y-2">
        <h5 className="text-xs font-bold text-slate-700 dark:text-slate-200 flex items-center gap-1.5">
          <StickyNote className="w-3.5 h-3.5 text-amber-500" /> 날짜 메모
        </h5>
        {day.memos.length === 0 && <p className="text-xs text-slate-400">등록된 메모가 없습니다.</p>}
        {day.memos.map((m) =>
          memoEdit?.memoId === m.memoId ? (
            <div key={m.memoId} className="space-y-1.5">
              <textarea
                className={`${input} resize-y min-h-[72px]`}
                value={memoEdit.content}
                disabled={busy}
                onChange={(e) => setMemoEdit({ ...memoEdit, content: e.target.value })}
                aria-label="메모 수정"
              />
              <div className="flex items-center justify-between gap-2">
                <ByteCounter value={memoEdit.content} max={SCHEDULE_LIMITS.memoContent} />
                <div className="flex gap-2">
                  <button type="button" className={btnGhost} disabled={busy} onClick={() => setMemoEdit(null)}>
                    취소
                  </button>
                  <button
                    type="button"
                    className={btnPrimary}
                    disabled={busy || !memoEdit.content.trim() || isOverBytes(memoEdit.content, SCHEDULE_LIMITS.memoContent)}
                    onClick={saveMemo}
                  >
                    저장
                  </button>
                </div>
              </div>
            </div>
          ) : (
            <div
              key={m.memoId}
              className="p-3 rounded-xl bg-amber-50/60 dark:bg-amber-950/20 border border-amber-200/60 dark:border-amber-900/60 space-y-1.5"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 min-w-0">
                  <ScopeBadge scope={m.scope} />
                  {showMemoNovelTitle && m.novelTitle && (
                    <span
                      className="inline-flex items-center gap-1 text-[11px] font-semibold text-slate-600 dark:text-slate-300 truncate"
                      title={m.novelTitle}
                    >
                      <BookOpen className="w-3 h-3 shrink-0 text-violet-500" aria-hidden />
                      <span className="truncate">{m.novelTitle}</span>
                    </span>
                  )}
                </div>
                <div className="flex gap-1 shrink-0">
                  <button
                    type="button"
                    className="p-1 rounded hover:bg-amber-100 dark:hover:bg-amber-900/40"
                    disabled={busy}
                    onClick={() => setMemoEdit({ memoId: m.memoId, content: m.content })}
                    aria-label="메모 수정"
                  >
                    <Pencil className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    className="p-1 rounded text-rose-600 hover:bg-rose-100 dark:hover:bg-rose-950/50"
                    disabled={busy}
                    onClick={() => deleteMemo(m)}
                    aria-label="메모 삭제"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
              <p className="text-xs whitespace-pre-wrap break-words">{m.content}</p>
            </div>
          ),
        )}
        <div className="space-y-1.5">
          <textarea
            className={`${input} resize-y min-h-[64px]`}
            placeholder="집필 계획, 마감 체크포인트, 휴식 사유 등"
            value={newMemo}
            disabled={busy}
            onChange={(e) => setNewMemo(e.target.value)}
            aria-label="새 메모"
          />
          <div className="flex items-center justify-between gap-2">
            <ByteCounter value={newMemo} max={SCHEDULE_LIMITS.memoContent} />
            <button
              type="button"
              className={btnPrimary}
              disabled={busy || !newMemo.trim() || isOverBytes(newMemo, SCHEDULE_LIMITS.memoContent)}
              onClick={addMemo}
            >
              <Plus className="w-3.5 h-3.5" /> 메모 추가
            </button>
          </div>
          <p className="text-[11px] text-slate-400">저장 범위: {scopeName}</p>
        </div>
      </section>
    </div>
  );
}

function DayTypeSwitch({ value, onChange, disabled }: { value: DayType; onChange: (t: DayType) => void; disabled?: boolean }) {
  const opt = (t: DayType, text: string) => (
    <button
      type="button"
      disabled={disabled}
      onClick={() => onChange(t)}
      aria-pressed={value === t}
      className={`flex-1 px-2 py-1.5 rounded-md text-xs font-semibold ${
        value === t ? 'bg-white dark:bg-slate-700 shadow-sm' : 'text-slate-500 dark:text-slate-400'
      }`}
    >
      {text}
    </button>
  );
  return (
    <div className="flex p-0.5 rounded-lg bg-slate-100 dark:bg-slate-800">
      {opt('REST', '일회성 휴식')}
      {opt('WORK', '예외 집필일')}
    </div>
  );
}
