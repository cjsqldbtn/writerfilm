import type { ReactNode } from 'react';
import { CalendarClock, FileText, Pencil, Trash2 } from 'lucide-react';
import { NOVEL_STATUS_LABEL, type Novel } from '../../api/novels';
import { dday, num } from '../../lib/format';
import { STATUS_BADGE, daysUntil } from './novelUi';

interface Props {
  novel: Novel;
  active: boolean;
  onSelect: () => void;
  onEdit: () => void;
  onDelete: () => void;
  /** 순서 이동 손잡이 (v4.5). 카드 선택 클릭과 겹치지 않게 감싸서 표시한다 */
  handle?: ReactNode;
}

export default function NovelCard({ novel, active, onSelect, onEdit, onDelete, handle }: Props) {
  const rate = novel.progressRate;
  const left = novel.deadline ? daysUntil(novel.deadline) : null;
  const overdue = left != null && left < 0 && novel.status !== 'COMPLETED';

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={onSelect}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onSelect();
        }
      }}
      className={`group p-4 rounded-2xl bg-white dark:bg-slate-900 border shadow-card cursor-pointer transition-all focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500/50 ${
        active
          ? 'border-indigo-500 ring-1 ring-indigo-500/40 dark:border-indigo-500'
          : 'border-slate-200/80 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
      }`}
    >
      <div className="flex items-start justify-between gap-2">
        {handle && (
          // 손잡이 클릭·키 입력이 카드 선택으로 번지지 않도록 막는다
          <div className="-ml-1.5 shrink-0" onClick={(e) => e.stopPropagation()} onKeyDown={(e) => e.stopPropagation()}>
            {handle}
          </div>
        )}
        <div className="min-w-0 flex-1">
          <span className={`inline-block text-[10px] font-bold px-1.5 py-0.5 rounded ${STATUS_BADGE[novel.status]}`}>
            {NOVEL_STATUS_LABEL[novel.status] ?? novel.status}
          </span>
          <h3 className="mt-1.5 font-bold text-sm truncate" title={novel.title}>
            {novel.title}
          </h3>
        </div>
        <div className="flex gap-0.5 shrink-0">
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onEdit();
            }}
            className="p-1.5 rounded-lg text-slate-400 hover:text-indigo-600 hover:bg-slate-100 dark:hover:bg-slate-800"
            aria-label="작품 수정"
            title="수정"
          >
            <Pencil className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onDelete();
            }}
            className="p-1.5 rounded-lg text-slate-400 hover:text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40"
            aria-label="작품 삭제"
            title="삭제"
          >
            <Trash2 className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      <div className="mt-3 flex items-center gap-2">
        <div className="flex-1 h-1.5 bg-slate-100 dark:bg-slate-800 rounded-full overflow-hidden">
          <div
            className={`h-full rounded-full ${rate != null && rate >= 100 ? 'bg-emerald-500' : 'bg-indigo-600'}`}
            style={{ width: `${Math.min(rate ?? 0, 100)}%` }}
          />
        </div>
        <span className="text-[11px] font-bold text-indigo-600 dark:text-indigo-400 shrink-0">
          {rate == null ? '목표 없음' : `${rate}%`}
        </span>
      </div>
      <p className="mt-1.5 text-xs text-slate-500 dark:text-slate-400">
        <strong className="text-slate-800 dark:text-slate-200">{num(novel.currentWordCount)}</strong>
        {' / '}
        {novel.targetWordCount > 0 ? `${num(novel.targetWordCount)}자` : '목표 미설정'}
      </p>

      <div className="mt-3 pt-2.5 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-[11px] text-slate-500 dark:text-slate-400">
        <span className="inline-flex items-center gap-1">
          <CalendarClock className="w-3.5 h-3.5" />
          {novel.deadline ? (
            <>
              {novel.deadline}
              <strong className={`ml-1 ${overdue ? 'text-red-600 dark:text-red-400' : 'text-amber-600 dark:text-amber-400'}`}>
                {dday(left)}
              </strong>
            </>
          ) : (
            '마감일 없음'
          )}
        </span>
        <span className="inline-flex items-center gap-1">
          <FileText className="w-3.5 h-3.5" />
          {num(novel.chapterCount)}화
        </span>
      </div>
    </div>
  );
}
