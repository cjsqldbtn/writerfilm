import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Globe2, Link2, Plus, Search, X } from 'lucide-react';
import { errorMessage } from '../api/client';
import {
  DEFAULT_WORLD_CATEGORIES,
  worldApi,
  type WorldCategory,
  type WorldSettingDetail,
  type WorldSettingSummary,
} from '../api/world';
import { useNovels } from '../auth/NovelContext';
import { ErrorText, btnPrimary, card } from '../components/calendar/ui';
import { StateBox } from '../components/dashboard/Card';
import WorldSettingForm from '../components/world/WorldSettingForm';
import WorldSettingView from '../components/world/WorldSettingView';
import { categoryBadge } from '../components/world/worldUi';

type Mode = 'view' | 'edit' | 'new';

/** 세계관 시트 (설계서 5.9): 카테고리 필터, 키워드 검색, 설정 목록/상세, 세계관 간 연결 관계 */
export default function WorldPage() {
  const { selected, loaded } = useNovels();
  const novelId = selected?.novelId ?? null;
  const [categories, setCategories] = useState<WorldCategory[]>([]);
  const [category, setCategory] = useState<string | null>(null);
  const [keywordInput, setKeywordInput] = useState('');
  const [keyword, setKeyword] = useState('');
  const [list, setList] = useState<WorldSettingSummary[]>([]);
  /** 관계 대상 후보용 전체 목록 (필터 무관) */
  const [all, setAll] = useState<WorldSettingSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [detail, setDetail] = useState<WorldSettingDetail | null>(null);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [mode, setMode] = useState<Mode>('view');

  // 작품이 바뀌면 필터·선택 초기화
  useEffect(() => {
    setCategory(null);
    setKeyword('');
    setKeywordInput('');
    setSelectedId(null);
    setDetail(null);
    setMode('view');
  }, [novelId]);

  const loadMeta = useCallback(async () => {
    if (novelId == null) return;
    const [cats, everything] = await Promise.all([worldApi.categories(novelId), worldApi.list(novelId)]);
    setCategories(cats);
    setAll(everything);
  }, [novelId]);

  const loadList = useCallback(async () => {
    if (novelId == null) return;
    setLoading(true);
    setError(null);
    try {
      setList(await worldApi.list(novelId, { category, keyword }));
    } catch (err) {
      setError(errorMessage(err, '세계관 설정을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, [novelId, category, keyword]);

  useEffect(() => {
    loadList();
  }, [loadList]);

  useEffect(() => {
    loadMeta().catch(() => undefined);
  }, [loadMeta]);

  const loadDetail = useCallback(async (settingId: number) => {
    setDetailError(null);
    try {
      setDetail(await worldApi.get(settingId));
    } catch (err) {
      setDetail(null);
      setDetailError(errorMessage(err, '세계관 설정을 불러오지 못했습니다.'));
    }
  }, []);

  useEffect(() => {
    if (selectedId != null) loadDetail(selectedId);
  }, [selectedId, loadDetail]);

  const open = (settingId: number) => {
    setMode('view');
    setSelectedId(settingId);
  };

  const refreshAll = () => {
    loadList();
    loadMeta().catch(() => undefined);
  };

  const onSaved = (d: WorldSettingDetail) => {
    setDetail(d);
    setSelectedId(d.settingId);
    setMode('view');
    refreshAll();
  };

  const remove = async () => {
    if (!detail) return;
    const rel = detail.relations.length > 0 ? `\n연결 관계 ${detail.relations.length}개도 함께 삭제됩니다.` : '';
    if (!window.confirm(`'${detail.title}' 설정을 삭제할까요?${rel}`)) return;
    try {
      await worldApi.remove(detail.settingId);
      setDetail(null);
      setSelectedId(null);
      refreshAll();
    } catch (err) {
      setDetailError(errorMessage(err, '세계관 설정을 삭제하지 못했습니다.'));
    }
  };

  const search = (e: FormEvent) => {
    e.preventDefault();
    setKeyword(keywordInput.trim());
  };

  if (!loaded) return <StateBox loading />;
  if (!selected || novelId == null) {
    return (
      <div className="p-4 lg:p-7 max-w-3xl mx-auto py-20 text-center text-sm text-slate-500">
        먼저 '작품 · 회차 관리'에서 작품을 만들거나 사이드바에서 현재 작품을 선택해 주세요.
      </div>
    );
  }

  const countOf = (c: string) => categories.find((x) => x.category === c)?.count ?? 0;
  const chips = Array.from(new Set<string>([...DEFAULT_WORLD_CATEGORIES, ...categories.map((c) => c.category)]));
  const total = categories.reduce((s, c) => s + c.count, 0);
  const chip = (value: string | null, text: string, count: number) => (
    <button
      key={value ?? '__all'}
      onClick={() => setCategory(value)}
      className={`px-2.5 py-1 rounded-full text-[11px] font-semibold border transition-colors ${
        category === value
          ? 'bg-indigo-600 border-indigo-600 text-white'
          : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
      }`}
    >
      {text} <span className="opacity-70">{count}</span>
    </button>
  );

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-7xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          <h2 className="font-bold text-base flex items-center gap-1.5">
            <Globe2 className="w-4 h-4 text-indigo-600" /> 세계관 시트
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5 truncate">현재 작품: {selected.title}</p>
        </div>
        <button onClick={() => setMode('new')} className={btnPrimary}>
          <Plus className="w-3.5 h-3.5" /> 새 설정
        </button>
      </div>

      <div className={`${card} space-y-3`}>
        <div className="flex flex-wrap gap-1.5">
          {chip(null, '전체', total)}
          {chips.map((c) => chip(c, c, countOf(c)))}
        </div>
        <form onSubmit={search} className="relative">
          <Search className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            value={keywordInput}
            onChange={(e) => setKeywordInput(e.target.value)}
            placeholder="제목·본문 키워드 검색 (Enter)"
            className="w-full pl-8 pr-8 py-2 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-400"
          />
          {keyword && (
            <button
              type="button"
              onClick={() => {
                setKeyword('');
                setKeywordInput('');
              }}
              className="absolute right-2 top-1/2 -translate-y-1/2 p-1 rounded hover:bg-slate-200 dark:hover:bg-slate-700"
              aria-label="검색어 지우기"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </form>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
        <div className="lg:col-span-5 xl:col-span-4 space-y-2">
          {loading ? (
            <StateBox loading />
          ) : error ? (
            <StateBox error={error} onRetry={loadList} />
          ) : list.length === 0 ? (
            <div className="py-12 px-4 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 text-xs text-slate-500">
              {category || keyword ? '조건에 맞는 설정이 없습니다.' : '등록된 세계관 설정이 없습니다. 새 설정을 추가해 보세요.'}
            </div>
          ) : (
            list.map((s) => (
              <button
                key={s.settingId}
                onClick={() => open(s.settingId)}
                className={`w-full text-left p-3.5 rounded-xl border transition-colors ${
                  s.settingId === selectedId && mode !== 'new'
                    ? 'border-indigo-400 bg-indigo-50/60 dark:bg-indigo-950/40'
                    : 'border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 hover:border-indigo-300'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${categoryBadge(s.category)}`}>{s.category}</span>
                  {s.relationCount > 0 && (
                    <span className="text-[10px] text-slate-400 inline-flex items-center gap-0.5">
                      <Link2 className="w-3 h-3" /> {s.relationCount}
                    </span>
                  )}
                </div>
                <p className="font-bold text-sm mt-1.5 truncate">{s.title}</p>
                {s.contentPreview && <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 line-clamp-2">{s.contentPreview}</p>}
              </button>
            ))
          )}
        </div>

        <div className="lg:col-span-7 xl:col-span-8">
          {mode === 'new' ? (
            <WorldSettingForm
              key="new"
              novelId={novelId}
              setting={null}
              defaultCategory={category}
              usedCategories={categories.map((c) => c.category)}
              onCancel={() => setMode('view')}
              onSaved={onSaved}
            />
          ) : mode === 'edit' && detail ? (
            <WorldSettingForm
              key={`edit-${detail.settingId}`}
              novelId={novelId}
              setting={detail}
              usedCategories={categories.map((c) => c.category)}
              onCancel={() => setMode('view')}
              onSaved={onSaved}
            />
          ) : detailError ? (
            <ErrorText message={detailError} />
          ) : detail && selectedId != null ? (
            <WorldSettingView
              setting={detail}
              candidates={all}
              onEdit={() => setMode('edit')}
              onDelete={remove}
              onRelationsChanged={() => {
                loadDetail(detail.settingId);
                refreshAll();
              }}
              onOpen={open}
            />
          ) : (
            <div className="py-16 px-6 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 text-sm text-slate-500">
              왼쪽 목록에서 설정을 선택하면 본문과 연결 관계를 볼 수 있습니다.
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
