import { useEffect, useState } from 'react';
import { Link2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import type { ChapterSummary } from '../../api/chapters';
import {
  LINK_ROLE_LABEL,
  storyboardApi,
  type ItemChapterLink,
  type StoryboardItem,
  type StoryboardLinkRole,
} from '../../api/storyboard';

interface Props {
  item: StoryboardItem;
  /** 작품의 원고 회차 목록 */
  chapters: ChapterSummary[];
  chaptersError: string | null;
  /** 닫을 때 연결이 바뀌었는지 알려 준다 */
  onClose: (changed: boolean) => void;
}

const ROLES = Object.keys(LINK_ROLE_LABEL) as StoryboardLinkRole[];

/** 스토리 항목 ↔ 원고 회차 연결 (설계서 5.6 화면 동작 2~3: 회차 선택 팝업) */
export default function LinkChaptersModal({ item, chapters, chaptersError, onClose }: Props) {
  const [links, setLinks] = useState<ItemChapterLink[]>(item.links);
  const [newRole, setNewRole] = useState<StoryboardLinkRole>('RELATED');
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [changed, setChanged] = useState(false);

  useEffect(() => setLinks(item.links), [item]);

  const byChapter = new Map(links.map((l) => [l.chapterId, l]));

  const run = async (chapterId: number, fn: () => Promise<ItemChapterLink[]>, fallback: string) => {
    setBusyId(chapterId);
    setError(null);
    try {
      setLinks(await fn());
      setChanged(true);
    } catch (err) {
      setError(errorMessage(err, fallback));
    } finally {
      setBusyId(null);
    }
  };

  const toggle = (chapterId: number) => {
    if (byChapter.has(chapterId)) {
      run(chapterId, () => storyboardApi.unlink(item.itemId, chapterId), '연결을 해제하지 못했습니다.');
    } else {
      run(chapterId, () => storyboardApi.link(item.itemId, chapterId, newRole), '회차를 연결하지 못했습니다.');
    }
  };

  const changeRole = (chapterId: number, role: StoryboardLinkRole) =>
    run(chapterId, () => storyboardApi.changeLinkRole(item.itemId, chapterId, role), '연결 역할을 바꾸지 못했습니다.');

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4"
      onClick={() => onClose(changed)}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-lg max-h-[85vh] flex flex-col bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <div className="min-w-0">
            <h3 className="font-bold text-sm flex items-center gap-1.5">
              <Link2 className="w-4 h-4 text-indigo-600" /> 원고 회차 연결
            </h3>
            <p className="text-[11px] text-slate-500 truncate mt-0.5" title={item.title}>
              {item.title}
            </p>
          </div>
          <button onClick={() => onClose(changed)} className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="px-5 py-3 flex items-center gap-2 text-xs border-b border-slate-100 dark:border-slate-800">
          <span className="text-slate-500">새로 연결할 때 역할</span>
          <select
            value={newRole}
            onChange={(e) => setNewRole(e.target.value as StoryboardLinkRole)}
            className="px-2 py-1 rounded-lg bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700"
          >
            {ROLES.map((r) => (
              <option key={r} value={r}>
                {LINK_ROLE_LABEL[r]}
              </option>
            ))}
          </select>
        </div>

        <div className="flex-1 overflow-y-auto p-3 space-y-1">
          {chaptersError ? (
            <p className="text-xs text-red-600 dark:text-red-400 px-2 py-4">{chaptersError}</p>
          ) : chapters.length === 0 ? (
            <p className="text-xs text-slate-400 px-2 py-6 text-center">이 작품에는 아직 원고 회차가 없습니다.</p>
          ) : (
            chapters.map((ch) => {
              const link = byChapter.get(ch.chapterId);
              return (
                <div
                  key={ch.chapterId}
                  className={`flex items-center gap-2 px-2.5 py-2 rounded-lg text-xs ${
                    link ? 'bg-indigo-50/70 dark:bg-indigo-950/40' : 'hover:bg-slate-50 dark:hover:bg-slate-800/60'
                  }`}
                >
                  <label className="flex-1 min-w-0 flex items-center gap-2 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={!!link}
                      disabled={busyId != null}
                      onChange={() => toggle(ch.chapterId)}
                      className="rounded accent-indigo-600"
                    />
                    <span className="font-semibold shrink-0">{ch.chapterNo}화</span>
                    <span className="truncate text-slate-600 dark:text-slate-300" title={ch.title}>
                      {ch.title}
                    </span>
                  </label>
                  {link && (
                    <select
                      value={link.linkRole}
                      disabled={busyId != null}
                      onChange={(e) => changeRole(ch.chapterId, e.target.value as StoryboardLinkRole)}
                      className="px-2 py-1 rounded-lg bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700"
                    >
                      {ROLES.map((r) => (
                        <option key={r} value={r}>
                          {LINK_ROLE_LABEL[r]}
                        </option>
                      ))}
                    </select>
                  )}
                </div>
              );
            })
          )}
        </div>

        {error && (
          <p className="mx-5 mb-3 text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{error}</p>
        )}
        <div className="px-5 py-3 flex justify-end border-t border-slate-100 dark:border-slate-800">
          <button
            onClick={() => onClose(changed)}
            className="px-4 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white"
          >
            완료
          </button>
        </div>
      </div>
    </div>
  );
}
