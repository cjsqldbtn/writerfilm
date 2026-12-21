import { useState, type FormEvent } from 'react';
import { CalendarRange } from 'lucide-react';
import { errorMessage, errorStatus } from '../../api/client';
import { scheduleApi } from '../../api/schedule';
import ExceptionFields, { emptyFields, fieldsInvalid, reasonOf } from './ExceptionFields';
import { blankToNull, btnPrimary, card, ErrorText, input, label } from './ui';

const MAX_DAYS = 366;

function inclusiveDays(start: string, end: string): number {
  const ms = Date.parse(`${end}T00:00:00Z`) - Date.parse(`${start}T00:00:00Z`);
  return Math.round(ms / 86_400_000) + 1;
}

interface Props {
  novelId: number | null;
  scopeName: string;
  /** 달력에서 선택한 날짜 (시작일 기본값) */
  defaultDate: string | null;
  onChanged: () => Promise<void>;
}

export default function RangeRestForm({ novelId, scopeName, defaultDate, onChanged }: Props) {
  const [start, setStart] = useState(defaultDate ?? '');
  const [end, setEnd] = useState(defaultDate ?? '');
  const [fields, setFields] = useState(() => emptyFields('REST'));
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<string | null>(null);

  const days = start && end ? inclusiveDays(start, end) : 0;
  const rangeError =
    start && end && days < 1
      ? '종료일은 시작일보다 빠를 수 없습니다.'
      : days > MAX_DAYS
        ? `기간 휴식은 최대 ${MAX_DAYS}일까지 등록할 수 있습니다.`
        : null;

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (!start || !end || rangeError) return;
    setBusy(true);
    setError(null);
    setDone(null);
    try {
      const created = await scheduleApi.createExceptionRange({
        novelId, startDate: start, endDate: end, dayType: 'REST',
        reason: reasonOf('REST', fields), memo: blankToNull(fields.memo),
      });
      setDone(
        `${created.length}일의 휴식을 하나의 기간으로 등록했습니다. 달력에서 날짜를 눌러 '기간 전체 삭제'로 한 번에 지울 수 있습니다.`,
      );
      setFields(emptyFields('REST'));
      await onChanged();
    } catch (err) {
      const msg = errorMessage(err);
      setError(errorStatus(err) === 409 ? `${msg}\n해당 날짜의 기존 예외를 먼저 수정·삭제하거나 기간을 조정하세요.` : msg);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} className={`${card} space-y-3`}>
      <div>
        <h4 className="font-bold text-sm flex items-center gap-2">
          <CalendarRange className="w-4 h-4 text-amber-500" /> 기간 휴식 등록
        </h4>
        <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
          여행 · 휴재처럼 연속된 휴식 기간을 한 번에 등록합니다. 범위: {scopeName}
        </p>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div>
          <label className={label} htmlFor="range-start">시작일</label>
          <input id="range-start" type="date" className={input} value={start} required disabled={busy}
            onChange={(e) => { setStart(e.target.value); if (!end || e.target.value > end) setEnd(e.target.value); }} />
        </div>
        <div>
          <label className={label} htmlFor="range-end">종료일</label>
          <input id="range-end" type="date" className={input} value={end} min={start || undefined} required disabled={busy}
            onChange={(e) => setEnd(e.target.value)} />
        </div>
      </div>
      {days > 0 && !rangeError && <p className="text-[11px] text-slate-500">총 {days}일</p>}
      <ExceptionFields idPrefix="range" dayType="REST" value={fields} onChange={setFields} disabled={busy} />
      <ErrorText message={rangeError ?? error} />
      {done && <p className="text-xs text-emerald-600 dark:text-emerald-400">{done}</p>}
      <div className="flex justify-end">
        <button type="submit" className={btnPrimary} disabled={busy || !start || !end || !!rangeError || fieldsInvalid('REST', fields)}>
          {busy ? '등록 중...' : '기간 휴식 등록'}
        </button>
      </div>
    </form>
  );
}
