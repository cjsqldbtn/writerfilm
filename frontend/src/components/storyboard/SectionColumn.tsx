import { useState, type FormEvent } from 'react';
import { Check, ChevronLeft, ChevronRight, Pencil, Plus, Trash2, X } from 'lucide-react';
import type { StoryboardChapter, StoryboardItem } from '../../api/storyboard';
import ItemCard from './ItemCard';
import { iconBtn, TITLE_MAX_BYTES, utf8Length } from './storyboardUi';

interface Props {
  chapter: StoryboardChapter;
  /** 화면에 보일 항목 (필터 적용 후) */
  items: StoryboardItem[];
  filtered: boolean;
  busy: boolean;
  isFirst: boolean;
  isLast: boolean;
  onRename: (title: string) => Promise<boolean>;
  onDelete: () => void;
  onMoveLeft: () => void;
  onMoveRight: () => void;
  onAddItem: () => void;
  onToggleCheck: (item: StoryboardItem) => void;
  onMoveItem: (item: StoryboardItem, delta: -1 | 1) => void;
  onEditItem: (item: StoryboardItem) => void;
  onDeleteItem: (item: StoryboardItem) => void;
  onLinkItem: (item: StoryboardItem) => void;
}

/** 스토리보드 챕터(큰 구간) 한 열 */
export default function SectionColumn(props: Props) {
  const { chapter, items, filtered, busy, isFirst, isLast } = props;
  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState(chapter.title);
  const [error, setError] = useState<string | null>(null);
  const needsCheck = chapter.items.filter((i) => i.needsCheck).length;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmed = title.trim();
    if (!trimmed) return setError('챕터 제목을 입력해 주세요.');
    if (utf8Length(trimmed) > TITLE_MAX_BYTES) return setError('챕터 제목이 너무 깁니다. (한글 약 66자)');
    setError(null);
    if (await props.onRename(trimmed)) setEditing(false);
  };

  return (
    <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 flex flex-col gap-3 shadow-card min-w-0">
      <div className="pb-2 border-b border-slate-100 dark:border-slate-800">
        {editing ? (
          <form onSubmit={submit} className="flex items-center gap-1">
            <input
              autoFocus
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="flex-1 min-w-0 px-2 py-1 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40"
            />
            <button type="submit" disabled={busy} className={iconBtn} title="저장" aria-label="저장">
              <Check className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={() => {
                setEditing(false);
                setTitle(chapter.title);
                setError(null);
              }}
              className={iconBtn}
              title="취소"
              aria-label="취소"
            >
              <X className="w-4 h-4" />
            </button>
          </form>
        ) : (
          <div className="flex items-center justify-between gap-2">
            <h4 className="font-bold text-sm truncate" title={chapter.title}>
              <span className="text-slate-400 mr-1">{chapter.chapterOrder}.</span>
              {chapter.title}
            </h4>
            <div className="flex items-center gap-1 shrink-0">
              {needsCheck > 0 && (
                <span className="text-[10px] px-1.5 py-0.5 rounded-full bg-red-100 dark:bg-red-950 text-red-600 dark:text-red-400 font-bold">
                  확인 {needsCheck}
                </span>
              )}
              <span className="text-[11px] px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-500 font-semibold">
                {chapter.items.length}
              </span>
            </div>
          </div>
        )}
        {error && <p className="mt-1 text-[11px] text-red-600 dark:text-red-400">{error}</p>}
        {!editing && (
          <div className="mt-1.5 flex items-center justify-between">
            <div className="flex items-center">
              <button onClick={props.onMoveLeft} disabled={busy || isFirst} className={iconBtn} title="앞으로" aria-label="챕터 앞으로">
                <ChevronLeft className="w-3.5 h-3.5" />
              </button>
              <button onClick={props.onMoveRight} disabled={busy || isLast} className={iconBtn} title="뒤로" aria-label="챕터 뒤로">
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={() => {
                  setTitle(chapter.title);
                  setEditing(true);
                }}
                disabled={busy}
                className={iconBtn}
                title="챕터 이름 변경"
                aria-label="챕터 이름 변경"
              >
                <Pencil className="w-3.5 h-3.5" />
              </button>
              <button onClick={props.onDelete} disabled={busy} className={`${iconBtn} hover:text-red-600!`} title="챕터 삭제" aria-label="챕터 삭제">
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            </div>
            <button
              onClick={props.onAddItem}
              disabled={busy}
              className="inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[11px] font-semibold text-indigo-600 dark:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-950"
            >
              <Plus className="w-3.5 h-3.5" /> 항목
            </button>
          </div>
        )}
      </div>

      <div className="space-y-3">
        {items.length === 0 ? (
          <p className="text-xs text-slate-400 py-6 text-center">
            {filtered ? '확인 필요 항목이 없습니다.' : '항목이 없습니다.'}
          </p>
        ) : (
          items.map((item, idx) => (
            <ItemCard
              key={item.itemId}
              item={item}
              busy={busy}
              canMoveUp={!filtered && idx > 0}
              canMoveDown={!filtered && idx < items.length - 1}
              onToggleCheck={() => props.onToggleCheck(item)}
              onMoveUp={() => props.onMoveItem(item, -1)}
              onMoveDown={() => props.onMoveItem(item, 1)}
              onEdit={() => props.onEditItem(item)}
              onDelete={() => props.onDeleteItem(item)}
              onLink={() => props.onLinkItem(item)}
            />
          ))
        )}
      </div>
    </div>
  );
}
