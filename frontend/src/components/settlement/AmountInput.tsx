import { useLayoutEffect, useRef, type InputHTMLAttributes } from 'react';

/** 입력 중인 금액 문자열에 천 단위 구분 기호를 넣는다 (소수 둘째 자리까지, 음수는 allowNegative일 때만) */
export function formatTyping(raw: string, allowNegative = false): string {
  const neg = allowNegative && raw.trim().startsWith('-');
  const kept = raw.replace(/[^\d.]/g, '');
  const dot = kept.indexOf('.');
  let intPart = dot >= 0 ? kept.slice(0, dot) : kept;
  const decPart = dot >= 0 ? kept.slice(dot + 1).replace(/\./g, '').slice(0, 2) : null;
  intPart = intPart.replace(/^0+(?=\d)/, '');
  if (intPart === '' && decPart != null) intPart = '0';
  const grouped = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  return `${neg ? '-' : ''}${grouped}${decPart != null ? `.${decPart}` : ''}`;
}

interface Props extends Omit<InputHTMLAttributes<HTMLInputElement>, 'value' | 'onChange' | 'type'> {
  value: string;
  onChange: (text: string) => void;
  allowNegative?: boolean;
}

/** 천 단위 구분 기호가 붙는 금액 입력란 (원). 커서 위치는 숫자 개수 기준으로 유지한다 */
export default function AmountInput({ value, onChange, allowNegative = false, className = '', ...rest }: Props) {
  const ref = useRef<HTMLInputElement>(null);
  const caretDigits = useRef<number | null>(null);

  useLayoutEffect(() => {
    const el = ref.current;
    const digits = caretDigits.current;
    if (!el || digits == null || document.activeElement !== el) return;
    caretDigits.current = null;
    let pos = 0;
    let seen = 0;
    while (pos < value.length && seen < digits) {
      if (/[\d.-]/.test(value[pos])) seen++;
      pos++;
    }
    el.setSelectionRange(pos, pos);
  }, [value]);

  return (
    <div className="relative">
      <input
        {...rest}
        ref={ref}
        type="text"
        inputMode="decimal"
        autoComplete="off"
        value={value}
        onChange={(e) => {
          const raw = e.target.value;
          const caret = e.target.selectionStart ?? raw.length;
          caretDigits.current = raw.slice(0, caret).replace(/[^\d.-]/g, '').length;
          onChange(formatTyping(raw, allowNegative));
        }}
        className={`${className} pr-8 text-right tabular-nums`}
      />
      <span className="absolute right-3 top-1/2 -translate-y-1/2 text-xs text-slate-400 pointer-events-none">원</span>
    </div>
  );
}
