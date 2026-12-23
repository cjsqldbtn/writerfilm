import type { FormEvent, ReactNode } from 'react';
import { Loader2, X } from 'lucide-react';

interface Props {
  title: ReactNode;
  onClose: () => void;
  /** 있으면 form으로 감싸고 저장 버튼을 보여준다 */
  onSubmit?: (e: FormEvent) => void;
  submitText?: string;
  busy?: boolean;
  error?: string | null;
  width?: 'md' | 'lg';
  children: ReactNode;
}

/** 출판사·계약·메일 기록 공통 모달 (모바일에서는 아래에서 올라오는 시트) */
export default function ModalShell({ title, onClose, onSubmit, submitText = '저장', busy, error, width = 'md', children }: Props) {
  const body = (
    <>
      <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800 shrink-0">
        <h3 className="font-bold text-sm">{title}</h3>
        <button type="button" onClick={onClose} disabled={busy} className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50" aria-label="닫기">
          <X className="w-4 h-4" />
        </button>
      </div>
      <div className="p-5 space-y-4 overflow-y-auto">
        {children}
        {error && (
          <p role="alert" className="text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 border border-rose-200/70 dark:border-rose-900 rounded-lg px-3 py-2 whitespace-pre-line break-keep">
            {error}
          </p>
        )}
      </div>
      {onSubmit && (
        <div className="px-5 py-4 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800 shrink-0">
          <button
            type="button"
            onClick={onClose}
            disabled={busy}
            className="px-3.5 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
          >
            취소
          </button>
          <button
            type="submit"
            disabled={busy}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-60"
          >
            {busy && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
            {submitText}
          </button>
        </div>
      )}
    </>
  );
  const panel = `w-full ${width === 'lg' ? 'sm:max-w-2xl' : 'sm:max-w-md'} max-h-[92vh] flex flex-col bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl`;
  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4" onClick={busy ? undefined : onClose}>
      {onSubmit ? (
        <form role="dialog" aria-modal="true" onSubmit={onSubmit} onClick={(e) => e.stopPropagation()} className={panel}>
          {body}
        </form>
      ) : (
        <div role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} className={panel}>
          {body}
        </div>
      )}
    </div>
  );
}
