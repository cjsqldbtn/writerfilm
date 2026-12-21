import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { BookOpen, FilePlus2, Loader2, PanelLeftOpen } from 'lucide-react';
import { chapterApi, type ChapterDetail, type ChapterSaveResult, type ChapterSummary } from '../api/chapters';
import { errorMessage, errorStatus } from '../api/client';
import { useNovels } from '../auth/NovelContext';
import { shortDateTime } from '../lib/format';
import ChapterSidebar from '../components/editor/ChapterSidebar';
import ChapterWorkspace, { type WorkspaceInitial } from '../components/editor/ChapterWorkspace';
import { draftStorage } from '../components/editor/draftStorage';
import { settleChapter } from '../components/editor/autosave';

/** 원고 저장 후 사이드바 진행률 갱신은 최대 이 간격으로만 */
const NOVEL_RELOAD_INTERVAL_MS = 15000;

type Loaded = { chapter: ChapterDetail; initial: WorkspaceInitial; key: number };

/** 서버 본문과 로컬 임시 원고를 비교해 복원 여부를 묻는다 */
function resolveInitial(chapter: ChapterDetail): WorkspaceInitial {
  const serverContent = chapter.content ?? '';
  const base: WorkspaceInitial = { content: serverContent, baseUpdatedAt: chapter.updatedAt, restored: false, serverContent };
  const draft = draftStorage.get(chapter.chapterId);
  if (!draft) return base;
  if (draft.content === serverContent) {
    draftStorage.remove(chapter.chapterId);
    return base;
  }
  const serverChanged = draft.baseUpdatedAt !== chapter.updatedAt;
  const msg =
    `'${chapter.title}' 회차에 서버에 저장되지 않은 임시 원고가 있습니다.\n` +
    `임시 저장: ${shortDateTime(draft.savedAt)} / 서버 원고: ${shortDateTime(chapter.updatedAt)}\n` +
    (serverChanged
      ? '\n주의: 임시 원고 이후 서버 원고도 바뀌었습니다. 복원하면 저장할 때 충돌 확인 창이 표시됩니다.\n'
      : '') +
    '\n임시 원고를 복원할까요? (취소하면 임시 원고를 삭제하고 서버 원고를 엽니다)';
  if (window.confirm(msg)) {
    return { content: draft.content, baseUpdatedAt: draft.baseUpdatedAt, restored: true, serverContent };
  }
  draftStorage.remove(chapter.chapterId);
  return base;
}

const isDesktop = () => typeof window !== 'undefined' && window.matchMedia('(min-width: 1024px)').matches;

export default function EditorPage() {
  const { chapterId: param } = useParams();
  const chapterId = param != null && /^\d+$/.test(param) ? Number(param) : null;
  const navigate = useNavigate();
  const { novels, selected, select, reload, loaded: novelsLoaded, error: novelsError } = useNovels();
  const novelId = selected?.novelId ?? null;

  const [listOpen, setListOpen] = useState(isDesktop);
  const [chapters, setChapters] = useState<{ novelId: number; items: ChapterSummary[] } | null>(null);
  const [listLoading, setListLoading] = useState(false);
  const [listError, setListError] = useState<string | null>(null);
  const [listToken, setListToken] = useState(0);
  const [creating, setCreating] = useState(false);

  const [loaded, setLoaded] = useState<Loaded | null>(null);
  const [loadError, setLoadError] = useState<{ message: string; notFound: boolean } | null>(null);
  const [loadToken, setLoadToken] = useState(0);
  const loadedRef = useRef<Loaded | null>(null);
  loadedRef.current = loaded;

  // ---- 회차 목록 (현재 작품) ----
  useEffect(() => {
    if (novelId == null) {
      setChapters(null);
      return;
    }
    let cancelled = false;
    setListLoading(true);
    setListError(null);
    chapterApi
      .list(novelId)
      .then((items) => {
        if (!cancelled) setChapters({ novelId, items });
      })
      .catch((err) => {
        if (!cancelled) setListError(errorMessage(err, '회차 목록을 불러오지 못했습니다.'));
      })
      .finally(() => {
        if (!cancelled) setListLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [novelId, listToken]);

  const items = chapters && chapters.novelId === novelId ? chapters.items : null;

  // ---- 회차 본문 ----
  useEffect(() => {
    if (chapterId == null) {
      setLoaded(null);
      setLoadError(param != null ? { message: '잘못된 회차 주소입니다.', notFound: true } : null);
      return;
    }
    let cancelled = false;
    // 이전에 연 화면(다른 회차였다 돌아온 경우의 오래된 본문 포함)을 다시 쓰지 않도록 비운다
    setLoaded(null);
    setLoadError(null);
    // 이 회차를 떠나며 분리된 자동 저장 세션이 아직 저장 중이면 끝난 뒤 조회한다 (오래된 본문·기준 토큰으로 열지 않도록)
    settleChapter(chapterId)
      .then(() => {
        if (cancelled) throw new Error('cancelled');
        return chapterApi.get(chapterId);
      })
      .then((chapter) => {
        if (cancelled) return;
        const initial = resolveInitial(chapter);
        setLoaded((prev) => ({ chapter, initial, key: (prev?.key ?? 0) + 1 }));
        // 다른 작품의 회차를 열었으면 사이드바의 현재 작품도 맞춘다
        select(chapter.novelId);
      })
      .catch((err) => {
        if (cancelled) return;
        setLoaded(null);
        const status = errorStatus(err);
        setLoadError({
          message: errorMessage(err, '회차를 불러오지 못했습니다.'),
          notFound: status === 404 || status === 403,
        });
      });
    return () => {
      cancelled = true;
    };
  }, [chapterId, param, loadToken, select]);

  // 회차 주소 없이 들어오면 현재 작품에서 가장 최근에 수정한 회차를 연다
  useEffect(() => {
    if (chapterId != null || param != null || !items || items.length === 0) return;
    const recent = items.reduce((a, b) => (b.updatedAt > a.updatedAt ? b : a));
    navigate(`/editor/${recent.chapterId}`, { replace: true });
  }, [chapterId, param, items, navigate]);

  // 사이드바에서 작품을 바꾸면 그 작품의 회차로 이동
  useEffect(() => {
    const cur = loadedRef.current;
    if (novelId != null && cur && cur.chapter.novelId !== novelId) {
      navigate('/editor');
    }
  }, [novelId, navigate]);

  // ---- 저장 결과 반영 ----
  const lastReloadRef = useRef(0);
  const reloadTimerRef = useRef<number | undefined>(undefined);
  const scheduleNovelReload = useCallback(() => {
    const run = () => {
      reloadTimerRef.current = undefined;
      lastReloadRef.current = Date.now();
      reload().catch(() => undefined);
    };
    const since = Date.now() - lastReloadRef.current;
    if (since >= NOVEL_RELOAD_INTERVAL_MS) run();
    else if (reloadTimerRef.current === undefined) {
      reloadTimerRef.current = window.setTimeout(run, NOVEL_RELOAD_INTERVAL_MS - since);
    }
  }, [reload]);

  // 화면을 떠날 때 대기 중인 진행률 갱신은 바로 실행 (컨텍스트는 계속 살아 있음)
  useEffect(
    () => () => {
      if (reloadTimerRef.current !== undefined) {
        window.clearTimeout(reloadTimerRef.current);
        reloadTimerRef.current = undefined;
        reload().catch(() => undefined);
      }
    },
    [reload],
  );

  const handleSaved = useCallback(
    (result: ChapterSaveResult) => {
      setChapters((prev) =>
        prev && {
          ...prev,
          items: prev.items.map((c) =>
            c.chapterId === result.chapterId ? { ...c, wordCount: result.wordCount, updatedAt: result.updatedAt } : c,
          ),
        },
      );
      scheduleNovelReload();
    },
    [scheduleNovelReload],
  );

  const handleRenamed = useCallback((summary: ChapterSummary) => {
    setChapters((prev) =>
      prev && { ...prev, items: prev.items.map((c) => (c.chapterId === summary.chapterId ? { ...c, title: summary.title } : c)) },
    );
  }, []);

  const handleReloadFromServer = useCallback(() => {
    if (loadedRef.current) draftStorage.remove(loadedRef.current.chapter.chapterId);
    setLoadToken((t) => t + 1);
  }, []);

  const openChapter = (id: number) => {
    if (!isDesktop()) setListOpen(false);
    if (id !== chapterId) navigate(`/editor/${id}`);
  };

  const createChapter = async () => {
    if (novelId == null || creating) return;
    const nextNo = (items ?? []).reduce((m, c) => Math.max(m, c.chapterNo), 0) + 1;
    setCreating(true);
    try {
      const created = await chapterApi.create(novelId, { title: `${nextNo}화` });
      setChapters((prev) =>
        prev && prev.novelId === novelId ? { ...prev, items: [...prev.items, created] } : prev,
      );
      reload().catch(() => undefined);
      if (!isDesktop()) setListOpen(false);
      navigate(`/editor/${created.chapterId}`);
    } catch (err) {
      window.alert(errorMessage(err, '회차를 만들지 못했습니다.'));
    } finally {
      setCreating(false);
    }
  };

  // ---- 화면 ----
  if (novels.length === 0 && !loaded && (!novelsLoaded || novelsError)) {
    // 작품 목록을 아직 불러오는 중이거나 불러오지 못했으면 '작품 없음'으로 보지 않는다
    return (
      <div className="h-full flex items-center justify-center p-6">
        <div className="text-center space-y-3">
          {novelsError && novelsLoaded ? (
            <>
              <p className="text-sm font-semibold text-red-600 dark:text-red-400">{novelsError}</p>
              <button
                onClick={() => reload().catch(() => undefined)}
                className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
              >
                다시 시도
              </button>
            </>
          ) : (
            <p className="text-xs text-slate-400 flex items-center gap-1.5">
              <Loader2 className="w-4 h-4 animate-spin" /> 작품 목록을 불러오는 중…
            </p>
          )}
        </div>
      </div>
    );
  }

  if (novels.length === 0 && !loaded) {
    return (
      <div className="h-full flex items-center justify-center p-6">
        <div className="text-center space-y-3">
          <BookOpen className="w-10 h-10 mx-auto text-slate-300 dark:text-slate-600" />
          <p className="text-sm font-semibold">집필할 작품이 없습니다.</p>
          <p className="text-xs text-slate-500">작품을 먼저 만든 뒤 회차를 추가해 집필을 시작하세요.</p>
          <Link to="/novels" className="inline-block px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold">
            작품 관리로 이동
          </Link>
        </div>
      </div>
    );
  }

  const activeLoaded = loaded && loaded.chapter.chapterId === chapterId ? loaded : null;
  const novelTitle = activeLoaded ? (novels.find((n) => n.novelId === activeLoaded.chapter.novelId)?.title ?? null) : null;

  let main;
  if (activeLoaded) {
    main = (
      <ChapterWorkspace
        key={activeLoaded.key}
        chapter={activeLoaded.chapter}
        novelTitle={novelTitle}
        initial={activeLoaded.initial}
        listOpen={listOpen}
        onOpenList={() => setListOpen(true)}
        onSaved={handleSaved}
        onRenamed={handleRenamed}
        onReloadFromServer={handleReloadFromServer}
      />
    );
  } else {
    let body;
    if (loadError) {
      body = (
        <>
          <p className="text-sm font-semibold text-red-600 dark:text-red-400">{loadError.message}</p>
          {loadError.notFound ? (
            <button onClick={() => navigate('/editor')} className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
              최근 회차 열기
            </button>
          ) : (
            <button onClick={() => setLoadToken((t) => t + 1)} className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
              다시 시도
            </button>
          )}
        </>
      );
    } else if (chapterId != null || listLoading || (items == null && !listError)) {
      body = (
        <p className="text-xs text-slate-400 flex items-center gap-1.5">
          <Loader2 className="w-4 h-4 animate-spin" /> 원고를 불러오는 중…
        </p>
      );
    } else {
      body = (
        <>
          <FilePlus2 className="w-10 h-10 text-slate-300 dark:text-slate-600" />
          <p className="text-sm font-semibold">{selected ? `'${selected.title}'에 아직 회차가 없습니다.` : '작품을 선택하세요.'}</p>
          <button
            onClick={() => void createChapter()}
            disabled={creating || novelId == null}
            className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold disabled:opacity-50"
          >
            + 첫 회차 만들기
          </button>
        </>
      );
    }
    main = (
      <div className="flex-1 flex flex-col min-w-0 bg-[#F8FAFC] dark:bg-slate-950">
        {!listOpen && (
          <div className="px-3 py-2 bg-white dark:bg-slate-900 border-b border-slate-200/80 dark:border-slate-800">
            <button
              onClick={() => setListOpen(true)}
              className="px-2.5 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-xs font-semibold flex items-center gap-1.5"
            >
              <PanelLeftOpen className="w-3.5 h-3.5 text-indigo-600" /> 회차 목록
            </button>
          </div>
        )}
        <div className="flex-1 flex flex-col items-center justify-center gap-3 p-6 text-center">{body}</div>
      </div>
    );
  }

  return (
    <div className="relative h-full flex min-h-0 overflow-hidden">
      {listOpen && (
        <>
          {/* 태블릿·모바일: 오버레이 드로어 */}
          <div className="fixed inset-0 bg-black/30 z-20 lg:hidden" onClick={() => setListOpen(false)} />
          <aside className="absolute lg:static z-30 inset-y-0 left-0 w-64 max-w-[85vw] shrink-0 border-r border-slate-200/80 dark:border-slate-800 shadow-xl lg:shadow-none">
            <ChapterSidebar
              chapters={items}
              loading={listLoading}
              error={listError}
              activeId={chapterId}
              creating={creating}
              canCreate={novelId != null}
              onSelect={openChapter}
              onCreate={() => void createChapter()}
              onRetry={() => setListToken((t) => t + 1)}
              onClose={() => setListOpen(false)}
            />
          </aside>
        </>
      )}
      {main}
    </div>
  );
}
