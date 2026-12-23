import type { MailType, ProcessStatus } from '../../api/mails';

export const MAIL_TYPE_BADGE: Record<MailType, string> = {
  SUBMISSION: 'bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300',
  REPLY: 'bg-sky-50 dark:bg-sky-950 text-sky-700 dark:text-sky-300',
  CONTRACT: 'bg-emerald-50 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-300',
  REVISION: 'bg-amber-50 dark:bg-amber-950 text-amber-700 dark:text-amber-300',
  SETTLEMENT: 'bg-violet-50 dark:bg-violet-950 text-violet-700 dark:text-violet-300',
  ETC: 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300',
};

export const PROCESS_STATUS_BADGE: Record<ProcessStatus, string> = {
  UNREAD: 'bg-rose-50 dark:bg-rose-950 text-rose-700 dark:text-rose-300 border-rose-200 dark:border-rose-900',
  CONFIRMED: 'bg-slate-50 dark:bg-slate-800 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-700',
  FOLLOW_UP: 'bg-amber-50 dark:bg-amber-950 text-amber-700 dark:text-amber-300 border-amber-200 dark:border-amber-900',
};

const pad = (n: number) => String(n).padStart(2, '0');

/** 서버 LocalDateTime 'YYYY-MM-DDTHH:mm:ss' → 'YYYY-MM-DD HH:mm' */
export function dateTimeText(iso: string | null | undefined): string {
  if (!iso) return '-';
  return iso.slice(0, 16).replace('T', ' ');
}

/** 서버 LocalDateTime → <input type="datetime-local"> 값 */
export const toLocalInput = (iso: string | null | undefined) => (iso ? iso.slice(0, 16) : '');

/** 지금 시각 (datetime-local 값) */
export function nowLocalInput(): string {
  const d = new Date();
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}
