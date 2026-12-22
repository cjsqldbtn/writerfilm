import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, ClipboardList, ExternalLink, Loader2, RefreshCw, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  ITEM_STATUS_LABEL, ITEM_TYPE_LABEL, LINK_ROLE_LABEL, storyboardApi, type ChapterStoryboardItem,
} from '../../api/storyboard';
import { ITEM_STATUS_TEXT, ITEM_TYPE_BADGE } from '../storyboard/storyboardUi';

interface Props {
  chapterId: number;
  onClose: () => void;
}

/**
 * 에디터의 '연결된 스토리보드 항목' 패널 (설계서 5.6 에디터 연동, 6.1).
 * 확인 필요 항목은 붉게 강조하고, 여기서 바로 켜고 끌 수 있다.
 */
export default function StoryboardLinksPanel({ chapterId, onClose }: Props) {
  const [rows, setRows] = useState<ChapterStoryboardItem[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [token, setToken] = useState(0);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    storyboardApi
      .itemsForChapter(chapterId)
      .then((list) => !cancelled && setRows(list))
      .catch((err) => !cancelled && setError(errorMessage(err, '연결된 스토리보드 항목을 불러오지 못했습니다.')))
      .finally(() => !cancelled && setLoading(false));
    return () => {
      cancelled = true;
    };
  }, [chapterId, token]);

  const toggleCheck = useCallback(async (row: ChapterStoryboardItem) => {
    const itemId = row.item.itemId;
    setBusyId(itemId);
    setActionError(null);
    try {
      const updated = await storyboardApi.setNeedsCheck(itemId, !row.item.needsCheck);
      setRows((prev) =>
        prev && prev.map((r) => (r.item.itemId === itemId ? { ...r, item: { ...r.item, needsCheck: updated.needsCheck } } : r)),
      );
    } catch (err) {
      setActionError(errorMessage(err, '확인 필요 상태를 바꾸지 못했습니다.'));
    } finally {
      setBusyId(null);
    }
  }, []);

  const needsCheckCount = rows?.filter((r) => r.item.needsCheck).length ?? 0;

  return (
    <div className="h-full flex flex-col bg-white dark:bg-slate-900">
      <div className="px-3 py-2.5 border-b border-slate-200 dark:border-slate-800 flex items-center gap-2 shrink-0">
        <ClipboardList className="w-4 h-4 text-indigo-600" />
        <h2 className="text-sm font-bold flex-1 truncate">연결된 스토리보드 항목</h2>
        <button
          onClick={() => setToken((t) => t + 1)}
          disabled={loading}
          className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
          title="새로고침"
          aria-label="새로고침"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
        </button>
        <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
          <X className="w-4 h-4" />
        </button>
      </div>

      {rows && rows.length > 0 && needsCheckCount > 0 && (
        <div className="px-3 py-2 bg-red-50 dark:bg-red-950/40 border-b border-red-200 dark:border-red-900 text-[11px] font-semibold text-red-700 dark:text-red-300 flex items-center gap-1.5 shrink-0">
          <AlertTriangle className="w-3.5 h-3.5" /> 확인 필요 항목 {needsCheckCount}개
        </div>
      )}
      {actionError && (
        <p className="px-3 py-2 text-[11px] text-red-600 dark:text-red-400 border-b border-red-200 dark:border-red-900 shrink-0">
          {actionError}
        </p>
      )}

      <div className="flex-1 overflow-y-auto p-3 space-y-2.5">
        {rows == null && loading ? (
          <p className="py-10 text-center text-xs text-slate-400 flex items-center justify-center gap-1.5">
            <Loader2 className="w-4 h-4 animate-spin" /> 불러오는 중…
          </p>
        ) : error && rows == null ? (
          <div className="py-10 text-center space-y-2">
            <p className="text-xs text-red-600 dark:text-red-400">{error}</p>
            <button onClick={() => setToken((t) => t + 1)} className="text-xs font-semibold text-indigo-600 hover:underline">
              다시 시도
            </button>
          </div>
        ) : rows && rows.length === 0 ? (
          <div className="py-10 text-center space-y-2">
            <p className="text-xs text-slate-500 dark:text-slate-400">이 회차에 연결된 스토리보드 항목이 없습니다.</p>
            <Link to="/storyboard" className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
              스토리보드에서 연결하기 <ExternalLink className="w-3 h-3" />
            </Link>
          </div>
        ) : (
          rows?.map((row) => {
            const { item } = row;
            const card = item.needsCheck
              ? 'bg-red-50/90 dark:bg-red-950/40 border-red-400 dark:border-red-700 ring-1 ring-red-400/30'
              : 'bg-slate-50/70 dark:bg-slate-850 border-slate-200/80 dark:border-slate-800';
            return (
              <div key={item.itemId} className={`p-3 rounded-xl border ${card}`}>
                <div className="flex items-center justify-between gap-2 mb-1.5">
                  <div className="flex items-center gap-1.5 min-w-0 flex-wrap">
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded ${ITEM_TYPE_BADGE[item.itemType] ?? ITEM_TYPE_BADGE.ETC}`}>
                      {ITEM_TYPE_LABEL[item.itemType] ?? item.itemType}
                    </span>
                    <span className="text-[10px] font-semibold px-1.5 py-0.5 rounded border border-slate-200 dark:border-slate-700 text-slate-500 dark:text-slate-400">
                      {LINK_ROLE_LABEL[row.linkRole] ?? row.linkRole}
                    </span>
                    <span className={`text-[11px] ${ITEM_STATUS_TEXT[item.status] ?? 'text-slate-400'}`}>
                      {ITEM_STATUS_LABEL[item.status] ?? item.status}
                    </span>
                  </div>
                  <label
                    className={`inline-flex items-center gap-1 text-[11px] font-bold cursor-pointer select-none shrink-0 ${
                      item.needsCheck ? 'text-red-600 dark:text-red-400' : 'text-slate-400'
                    }`}
                  >
                    <input
                      type="checkbox"
                      checked={item.needsCheck}
                      disabled={busyId === item.itemId}
                      onChange={() => void toggleCheck(row)}
                      className="rounded accent-red-600"
                    />
                    확인 필요
                  </label>
                </div>
                <p className={`text-sm font-semibold flex items-start gap-1 ${item.needsCheck ? 'text-red-700 dark:text-red-300' : ''}`}>
                  {item.needsCheck && <AlertTriangle className="w-3.5 h-3.5 mt-0.5 shrink-0" />}
                  <span className="break-words min-w-0">{item.title}</span>
                </p>
                {item.content && (
                  <p className="mt-1 text-[11px] text-slate-500 dark:text-slate-400 line-clamp-3 whitespace-pre-line">{item.content}</p>
                )}
                <div className="mt-2 flex items-center justify-between gap-2 text-[11px] text-slate-400">
                  <span className="truncate">{item.storyboardChapterTitle}</span>
                  <Link
                    to={`/storyboard?item=${item.itemId}`}
                    className="inline-flex items-center gap-0.5 font-semibold text-indigo-600 dark:text-indigo-400 hover:underline shrink-0"
                  >
                    스토리보드에서 보기 <ExternalLink className="w-3 h-3" />
                  </Link>
                </div>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
