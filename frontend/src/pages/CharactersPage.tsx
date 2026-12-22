import { useCallback, useEffect, useState } from 'react';
import { Settings2, Users } from 'lucide-react';
import { errorMessage } from '../api/client';
import {
  characterApi,
  templateApi,
  type CharacterDetail,
  type CharacterField,
  type CharacterSummary,
  type TemplateSummary,
} from '../api/characters';
import { useNovels } from '../auth/NovelContext';
import CharacterList from '../components/characters/CharacterList';
import CharacterSheet from '../components/characters/CharacterSheet';
import FieldEditor from '../components/characters/FieldEditor';
import TemplateLibrary from '../components/characters/TemplateLibrary';
import { StateBox } from '../components/dashboard/Card';
import { orderBy, sameOrder } from '../lib/dnd';

type Tab = 'sheet' | 'fields';

/** 캐릭터 시트 & 속성 양식 (설계서 5.8: 탭 1 캐릭터 목록 및 시트, 탭 2 캐릭터 속성 편집) */
export default function CharactersPage() {
  const { selected, loaded } = useNovels();
  const novelId = selected?.novelId ?? null;
  const [tab, setTab] = useState<Tab>('sheet');
  const [characters, setCharacters] = useState<CharacterSummary[]>([]);
  const [fields, setFields] = useState<CharacterField[]>([]);
  const [templates, setTemplates] = useState<TemplateSummary[]>([]);
  const [templatesLoading, setTemplatesLoading] = useState(true);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [creating, setCreating] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const reloadFields = useCallback(async () => {
    if (novelId == null) return;
    setFields(await characterApi.fields(novelId));
  }, [novelId]);

  const reloadTemplates = useCallback(async () => {
    setTemplatesLoading(true);
    try {
      setTemplates(await templateApi.list());
    } finally {
      setTemplatesLoading(false);
    }
  }, []);

  const load = useCallback(async () => {
    if (novelId == null) return;
    setLoading(true);
    setError(null);
    try {
      const [chars, fs] = await Promise.all([characterApi.list(novelId), characterApi.fields(novelId)]);
      setCharacters(chars);
      setFields(fs);
      setCreating(false);
      setSelectedId((prev) => (chars.some((c) => c.characterId === prev) ? prev : chars[0]?.characterId ?? null));
    } catch (err) {
      setError(errorMessage(err, '캐릭터 정보를 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, [novelId]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    reloadTemplates().catch(() => undefined);
  }, [reloadTemplates]);

  /** 캐릭터 저장 뒤 목록 반영 (값 입력 수가 바뀌므로 속성 목록도 갱신) */
  const onSaved = (d: CharacterDetail) => {
    const summary: CharacterSummary = {
      characterId: d.characterId,
      novelId: d.novelId,
      name: d.name,
      age: d.age,
      height: d.height,
      weight: d.weight,
    };
    setCharacters((list) =>
      list.some((c) => c.characterId === d.characterId)
        ? list.map((c) => (c.characterId === d.characterId ? summary : c))
        : [...list, summary],
    );
    setCreating(false);
    setSelectedId(d.characterId);
    reloadFields().catch(() => undefined);
  };

  /** v4.5: 캐릭터 순서 변경. 낙관적으로 반영하고 실패하면 되돌린다 */
  const [orderBusy, setOrderBusy] = useState(false);
  const [orderError, setOrderError] = useState<string | null>(null);
  const reorderCharacters = async (ids: number[]) => {
    if (novelId == null) return;
    const prev = characters;
    if (sameOrder(ids, prev.map((c) => c.characterId))) return;
    setCharacters(orderBy(prev, ids, (c) => c.characterId));
    setOrderError(null);
    setOrderBusy(true);
    try {
      setCharacters(await characterApi.reorderCharacters(novelId, ids));
    } catch (err) {
      setCharacters(prev);
      setOrderError(errorMessage(err, '캐릭터 순서를 바꾸지 못했습니다.'));
    } finally {
      setOrderBusy(false);
    }
  };

  const onDeleted = (characterId: number) => {
    const rest = characters.filter((c) => c.characterId !== characterId);
    setCharacters(rest);
    setSelectedId(rest[0]?.characterId ?? null);
    reloadFields().catch(() => undefined);
  };

  if (!loaded) return <StateBox loading />;
  if (!selected || novelId == null) {
    return (
      <div className="p-4 lg:p-7 max-w-3xl mx-auto py-20 text-center text-sm text-slate-500">
        먼저 '작품 · 회차 관리'에서 작품을 만들거나 사이드바에서 현재 작품을 선택해 주세요.
      </div>
    );
  }

  const tabBtn = (t: Tab, text: string, Icon: typeof Users) => (
    <button
      onClick={() => setTab(t)}
      className={`px-3.5 py-1.5 rounded-lg text-xs font-bold transition-all inline-flex items-center gap-1.5 ${
        tab === t
          ? 'bg-white dark:bg-slate-800 text-indigo-600 dark:text-indigo-400 shadow-xs'
          : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
      }`}
    >
      <Icon className="w-3.5 h-3.5" /> {text}
    </button>
  );

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-7xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          <h2 className="font-bold text-base flex items-center gap-1.5">
            <Users className="w-4 h-4 text-indigo-600" /> 캐릭터 시트 & 양식
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5 truncate">현재 작품: {selected.title}</p>
        </div>
        <div className="p-1 rounded-xl bg-slate-100 dark:bg-slate-850 flex gap-1">
          {tabBtn('sheet', '캐릭터 상세 시트', Users)}
          {tabBtn('fields', '캐릭터 속성 편집', Settings2)}
        </div>
      </div>

      {loading ? (
        <StateBox loading />
      ) : error ? (
        <StateBox error={error} onRetry={load} />
      ) : tab === 'sheet' ? (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-4 xl:col-span-3 lg:sticky lg:top-4">
            <CharacterList
              characters={characters}
              selectedId={selectedId}
              creating={creating}
              onSelect={(id) => {
                setCreating(false);
                setSelectedId(id);
              }}
              onCreate={() => setCreating(true)}
              onReorder={reorderCharacters}
              reorderBusy={orderBusy}
            />
            {orderError && <p className="mt-2 text-xs text-red-600 dark:text-red-400">{orderError}</p>}
          </div>
          <div className="lg:col-span-8 xl:col-span-9">
            {creating || selectedId != null ? (
              <CharacterSheet
                key={creating ? 'new' : selectedId}
                novelId={novelId}
                characterId={creating ? null : selectedId}
                fields={fields}
                onSaved={onSaved}
                onDeleted={onDeleted}
                onGoFields={() => setTab('fields')}
              />
            ) : (
              <div className="py-16 px-6 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 text-sm text-slate-500">
                왼쪽 목록에서 캐릭터를 선택하거나 + 버튼으로 새 캐릭터를 추가하세요.
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-7">
            <FieldEditor
              novelId={novelId}
              fields={fields}
              onFieldsChange={setFields}
              reloadFields={reloadFields}
              onTemplateSaved={() => reloadTemplates().catch(() => undefined)}
            />
          </div>
          <div className="lg:col-span-5">
            <TemplateLibrary
              novelId={novelId}
              novelTitle={selected.title}
              templates={templates}
              loading={templatesLoading}
              reloadTemplates={reloadTemplates}
              onApplied={setFields}
            />
          </div>
        </div>
      )}
    </div>
  );
}
