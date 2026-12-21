import { useState } from 'react';
import { ListOrdered, Loader2, PanelLeftClose, Plus, Search } from 'lucide-react';
import type { ChapterSummary } from '../../api/chapters';
import { num, shortDateTime } from '../../lib/format';

interface Props {
  chapters: ChapterSummary[] | null;
  loading: boolean;
  error: string | null;
  activeId: number | null;
  creating: boolean;
  canCreate: boolean;
  onSelect: (chapterId: number) => void;
  onCreate: () => void;
  onRetry: () => void;
  onClose: () => void;
}

/** 에디터 좌측 회차 목록 (회차순) */
export default function ChapterSidebar({
  chapters, loading, error, activeId, creating, canCreate, onSelect, onCreate, onRetry, onClose,
}: Props) {
  const [query, setQuery] = useState('');
  const q = query.trim().toLowerCase();
  const filtered = (chapters ?? []).filter(
    (c) => !q || c.title.toLowerCase().includes(q) || String(c.chapterNo) === q.replace(/화$/, ''),
  );

  return (
    <div className="h-full flex flex-col bg-white dark:bg-slate-900">
      <div className="px-3.5 py-2.5 border-b border-slate-200/80 dark:border-slate-800 flex items-center justify-between bg-slate-50/70 dark:bg-slate-850/70 shrink-0">
        <div className="flex items-center gap-1.5 min-w-0">
          <ListOrdered className="w-4 h-4 text-indigo-600 shrink-0" />
          <span className="font-bold text-xs truncate">회차 목록 (회차순)</span>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={onCreate}
            disabled={!canCreate || creating}
            className="p-1 rounded-md bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 hover:bg-indigo-100 dark:hover:bg-indigo-900 disabled:opacity-40"
            title="새 회차 추가"
            aria-label="새 회차 추가"
          >
            {creating ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Plus className="w-3.5 h-3.5" />}
          </button>
          <button
            onClick={onClose}
            className="p-1 rounded-md text-slate-400 hover:bg-slate-200/60 dark:hover:bg-slate-800"
            title="회차 목록 접기"
            aria-label="회차 목록 접기"
          >
            <PanelLeftClose className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      <div className="p-2.5 border-b border-slate-100 dark:border-slate-800 shrink-0">
        <div className="relative">
          <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="회차 번호 또는 제목 검색..."
            className="w-full pl-8 pr-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-[11px] focus:outline-none focus:border-indigo-400"
          />
        </div>
      </div>

      <div className="flex-1 overflow-y-auto p-2 space-y-1">
        {loading && chapters == null ? (
          <p className="p-3 text-[11px] text-slate-400 flex items-center gap-1.5">
            <Loader2 className="w-3.5 h-3.5 animate-spin" /> 불러오는 중…
          </p>
        ) : error ? (
          <div className="p-3 text-[11px] text-red-600 dark:text-red-400 space-y-1.5">
            <p>{error}</p>
            <button onClick={onRetry} className="font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">다시 시도</button>
          </div>
        ) : filtered.length === 0 ? (
          <p className="p-3 text-[11px] text-slate-400">{q ? '검색 결과가 없습니다.' : '아직 회차가 없습니다.'}</p>
        ) : (
          filtered.map((c) => {
            const active = c.chapterId === activeId;
            return (
              <button
                key={c.chapterId}
                onClick={() => onSelect(c.chapterId)}
                className={`w-full text-left px-2.5 py-2 rounded-lg border transition-colors ${
                  active
                    ? 'bg-indigo-50 border-indigo-200 dark:bg-indigo-950/60 dark:border-indigo-900'
                    : 'border-transparent hover:bg-slate-50 dark:hover:bg-slate-850'
                }`}
              >
                <div className="flex items-center gap-1.5 min-w-0">
                  <span className={`text-[11px] font-bold shrink-0 ${active ? 'text-indigo-600 dark:text-indigo-400' : 'text-slate-400'}`}>
                    {c.chapterNo}화
                  </span>
                  <span className={`text-xs truncate ${active ? 'font-bold text-indigo-900 dark:text-indigo-100' : 'font-medium'}`}>{c.title}</span>
                </div>
                <div className="mt-0.5 flex items-center justify-between text-[10px] text-slate-400">
                  <span>{num(c.wordCount)}자</span>
                  <span>{shortDateTime(c.updatedAt)}</span>
                </div>
              </button>
            );
          })
        )}
      </div>

      <div className="p-2.5 border-t border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-850/60 text-[11px] text-slate-500 flex items-center justify-between shrink-0">
        <span>
          총 <strong className="text-slate-800 dark:text-slate-200">{chapters?.length ?? 0}화</strong>
        </span>
        <button
          onClick={onCreate}
          disabled={!canCreate || creating}
          className="text-indigo-600 dark:text-indigo-400 font-semibold hover:underline disabled:opacity-40"
        >
          + 새 회차
        </button>
      </div>
    </div>
  );
}
