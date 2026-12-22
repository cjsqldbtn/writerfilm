import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { AlertTriangle, ArrowRight, GitBranch, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  ITEM_TYPE_LABEL,
  RELATION_TYPE_LABEL,
  storyboardApi,
  type RelationEnd,
  type StoryboardChapter,
  type StoryboardRelation,
  type StoryboardRelationType,
} from '../../api/storyboard';
import { iconBtn, inputCls, RELATION_TYPES } from './storyboardUi';

interface Props {
  novelId: number;
  /** 필터 없이 불러온 전체 보드 (관계를 맺을 항목 선택용) */
  chapters: StoryboardChapter[];
  /** 보드 항목이 바뀌면 다시 불러오기 위한 키 */
  refreshKey: number;
}

/** 복선 관계 (설정 → 단서 → 회수). 관계 유형별로 묶어 목록으로 보여 준다 */
export default function RelationsPanel({ novelId, chapters, refreshKey }: Props) {
  const [relations, setRelations] = useState<StoryboardRelation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [sourceId, setSourceId] = useState('');
  const [targetId, setTargetId] = useState('');
  const [type, setType] = useState<StoryboardRelationType>('CLUE');

  const requestRef = useRef(0);
  const load = useCallback(async () => {
    const id = ++requestRef.current;
    setLoading(true);
    try {
      const list = await storyboardApi.relations(novelId);
      if (id === requestRef.current) {
        setRelations(list);
        setError(null);
      }
    } catch (err) {
      if (id === requestRef.current) setError(errorMessage(err, '복선 관계를 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [novelId]);

  useEffect(() => {
    load();
  }, [load, refreshKey]);

  const run = async (fn: () => Promise<void>, fallback: string) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
      await load();
    } catch (err) {
      setError(errorMessage(err, fallback));
    } finally {
      setBusy(false);
    }
  };

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!sourceId || !targetId) return setError('출발 항목과 대상 항목을 선택해 주세요.');
    if (sourceId === targetId) return setError('같은 항목끼리는 관계를 맺을 수 없습니다.');
    run(async () => {
      await storyboardApi.createRelation(novelId, {
        sourceItemId: Number(sourceId),
        targetItemId: Number(targetId),
        relationType: type,
      });
      setSourceId('');
      setTargetId('');
    }, '관계를 추가하지 못했습니다.');
  };

  const remove = (r: StoryboardRelation) => {
    if (!window.confirm(`'${r.source.title}' → '${r.target.title}' 관계를 삭제할까요?`)) return;
    run(() => storyboardApi.removeRelation(r.relationId).then(() => undefined), '관계를 삭제하지 못했습니다.');
  };

  const itemOptions = chapters.map((c) => (
    <optgroup key={c.storyboardChapterId} label={`${c.chapterOrder}. ${c.title}`}>
      {c.items.map((i) => (
        <option key={i.itemId} value={i.itemId}>
          [{ITEM_TYPE_LABEL[i.itemType] ?? i.itemType}] {i.title}
        </option>
      ))}
    </optgroup>
  ));
  const hasItems = chapters.some((c) => c.items.length > 0);

  return (
    <div className="space-y-5">
      <form
        onSubmit={submit}
        className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3"
      >
        <h4 className="font-bold text-sm flex items-center gap-1.5">
          <GitBranch className="w-4 h-4 text-indigo-600" /> 관계 추가
        </h4>
        {!hasItems ? (
          <p className="text-xs text-slate-400">먼저 보드에서 스토리 항목을 추가해 주세요.</p>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-[1fr_auto_1fr_auto] gap-2 items-end text-xs">
            <label className="block min-w-0">
              <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">출발 항목</span>
              <select value={sourceId} onChange={(e) => setSourceId(e.target.value)} className={inputCls}>
                <option value="">선택</option>
                {itemOptions}
              </select>
            </label>
            <label className="block">
              <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">관계</span>
              <select value={type} onChange={(e) => setType(e.target.value as StoryboardRelationType)} className={inputCls}>
                {RELATION_TYPES.map((t) => (
                  <option key={t} value={t}>
                    {RELATION_TYPE_LABEL[t]}
                  </option>
                ))}
              </select>
            </label>
            <label className="block min-w-0">
              <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">대상 항목</span>
              <select value={targetId} onChange={(e) => setTargetId(e.target.value)} className={inputCls}>
                <option value="">선택</option>
                {itemOptions}
              </select>
            </label>
            <button
              type="submit"
              disabled={busy}
              className="inline-flex items-center justify-center gap-1 px-3.5 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
            >
              <Plus className="w-3.5 h-3.5" /> 추가
            </button>
          </div>
        )}
        {error && (
          <p className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{error}</p>
        )}
      </form>

      {loading && relations.length === 0 ? (
        <p className="py-10 text-center text-sm text-slate-400">복선 관계를 불러오는 중…</p>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
          {RELATION_TYPES.map((t) => {
            const list = relations.filter((r) => r.relationType === t);
            return (
              <div
                key={t}
                className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card flex flex-col gap-3 min-w-0"
              >
                <div className="flex items-center justify-between pb-2 border-b border-slate-100 dark:border-slate-800">
                  <h4 className="font-bold text-sm">{RELATION_TYPE_LABEL[t]}</h4>
                  <span className="text-[11px] px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-500 font-semibold">
                    {list.length}
                  </span>
                </div>
                {list.length === 0 ? (
                  <p className="text-xs text-slate-400 py-4 text-center">관계가 없습니다.</p>
                ) : (
                  list.map((r) => (
                    <div
                      key={r.relationId}
                      className="p-2.5 rounded-xl border border-slate-200/80 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-850 flex items-center gap-2 text-xs"
                    >
                      <End end={r.source} />
                      <ArrowRight className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                      <End end={r.target} />
                      <button
                        onClick={() => remove(r)}
                        disabled={busy}
                        className={`${iconBtn} hover:text-red-600! ml-auto shrink-0`}
                        title="관계 삭제"
                        aria-label="관계 삭제"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))
                )}
              </div>
            );
          })}
        </div>
      )}
      {error && relations.length === 0 && !loading && (
        <button onClick={load} className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:underline">
          <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
        </button>
      )}
    </div>
  );
}

function End({ end }: { end: RelationEnd }) {
  return (
    <div className="min-w-0 flex-1">
      <p
        className={`font-semibold truncate flex items-center gap-1 ${end.needsCheck ? 'text-red-600 dark:text-red-400' : ''}`}
        title={end.title}
      >
        {end.needsCheck && <AlertTriangle className="w-3 h-3 shrink-0" />}
        <span className="truncate">{end.title}</span>
      </p>
      <p className="text-[10px] text-slate-400 truncate" title={end.storyboardChapterTitle}>
        {ITEM_TYPE_LABEL[end.itemType] ?? end.itemType} · {end.storyboardChapterTitle}
      </p>
    </div>
  );
}
