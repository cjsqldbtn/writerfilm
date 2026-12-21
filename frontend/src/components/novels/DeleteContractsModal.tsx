import { AlertTriangle, Loader2, X } from 'lucide-react';
import { CONTRACT_STATUS_LABEL, type ContractStatus, type Novel, type NovelDeleteConflict } from '../../api/novels';

interface Props {
  novel: Novel;
  conflict: NovelDeleteConflict;
  busy: boolean;
  error: string | null;
  onCancel: () => void;
  onConfirm: () => void;
}

const statusLabel = (s: string) => CONTRACT_STATUS_LABEL[s as ContractStatus] ?? s;

/** 출판 계약이 등록된 작품 삭제 경고 (409 CONTRACTS_EXIST → 확인 시 confirm=true로 다시 삭제) [N5] */
export default function DeleteContractsModal({ novel, conflict, busy, error, onCancel, onConfirm }: Props) {
  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4" onClick={busy ? undefined : onCancel}>
      <div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="delete-contracts-title"
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <h3 id="delete-contracts-title" className="font-bold text-sm flex items-center gap-1.5 text-red-600 dark:text-red-400">
            <AlertTriangle className="w-4 h-4" />
            출판 계약이 있는 작품입니다
          </h3>
          <button
            type="button"
            onClick={onCancel}
            disabled={busy}
            className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
            aria-label="닫기"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-4">
          <p className="text-xs text-slate-600 dark:text-slate-300">
            <strong className="font-bold">'{novel.title}'</strong>에 아래 출판 계약이 등록되어 있습니다.
          </p>
          <ul className="max-h-56 overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800 rounded-xl border border-slate-200 dark:border-slate-800">
            {conflict.contracts.length === 0 ? (
              <li className="px-3 py-2.5 text-xs text-slate-400">계약 정보를 불러오지 못했습니다.</li>
            ) : (
              conflict.contracts.map((c) => (
                <li key={c.contractId} className="px-3 py-2.5 flex items-center justify-between gap-2 text-xs">
                  <div className="min-w-0">
                    <p className="font-semibold truncate">{c.publisherName}</p>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400">계약일 {c.contractDate ?? '-'}</p>
                  </div>
                  <span className="shrink-0 text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                    {statusLabel(c.contractStatus)}
                  </span>
                </li>
              ))
            )}
          </ul>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            {conflict.message || '삭제해도 계약·정산 기록은 보존됩니다. 정말 삭제하시겠습니까?'}
          </p>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            작품은 목록에서 사라지지만 집필 기록(잔디·스트릭·통계)은 그대로 남습니다.
          </p>
          {error && (
            <p role="alert" className="text-xs text-red-600 dark:text-red-400">
              {error}
            </p>
          )}
        </div>

        <div className="px-5 py-4 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
          <button
            type="button"
            onClick={onCancel}
            disabled={busy}
            className="px-3.5 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
          >
            취소
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={busy}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-red-600 hover:bg-red-700 text-white disabled:opacity-60"
          >
            {busy && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
            확인 후 삭제
          </button>
        </div>
      </div>
    </div>
  );
}
