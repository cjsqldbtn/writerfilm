import type { CharacterField } from '../../api/characters';
import { input } from '../calendar/ui';

interface Props {
  field: CharacterField;
  value: string;
  onChange: (value: string) => void;
  disabled?: boolean;
}

/** 속성 입력 타입별 입력 컨트롤. 값은 문자열로 다루고 서버가 타입별로 검증·정규화한다. */
export default function FieldInput({ field, value, onChange, disabled }: Props) {
  const id = `field-${field.fieldId}`;
  switch (field.fieldType) {
    case 'TEXTAREA':
      return (
        <textarea
          id={id}
          rows={4}
          value={value}
          disabled={disabled}
          onChange={(e) => onChange(e.target.value)}
          className={`${input} resize-y leading-relaxed`}
        />
      );
    case 'NUMBER':
      return (
        <input
          id={id}
          inputMode="decimal"
          value={value}
          disabled={disabled}
          onChange={(e) => onChange(e.target.value)}
          className={input}
          placeholder="숫자"
        />
      );
    case 'DATE':
      return (
        <input id={id} type="date" value={value} disabled={disabled} onChange={(e) => onChange(e.target.value)} className={input} />
      );
    case 'CHECK':
      return (
        <label className="inline-flex items-center gap-2 text-sm py-1.5">
          <input
            id={id}
            type="checkbox"
            checked={value === 'true'}
            disabled={disabled}
            onChange={(e) => onChange(e.target.checked ? 'true' : '')}
            className="w-4 h-4 accent-indigo-600"
          />
          <span className="text-slate-600 dark:text-slate-300">{value === 'true' ? '예' : '아니요'}</span>
        </label>
      );
    // SELECT: 작품 속성(CHARACTER_FIELD)에는 선택지 컬럼이 없어 한 줄 자유 입력으로 받는다 (DDL 한계)
    case 'SELECT':
    case 'TEXT':
    default:
      return (
        <input
          id={id}
          value={value}
          disabled={disabled}
          onChange={(e) => onChange(e.target.value)}
          className={input}
          placeholder={field.fieldType === 'SELECT' ? '선택값 입력' : undefined}
        />
      );
  }
}
