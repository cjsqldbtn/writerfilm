import { AlertTriangle, CheckCircle2, CircleDot, CloudOff, Loader2, XCircle, type LucideIcon } from 'lucide-react';
import type { SaveStatus } from './autosave';

const VIEW: Record<SaveStatus, { label: string; icon: LucideIcon; cls: string; spin?: boolean }> = {
  saved: { label: '저장됨', icon: CheckCircle2, cls: 'text-emerald-600 dark:text-emerald-400' },
  dirty: { label: '변경 사항 있음', icon: CircleDot, cls: 'text-amber-600 dark:text-amber-400' },
  saving: { label: '저장 중…', icon: Loader2, cls: 'text-slate-500 dark:text-slate-400', spin: true },
  offline: { label: '오프라인 - 임시 저장됨', icon: CloudOff, cls: 'text-orange-600 dark:text-orange-400' },
  error: { label: '저장 실패 - 임시 저장됨', icon: XCircle, cls: 'text-red-600 dark:text-red-400' },
  conflict: { label: '충돌', icon: AlertTriangle, cls: 'text-red-600 dark:text-red-400' },
};

export default function SaveStatusBadge({ status, message }: { status: SaveStatus; message: string | null }) {
  const v = VIEW[status];
  const Icon = v.icon;
  return (
    <span className={`text-[11px] font-medium flex items-center gap-1 px-1.5 whitespace-nowrap ${v.cls}`} title={message ?? v.label} role="status">
      <Icon className={`w-3.5 h-3.5 shrink-0 ${v.spin ? 'animate-spin' : ''}`} />
      <span className="hidden sm:inline">{v.label}</span>
    </span>
  );
}
