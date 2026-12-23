import { History } from 'lucide-react';
import type { ExportHistoryItem } from '../../api/export';
import { shortDateTime } from '../../lib/format';

interface Props {
  /** null이면 불러오는 중 */
  history: ExportHistoryItem[] | null;
  failed: boolean;
}

/** 최근 내보내기 이력 (형식 + 일시). 파일은 서버에 저장하지 않으므로 다시 내려받기는 없다 */
export default function ExportHistoryList({ history, failed }: Props) {
  return (
    <div>
      <span className="flex items-center gap-1 text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5">
        <History className="w-3.5 h-3.5" />
        최근 내보내기
      </span>
      {failed ? (
        <p className="text-[11px] text-slate-400">이력을 불러오지 못했습니다.</p>
      ) : history == null ? (
        <p className="text-[11px] text-slate-400">불러오는 중…</p>
      ) : history.length === 0 ? (
        <p className="text-[11px] text-slate-400">아직 내보낸 기록이 없습니다.</p>
      ) : (
        <ul className="max-h-28 overflow-y-auto rounded-lg border border-slate-200 dark:border-slate-700 divide-y divide-slate-100 dark:divide-slate-800">
          {history.map((h) => (
            <li key={h.exportId} className="flex items-center justify-between px-3 py-1.5 text-xs">
              <span className="inline-block min-w-11 text-center px-1.5 py-0.5 rounded bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold text-slate-600 dark:text-slate-300">
                {h.fileType}
              </span>
              <span className="text-slate-500 dark:text-slate-400 tabular-nums" title={h.createdAt}>
                {shortDateTime(h.createdAt)}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
