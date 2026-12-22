import { useMemo, useState } from 'react';
import { Plus, Search, User } from 'lucide-react';
import type { CharacterSummary } from '../../api/characters';
import { dropIndicatorClass, placeId, stepId, useDragSort } from '../../lib/dnd';
import DragHandle from '../common/DragHandle';

interface Props {
  characters: CharacterSummary[];
  selectedId: number | null;
  creating: boolean;
  onSelect: (characterId: number) => void;
  onCreate: () => void;
  /** v4.5: 순서 변경 (전체 캐릭터 ID를 새 순서로) */
  onReorder: (characterIds: number[]) => void;
  /** 순서 저장 중이면 손잡이를 잠근다 */
  reorderBusy?: boolean;
}

/** 캐릭터 목록 사이드바 (이름 검색) */
export default function CharacterList({ characters, selectedId, creating, onSelect, onCreate, onReorder, reorderBusy = false }: Props) {
  const [query, setQuery] = useState('');
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return q ? characters.filter((c) => c.name.toLowerCase().includes(q)) : characters;
  }, [characters, query]);

  // 검색으로 일부만 보일 때는 순서를 바꾸지 않는다 (숨은 캐릭터와의 상대 위치가 모호해짐)
  const searching = query.trim() !== '';
  const ids = characters.map((c) => c.characterId);
  const dnd = useDragSort<number>({
    disabled: searching || reorderBusy,
    onDrop: (dragId, _from, t) => onReorder(placeId(ids, dragId, t.id, t.pos)),
  });
  const step = (id: number, delta: -1 | 1) => {
    const next = stepId(ids, id, delta);
    if (next) onReorder(next);
  };

  return (
    <aside className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card flex flex-col min-h-0">
      <div className="p-3 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between gap-2">
        <span className="text-xs font-bold">캐릭터 {characters.length}명</span>
        <button
          onClick={onCreate}
          className="p-1 rounded-md bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 hover:bg-indigo-100"
          title="새 캐릭터 추가"
          aria-label="새 캐릭터 추가"
        >
          <Plus className="w-4 h-4" />
        </button>
      </div>
      <div className="p-2.5 border-b border-slate-100 dark:border-slate-800 relative">
        <Search className="w-3.5 h-3.5 absolute left-5 top-1/2 -translate-y-1/2 text-slate-400" />
        <input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="이름 검색..."
          className="w-full pl-8 pr-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-400"
        />
      </div>
      <div className="flex-1 overflow-y-auto p-2 space-y-1 max-h-[60vh] lg:max-h-none" {...dnd.containerProps('chars')}>
        {creating && (
          <div className="px-3 py-2 rounded-lg text-xs font-semibold bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300">
            + 새 캐릭터 작성 중
          </div>
        )}
        {filtered.length === 0 && !creating && (
          <p className="px-3 py-6 text-center text-xs text-slate-400">
            {characters.length === 0 ? '등록된 캐릭터가 없습니다.' : '검색 결과가 없습니다.'}
          </p>
        )}
        {filtered.map((c, i) => {
          const active = !creating && c.characterId === selectedId;
          const meta = [c.age != null ? `${c.age}세` : null, c.height != null ? `${c.height}cm` : null]
            .filter(Boolean)
            .join(' · ');
          return (
            <div
              key={c.characterId}
              {...dnd.rowProps(c.characterId, 'chars')}
              className={`relative flex items-center rounded-lg transition-colors ${
                active
                  ? 'bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                  : 'hover:bg-slate-50 dark:hover:bg-slate-800'
              } ${dnd.isDragging(c.characterId) ? 'opacity-40' : ''} ${dropIndicatorClass(dnd.dropPos(c.characterId, 'chars'))}`}
            >
              {characters.length > 1 && (
                <DragHandle
                  label={`'${c.name}' 캐릭터 순서 이동`}
                  focusKey={`char-${c.characterId}`}
                  disabled={searching || reorderBusy}
                  disabledReason={searching ? '검색 중에는 순서를 바꿀 수 없습니다.' : undefined}
                  canPrev={i > 0}
                  canNext={i < filtered.length - 1}
                  onPrev={() => step(c.characterId, -1)}
                  onNext={() => step(c.characterId, 1)}
                  dragProps={dnd.handleProps(c.characterId, 'chars')}
                  className="ml-1"
                />
              )}
              <button
                onClick={() => onSelect(c.characterId)}
                className="flex-1 min-w-0 text-left px-2 py-2 flex items-center gap-2"
              >
                <User className="w-3.5 h-3.5 shrink-0 opacity-60" />
                <span className="min-w-0">
                  <span className="block text-xs font-semibold truncate">{c.name}</span>
                  {meta && <span className="block text-[10px] text-slate-400">{meta}</span>}
                </span>
              </button>
            </div>
          );
        })}
      </div>
    </aside>
  );
}
