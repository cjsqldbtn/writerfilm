import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { AlertTriangle, BookOpen, GitBranch, LayoutGrid, Plus, RefreshCw } from 'lucide-react';
import { errorMessage } from '../api/client';
import { chapterApi, type ChapterSummary } from '../api/chapters';
import { storyboardApi, type StoryboardBoard, type StoryboardChapter, type StoryboardItem } from '../api/storyboard';
import { orderBy, placeId, sameOrder, stepId, useDragSort, type DropTarget } from '../lib/dnd';
import { useNovels } from '../auth/NovelContext';
import ItemFormModal from '../components/storyboard/ItemFormModal';
import LinkChaptersModal from '../components/storyboard/LinkChaptersModal';
import RelationsPanel from '../components/storyboard/RelationsPanel';
import SectionColumn from '../components/storyboard/SectionColumn';
import { TITLE_MAX_BYTES, utf8Length } from '../components/storyboard/storyboardUi';

type Tab = 'board' | 'relations';

/** 회차별 스토리보드 & 복선 검수 (설계서 5.6). 사이드바의 '현재 작품' 기준 */
export default function StoryboardPage() {
  const { selected, loaded } = useNovels();
  const novelId = selected?.novelId ?? null;

  const [board, setBoard] = useState<StoryboardBoard | null>(null);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [needsCheckOnly, setNeedsCheckOnly] = useState(false);
  const [tab, setTab] = useState<Tab>('board');
  const [newChapterTitle, setNewChapterTitle] = useState('');
  /** undefined = 닫힘, null = 새 항목 */
  const [editingItem, setEditingItem] = useState<StoryboardItem | null | undefined>(undefined);
  const [newItemChapterId, setNewItemChapterId] = useState<number | null>(null);
  const [linkingItem, setLinkingItem] = useState<StoryboardItem | null>(null);
  const [manuscript, setManuscript] = useState<ChapterSummary[]>([]);
  const [manuscriptError, setManuscriptError] = useState<string | null>(null);
  /** 보드가 바뀔 때마다 증가 (관계 목록 재조회) */
  const [version, setVersion] = useState(0);

  // 에디터 '연결된 스토리보드 항목'에서 ?item=ID로 들어오면 그 항목으로 스크롤하고 잠시 강조한다
  const [searchParams, setSearchParams] = useSearchParams();
  const focusItemId = Number(searchParams.get('item')) || null;

  const requestRef = useRef(0);
  const load = useCallback(async () => {
    if (novelId == null) return;
    const id = ++requestRef.current;
    setLoading(true);
    try {
      // 필터는 화면에서 적용한다: 챕터별 개수와 순서 이동에 전체 항목이 필요하다
      const data = await storyboardApi.board(novelId);
      if (id === requestRef.current) {
        setBoard(data);
        setLoadError(null);
        setVersion((v) => v + 1);
      }
    } catch (err) {
      if (id === requestRef.current) setLoadError(errorMessage(err, '스토리보드를 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [novelId]);

  useEffect(() => {
    setBoard(null);
    setActionError(null);
    setLinkingItem(null);
    setEditingItem(undefined);
    load();
  }, [load]);

  // 연결 팝업에 쓸 원고 회차 목록
  useEffect(() => {
    if (novelId == null) return;
    let cancelled = false;
    setManuscript([]);
    setManuscriptError(null);
    chapterApi
      .list(novelId)
      .then((list) => !cancelled && setManuscript(list))
      .catch((err) => !cancelled && setManuscriptError(errorMessage(err, '원고 회차 목록을 불러오지 못했습니다.')));
    return () => {
      cancelled = true;
    };
  }, [novelId]);

  useEffect(() => {
    if (focusItemId == null || !board) return;
    const exists = board.chapters.some((c) => c.items.some((i) => i.itemId === focusItemId));
    if (exists) {
      setTab('board');
      setNeedsCheckOnly(false);
    }
    // 보드 탭이 그려진 뒤 스크롤
    const timer = window.setTimeout(() => {
      const el = document.getElementById(`sb-item-${focusItemId}`);
      if (el) {
        el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        el.classList.add('ring-2', 'ring-indigo-500', 'ring-offset-2');
        window.setTimeout(() => el.classList.remove('ring-2', 'ring-indigo-500', 'ring-offset-2'), 2500);
      }
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          next.delete('item');
          return next;
        },
        { replace: true },
      );
    }, 50);
    return () => window.clearTimeout(timer);
  }, [focusItemId, board, setSearchParams]);

  /** 공통 실행: 진행 중 잠금 + 오류 표시 + 성공 후 보드 재조회 */
  const run = async (fn: () => Promise<unknown>, fallback: string): Promise<boolean> => {
    setBusy(true);
    setActionError(null);
    try {
      await fn();
      await load();
      return true;
    } catch (err) {
      setActionError(errorMessage(err, fallback));
      await load();
      return false;
    } finally {
      setBusy(false);
    }
  };

  const addChapter = (e: FormEvent) => {
    e.preventDefault();
    if (novelId == null) return;
    const title = newChapterTitle.trim();
    if (!title) return setActionError('챕터 제목을 입력해 주세요.');
    if (utf8Length(title) > TITLE_MAX_BYTES) return setActionError('챕터 제목이 너무 깁니다. (한글 약 66자)');
    run(async () => {
      await storyboardApi.createChapter(novelId, title);
      setNewChapterTitle('');
    }, '챕터를 추가하지 못했습니다.');
  };

  const chapters = board?.chapters ?? [];

  /** 순서 변경: 화면에 먼저 반영(낙관적)하고, 실패하면 되돌린 뒤 서버 상태로 다시 맞춘다 */
  const reorderOptimistic = async (next: StoryboardChapter[], fn: () => Promise<unknown>, fallback: string) => {
    const prev = board;
    if (!prev) return;
    setBoard({ ...prev, chapters: next });
    setBusy(true);
    setActionError(null);
    try {
      await fn();
    } catch (err) {
      setBoard(prev);
      setActionError(errorMessage(err, fallback));
    } finally {
      await load();
      setBusy(false);
    }
  };

  const applyChapterOrder = (ids: number[]) => {
    if (novelId == null) return;
    if (sameOrder(ids, chapters.map((c) => c.storyboardChapterId))) return;
    const next = orderBy(chapters, ids, (c) => c.storyboardChapterId).map((c, i) => ({ ...c, chapterOrder: i + 1 }));
    reorderOptimistic(next, () => storyboardApi.reorderChapters(novelId, ids), '챕터 순서를 바꾸지 못했습니다.');
  };

  /** 항목을 targetChapterId의 itemIds 순서로 배치. 다른 챕터면 이동 API 후 순서 API를 호출한다 */
  const applyItemOrder = (itemId: number, fromChapterId: number, targetChapterId: number, itemIds: number[]) => {
    const from = chapters.find((c) => c.storyboardChapterId === fromChapterId);
    const target = chapters.find((c) => c.storyboardChapterId === targetChapterId);
    const item = from?.items.find((i) => i.itemId === itemId);
    if (!from || !target || !item) return;
    const sameChapter = fromChapterId === targetChapterId;
    if (sameChapter && sameOrder(itemIds, target.items.map((i) => i.itemId))) return;

    const moved: StoryboardItem = sameChapter
      ? item
      : {
          ...item,
          storyboardChapterId: target.storyboardChapterId,
          storyboardChapterTitle: target.title,
          storyboardChapterOrder: target.chapterOrder,
        };
    const pool = sameChapter ? target.items : [...target.items, moved];
    const next = chapters.map((c) => {
      if (c.storyboardChapterId === targetChapterId) return { ...c, items: orderBy(pool, itemIds, (i) => i.itemId) };
      if (c.storyboardChapterId === fromChapterId) return { ...c, items: c.items.filter((i) => i.itemId !== itemId) };
      return c;
    });

    reorderOptimistic(
      next,
      async () => {
        if (sameChapter) return storyboardApi.reorderItems(targetChapterId, itemIds);
        // 이동 API는 대상 챕터의 끝에 붙이므로, 원하는 위치가 끝이 아니면 순서를 다시 저장한다
        await storyboardApi.moveItem(itemId, targetChapterId);
        if (itemIds[itemIds.length - 1] !== itemId) await storyboardApi.reorderItems(targetChapterId, itemIds);
      },
      sameChapter ? '항목 순서를 바꾸지 못했습니다.' : '항목을 다른 챕터로 옮기지 못했습니다.',
    );
  };

  const moveChapter = (index: number, delta: -1 | 1) => {
    const chapter = chapters[index];
    if (!chapter) return;
    const ids = stepId(chapters.map((c) => c.storyboardChapterId), chapter.storyboardChapterId, delta);
    if (ids) applyChapterOrder(ids);
  };

  const moveItem = (item: StoryboardItem, delta: -1 | 1) => {
    const chapter = chapters.find((c) => c.storyboardChapterId === item.storyboardChapterId);
    if (!chapter) return;
    const ids = stepId(chapter.items.map((i) => i.itemId), item.itemId, delta);
    if (ids) applyItemOrder(item.itemId, chapter.storyboardChapterId, chapter.storyboardChapterId, ids);
  };

  const chapterDnd = useDragSort<number>({
    axis: 'x',
    disabled: busy,
    onDrop: (dragId, _from, t: DropTarget<number, string>) =>
      applyChapterOrder(placeId(chapters.map((c) => c.storyboardChapterId), dragId, t.id, t.pos)),
  });

  // 필터 중에는 일부 항목만 보이므로 항목 드래그를 막는다 (순서 API는 전체 목록이 필요)
  const itemDnd = useDragSort<number, number>({
    disabled: busy || needsCheckOnly,
    onDrop: (dragId, fromChapterId, t) => {
      const target = chapters.find((c) => c.storyboardChapterId === t.group);
      if (!target) return;
      const ids = placeId(target.items.map((i) => i.itemId), dragId, t.id, t.pos);
      applyItemOrder(dragId, fromChapterId, t.group, ids);
    },
  });

  const toggleCheck = (item: StoryboardItem) =>
    run(() => storyboardApi.setNeedsCheck(item.itemId, !item.needsCheck), '확인 필요 상태를 바꾸지 못했습니다.');

  const deleteItem = (item: StoryboardItem) => {
    if (!window.confirm(`'${item.title}' 항목을 삭제할까요?\n연결된 회차 정보와 복선 관계도 함께 삭제됩니다.`)) return;
    run(() => storyboardApi.removeItem(item.itemId), '항목을 삭제하지 못했습니다.');
  };

  const deleteChapter = (chapterIndex: number) => {
    const chapter = chapters[chapterIndex];
    const msg =
      `'${chapter.title}' 챕터를 삭제할까요?\n\n` +
      `소속 항목 ${chapter.items.length}개와 그 회차 연결·복선 관계가 함께 삭제됩니다. 원고는 삭제되지 않습니다.`;
    if (!window.confirm(msg)) return;
    run(() => storyboardApi.removeChapter(chapter.storyboardChapterId), '챕터를 삭제하지 못했습니다.');
  };

  if (!loaded) {
    return <div className="p-6 text-sm text-slate-400">불러오는 중…</div>;
  }
  if (!selected) {
    return (
      <div className="p-4 lg:p-7 max-w-3xl mx-auto">
        <div className="py-16 px-6 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700">
          <BookOpen className="w-8 h-8 mx-auto text-slate-300 dark:text-slate-600" />
          <p className="mt-3 text-sm font-semibold">선택된 작품이 없습니다.</p>
          <p className="mt-1 text-xs text-slate-500">작품을 만들거나 사이드바에서 작품을 선택하면 스토리보드를 관리할 수 있습니다.</p>
        </div>
      </div>
    );
  }

  const tabBtn = (t: Tab, label: string, Icon: typeof LayoutGrid) => (
    <button
      onClick={() => setTab(t)}
      className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold ${
        tab === t
          ? 'bg-indigo-600 text-white'
          : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
      }`}
    >
      <Icon className="w-3.5 h-3.5" /> {label}
    </button>
  );

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-7xl mx-auto">
      <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 flex flex-col lg:flex-row lg:items-center justify-between gap-3 shadow-card">
        <div className="min-w-0">
          <h3 className="font-bold text-base truncate">회차별 스토리보드 & 복선 검수 · {selected.title}</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            <strong className="text-red-600 dark:text-red-400">'확인 필요'</strong>를 체크하면 항목이 붉게 강조됩니다.
            회차 버튼을 누르면 해당 회차 에디터로 이동합니다.
          </p>
        </div>
        <div className="flex items-center gap-2 flex-wrap">
          {tabBtn('board', '보드', LayoutGrid)}
          {tabBtn('relations', '복선 관계', GitBranch)}
          {tab === 'board' && (
            <label className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border border-red-200 dark:border-red-900/60 bg-red-50/70 dark:bg-red-950/30 text-xs font-semibold text-red-700 dark:text-red-300 cursor-pointer select-none">
              <input
                type="checkbox"
                checked={needsCheckOnly}
                onChange={(e) => setNeedsCheckOnly(e.target.checked)}
                className="rounded accent-red-600"
              />
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>확인 필요 항목만 보기 ({board?.needsCheckCount ?? 0})</span>
            </label>
          )}
          {tab === 'board' && (
            <button
              onClick={() => {
                setNewItemChapterId(chapters[0]?.storyboardChapterId ?? null);
                setEditingItem(null);
              }}
              disabled={chapters.length === 0}
              title={chapters.length === 0 ? '먼저 챕터를 추가해 주세요.' : undefined}
              className="px-3.5 py-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold flex items-center gap-1.5 disabled:opacity-50"
            >
              <Plus className="w-4 h-4" /> 스토리 항목 추가
            </button>
          )}
        </div>
      </div>

      {tab === 'board' && needsCheckOnly && (
        <p className="-mt-2 text-[11px] text-slate-500 dark:text-slate-400">
          '확인 필요 항목만 보기'를 켠 동안에는 항목 순서를 바꿀 수 없습니다. (챕터 순서는 바꿀 수 있습니다)
        </p>
      )}

      {actionError && (
        <div className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 rounded-xl px-4 py-3 flex items-start justify-between gap-3">
          <span>{actionError}</span>
          <button onClick={() => setActionError(null)} className="shrink-0 font-semibold hover:underline">
            닫기
          </button>
        </div>
      )}

      {loading && !board ? (
        <div className="py-20 text-center text-sm text-slate-400">스토리보드를 불러오는 중…</div>
      ) : loadError && !board ? (
        <div className="py-16 text-center space-y-3">
          <p className="text-sm text-red-600 dark:text-red-400">{loadError}</p>
          <button onClick={load} className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:underline">
            <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
          </button>
        </div>
      ) : tab === 'relations' && novelId != null ? (
        <RelationsPanel novelId={novelId} chapters={chapters} refreshKey={version} />
      ) : (
        <>
          <form onSubmit={addChapter} className="flex items-center gap-2 max-w-md">
            <input
              value={newChapterTitle}
              onChange={(e) => setNewChapterTitle(e.target.value)}
              placeholder="새 챕터 제목 (예: 1챕터: 회귀와 입학)"
              className="flex-1 min-w-0 px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40"
            />
            <button
              type="submit"
              disabled={busy}
              className="inline-flex items-center gap-1 px-3 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
            >
              <Plus className="w-3.5 h-3.5" /> 챕터 추가
            </button>
          </form>

          {chapters.length === 0 ? (
            <div className="py-16 px-6 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 bg-white/50 dark:bg-slate-900/50">
              <LayoutGrid className="w-8 h-8 mx-auto text-slate-300 dark:text-slate-600" />
              <p className="mt-3 text-sm font-semibold">아직 스토리보드 챕터가 없습니다.</p>
              <p className="mt-1 text-xs text-slate-500">이야기의 큰 구간(챕터)을 만들고 사건·복선·회수 항목을 추가해 보세요.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5 items-start">
              {chapters.map((chapter, idx) => (
                <SectionColumn
                  key={chapter.storyboardChapterId}
                  chapter={chapter}
                  items={needsCheckOnly ? chapter.items.filter((i) => i.needsCheck) : chapter.items}
                  filtered={needsCheckOnly}
                  busy={busy}
                  isFirst={idx === 0}
                  isLast={idx === chapters.length - 1}
                  onRename={(title) =>
                    run(() => storyboardApi.renameChapter(chapter.storyboardChapterId, title), '챕터 이름을 바꾸지 못했습니다.')
                  }
                  onDelete={() => deleteChapter(idx)}
                  onMoveLeft={() => moveChapter(idx, -1)}
                  onMoveRight={() => moveChapter(idx, 1)}
                  chapterDnd={chapterDnd}
                  itemDnd={itemDnd}
                  onAddItem={() => {
                    setNewItemChapterId(chapter.storyboardChapterId);
                    setEditingItem(null);
                  }}
                  onToggleCheck={toggleCheck}
                  onMoveItem={moveItem}
                  onEditItem={(item) => setEditingItem(item)}
                  onDeleteItem={deleteItem}
                  onLinkItem={(item) => setLinkingItem(item)}
                />
              ))}
            </div>
          )}
        </>
      )}

      {editingItem !== undefined && (
        <ItemFormModal
          chapters={chapters}
          item={editingItem}
          defaultChapterId={newItemChapterId}
          onClose={() => setEditingItem(undefined)}
          onSaved={() => {
            setEditingItem(undefined);
            load();
          }}
        />
      )}

      {linkingItem && (
        <LinkChaptersModal
          item={linkingItem}
          chapters={manuscript}
          chaptersError={manuscriptError}
          onClose={(changed) => {
            setLinkingItem(null);
            if (changed) load();
          }}
        />
      )}
    </div>
  );
}
