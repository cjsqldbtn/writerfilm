import { useMemo, useState } from 'react';
import { Plus, Search, User } from 'lucide-react';
import type { CharacterSummary } from '../../api/characters';

interface Props {
  characters: CharacterSummary[];
  selectedId: number | null;
  creating: boolean;
  onSelect: (characterId: number) => void;
  onCreate: () => void;
}

/** 캐릭터 목록 사이드바 (이름 검색) */
export default function CharacterList({ characters, selectedId, creating, onSelect, onCreate }: Props) {
  const [query, setQuery] = useState('');
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return q ? characters.filter((c) => c.name.toLowerCase().includes(q)) : characters;
  }, [characters, query]);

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
      <div className="flex-1 overflow-y-auto p-2 space-y-1 max-h-[60vh] lg:max-h-none">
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
        {filtered.map((c) => {
          const active = !creating && c.characterId === selectedId;
          const meta = [c.age != null ? `${c.age}세` : null, c.height != null ? `${c.height}cm` : null]
            .filter(Boolean)
            .join(' · ');
          return (
            <button
              key={c.characterId}
              onClick={() => onSelect(c.characterId)}
              className={`w-full text-left px-3 py-2 rounded-lg flex items-center gap-2 transition-colors ${
                active
                  ? 'bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                  : 'hover:bg-slate-50 dark:hover:bg-slate-800'
              }`}
            >
              <User className="w-3.5 h-3.5 shrink-0 opacity-60" />
              <span className="min-w-0">
                <span className="block text-xs font-semibold truncate">{c.name}</span>
                {meta && <span className="block text-[10px] text-slate-400">{meta}</span>}
              </span>
            </button>
          );
        })}
      </div>
    </aside>
  );
}
