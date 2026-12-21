/** 숫자에 천 단위 구분 기호 */
export const num = (n: number | null | undefined) => (n == null ? '-' : n.toLocaleString('ko-KR'));

/** 'YYYY-MM-DD' (로컬 날짜) */
export function ymd(d: Date): string {
  const p = (x: number) => String(x).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}

/** D-Day 표기: 0 -> D-Day, 3 -> D-3, -2 -> D+2 */
export function dday(n: number | null | undefined): string {
  if (n == null) return '-';
  if (n === 0) return 'D-Day';
  return n > 0 ? `D-${n}` : `D+${-n}`;
}

/** ISO 날짜/일시 -> '12월 21일' 또는 '12/21 14:05' */
export function shortDateTime(iso: string | null | undefined): string {
  if (!iso) return '-';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  const p = (x: number) => String(x).padStart(2, '0');
  return `${d.getMonth() + 1}/${d.getDate()} ${p(d.getHours())}:${p(d.getMinutes())}`;
}
