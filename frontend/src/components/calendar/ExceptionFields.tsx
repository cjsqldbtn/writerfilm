import { REST_REASONS, SCHEDULE_LIMITS, type DayType } from '../../api/schedule';
import { ByteCounter, input, isOverBytes, label } from './ui';

/** 사유(선택 + 기타 직접 입력)와 메모 입력값 */
export interface ExceptionFieldsValue {
  /** REST_REASONS 중 하나 또는 '' (선택 안 함) */
  choice: string;
  /** choice가 '기타'일 때 직접 입력한 사유, WORK일 때는 자유 입력 사유 */
  custom: string;
  memo: string;
}

export const emptyFields = (dayType: DayType): ExceptionFieldsValue => ({
  choice: dayType === 'REST' ? REST_REASONS[0] : '',
  custom: '',
  memo: '',
});

/** 저장된 사유 문자열을 입력값으로 되돌린다 */
export function fieldsFrom(dayType: DayType, reason: string | null, memo: string | null): ExceptionFieldsValue {
  const m = memo ?? '';
  if (dayType === 'WORK') return { choice: '', custom: reason ?? '', memo: m };
  if (!reason) return { choice: '', custom: '', memo: m };
  if ((REST_REASONS as readonly string[]).includes(reason)) return { choice: reason, custom: '', memo: m };
  return { choice: '기타', custom: reason, memo: m };
}

/** 입력값 -> 서버에 보낼 사유 (없으면 null) */
export function reasonOf(dayType: DayType, v: ExceptionFieldsValue): string | null {
  if (dayType === 'WORK' || v.choice === '기타') {
    const c = v.custom.trim();
    if (c) return c;
    return dayType === 'WORK' ? null : '기타';
  }
  return v.choice || null;
}

export function fieldsInvalid(dayType: DayType, v: ExceptionFieldsValue): boolean {
  const reason = reasonOf(dayType, v) ?? '';
  return isOverBytes(reason, SCHEDULE_LIMITS.exceptionReason) || isOverBytes(v.memo, SCHEDULE_LIMITS.exceptionMemo);
}

interface Props {
  dayType: DayType;
  value: ExceptionFieldsValue;
  onChange: (v: ExceptionFieldsValue) => void;
  disabled?: boolean;
  idPrefix: string;
}

export default function ExceptionFields({ dayType, value, onChange, disabled, idPrefix }: Props) {
  const showCustom = dayType === 'WORK' || value.choice === '기타';
  return (
    <div className="space-y-2.5">
      {dayType === 'REST' && (
        <div>
          <label className={label} htmlFor={`${idPrefix}-reason`}>
            휴식 사유
          </label>
          <select
            id={`${idPrefix}-reason`}
            className={input}
            value={value.choice}
            disabled={disabled}
            onChange={(e) => onChange({ ...value, choice: e.target.value })}
          >
            <option value="">선택 안 함</option>
            {REST_REASONS.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>
        </div>
      )}
      {showCustom && (
        <div>
          <div className="flex items-center justify-between">
            <label className={label} htmlFor={`${idPrefix}-custom`}>
              {dayType === 'WORK' ? '사유 (선택)' : '기타 사유 직접 입력 (선택)'}
            </label>
            <ByteCounter value={reasonOf(dayType, value) ?? ''} max={SCHEDULE_LIMITS.exceptionReason} />
          </div>
          <input
            id={`${idPrefix}-custom`}
            className={input}
            value={value.custom}
            disabled={disabled}
            placeholder={dayType === 'WORK' ? '예: 마감 전 보충 집필' : '예: 가족 행사'}
            onChange={(e) => onChange({ ...value, custom: e.target.value })}
          />
        </div>
      )}
      <div>
        <div className="flex items-center justify-between">
          <label className={label} htmlFor={`${idPrefix}-memo`}>
            메모 (선택)
          </label>
          <ByteCounter value={value.memo} max={SCHEDULE_LIMITS.exceptionMemo} />
        </div>
        <textarea
          id={`${idPrefix}-memo`}
          className={`${input} resize-y min-h-[60px]`}
          rows={2}
          value={value.memo}
          disabled={disabled}
          onChange={(e) => onChange({ ...value, memo: e.target.value })}
        />
      </div>
    </div>
  );
}
