import { useCallback, useEffect, useRef, useState } from 'react';
import { EditorContent, getHTMLFromFragment, useEditor } from '@tiptap/react';
import StarterKit from '@tiptap/starter-kit';
import { AlertTriangle, ClipboardList, Download, Focus, History, PanelLeftOpen, Save, Smartphone } from 'lucide-react';
import { chapterApi, type ChapterDetail, type ChapterSaveResult, type ChapterSummary } from '../../api/chapters';
import { errorMessage } from '../../api/client';
import { versionApi, versionErrorText, type VersionSummary } from '../../api/versions';
import { editorTextStyle, useEditorSettings } from '../../lib/editorSettings';
import { num, shortDateTime } from '../../lib/format';
import ExportModal from '../export/ExportModal';
import MobilePreviewPanel from '../preview/MobilePreviewPanel';
import EditorToolbar from './EditorToolbar';
import { FocusMode, focusModeStorage, setFocusMode } from './focusMode';
import SaveStatusBadge from './SaveStatusBadge';
import { countChars } from './textCount';
import StoryboardLinksPanel from './StoryboardLinksPanel';
import { useAutosave } from './useAutosave';
import VersionPanel from './VersionPanel';

export interface WorkspaceInitial {
  /** 에디터에 넣을 HTML (서버 본문 또는 복원한 임시 원고) */
  content: string;
  baseUpdatedAt: string;
  restored: boolean;
  /** 서버 저장본 (복원 시 비교용) */
  serverContent: string;
}

interface Props {
  chapter: ChapterDetail;
  novelTitle: string | null;
  initial: WorkspaceInitial;
  listOpen: boolean;
  onOpenList: () => void;
  onSaved: (result: ChapterSaveResult) => void;
  onRenamed: (summary: ChapterSummary) => void;
  /** 충돌 해결 (a): 서버 버전 다시 불러오기 */
  onReloadFromServer: () => void;
}

/**
 * 한 회차의 집필 화면 (설계서 5.2, 6.1). 회차마다 key로 새로 만들어 에디터 실행 취소 기록이 섞이지 않게 한다.
 */
export default function ChapterWorkspace({
  chapter, novelTitle, initial, listOpen, onOpenList, onSaved, onRenamed, onReloadFromServer,
}: Props) {
  const [counts, setCounts] = useState(() => ({ withSpaces: chapter.wordCount, withoutSpaces: null as number | null }));
  const [isEmpty, setIsEmpty] = useState(false);
  const rafRef = useRef<number | undefined>(undefined);
  /** 집중 모드 (설계서 5.12). 마지막 선택을 이 기기에 기억한다 */
  const [focusOn, setFocusOn] = useState(focusModeStorage.get);
  /** 오른쪽 보조 패널: 한 번에 하나만 연다 (버전 기록은 전체 화면 패널이라 별도) */
  const [sidePanel, setSidePanel] = useState<'storyboard' | 'preview' | null>(null);
  /** 환경 설정 > 에디터 설정 (글꼴·글자 크기·줄 간격·본문 폭). 계정 화면에서 바꾸면 바로 반영된다 */
  const { settings: editorSettings } = useEditorSettings();

  const editor = useEditor({
    extensions: [
      StarterKit.configure({ link: { openOnClick: false } }),
      FocusMode.configure({ initial: focusOn }),
    ],
    content: initial.content,
    editorProps: {
      attributes: {
        // 글꼴·크기·줄 간격은 본문 영역(editorTextStyle)에서 상속한다
        class: 'tiptap focus:outline-none',
        spellcheck: 'false',
        'aria-label': '원고 본문',
      },
    },
  });

  // 실시간 글자 수 (프레임당 한 번만 계산)
  const recount = useCallback(() => {
    if (!editor) return;
    if (rafRef.current !== undefined) cancelAnimationFrame(rafRef.current);
    rafRef.current = requestAnimationFrame(() => {
      rafRef.current = undefined;
      if (editor.isDestroyed) return;
      setCounts(countChars(editor.getText({ blockSeparator: '\n' })));
      setIsEmpty(editor.isEmpty);
    });
  }, [editor]);

  useEffect(() => {
    if (!editor) return;
    // 공백 제외 수와 빈 문서 여부는 처음에 계산. 공백 포함 수는 복원 원고일 때만 로컬 값으로.
    const c = countChars(editor.getText({ blockSeparator: '\n' }));
    setCounts(initial.restored ? c : { withSpaces: chapter.wordCount, withoutSpaces: c.withoutSpaces });
    setIsEmpty(editor.isEmpty);
    editor.on('update', recount);
    return () => {
      editor.off('update', recount);
      if (rafRef.current !== undefined) cancelAnimationFrame(rafRef.current);
    };
  }, [editor, recount, initial.restored, chapter.wordCount]);

  const handleSaved = useCallback(
    (result: ChapterSaveResult, upToDate: boolean) => {
      // 저장 후에는 서버 기준 글자 수로 교체 (저장 중 추가 입력이 있었다면 로컬 값을 유지)
      if (upToDate) setCounts((prev) => ({ ...prev, withSpaces: result.wordCount }));
      onSaved(result);
    },
    [onSaved],
  );

  const { status, message, conflict, saveNow, overwrite, discard, syncNow } = useAutosave({
    editor,
    chapterId: chapter.chapterId,
    baseUpdatedAt: initial.baseUpdatedAt,
    savedContent: initial.restored ? initial.serverContent : null,
    restored: initial.restored,
    onSaved: handleSaved,
  });

  const [exportOpen, setExportOpen] = useState(false);

  // ---- 원고 버전 (설계서 5.5) ----
  const [versionsOpen, setVersionsOpen] = useState(false);
  const [versionRefresh, setVersionRefresh] = useState(0);
  const [versionNotice, setVersionNotice] = useState<{ kind: 'ok' | 'error'; text: string } | null>(null);
  const versionBusyRef = useRef(false);

  const getCurrentContent = useCallback(
    () => (editor && !editor.isDestroyed ? getHTMLFromFragment(editor.state.doc.content, editor.schema) : ''),
    [editor],
  );

  /** 남은 변경을 먼저 저장한 뒤, 서버에 저장된 현재 원고(= 화면 원고)를 수동 버전으로 남긴다 */
  const createManualVersion = useCallback(
    async (memo: string | null): Promise<VersionSummary> => {
      const sync = await syncNow();
      if ('error' in sync) throw new Error(sync.error);
      return versionApi.create(chapter.chapterId, { memo, baseUpdatedAt: sync.base });
    },
    [syncNow, chapter.chapterId],
  );

  /**
   * 복원: 입력을 잠그고 남은 변경을 저장한 뒤 그 수정 토큰으로 복원한다. 성공하면 이 화면의 자동 저장 세션을 끝내고
   * 서버 원고(복원된 본문과 새 토큰)로 에디터를 다시 연다. 실패하면 입력 잠금을 푼다.
   */
  const restoreVersion = useCallback(
    async (version: VersionSummary) => {
      if (!editor) throw new Error('에디터가 아직 준비되지 않았습니다.');
      editor.setEditable(false);
      try {
        const sync = await syncNow();
        if ('error' in sync) throw new Error(sync.error);
        const result = await versionApi.restore(version.versionId, sync.base);
        discard();
        onSaved({ chapterId: result.chapterId, wordCount: result.wordCount, updatedAt: result.updatedAt });
        onReloadFromServer();
      } catch (err) {
        if (!editor.isDestroyed) editor.setEditable(true);
        throw err;
      }
    },
    [editor, syncNow, discard, onSaved, onReloadFromServer],
  );

  /** Ctrl+Shift+S: 메모 없이 수동 버전 저장 */
  const quickVersion = useCallback(async () => {
    if (versionBusyRef.current) return;
    versionBusyRef.current = true;
    try {
      await createManualVersion(null);
      setVersionRefresh((k) => k + 1);
      setVersionNotice({ kind: 'ok', text: '현재 원고를 버전으로 저장했습니다.' });
    } catch (err) {
      setVersionNotice({ kind: 'error', text: versionErrorText(err, '버전을 저장하지 못했습니다.') });
    } finally {
      versionBusyRef.current = false;
    }
  }, [createManualVersion]);

  useEffect(() => {
    if (!versionNotice) return;
    const t = window.setTimeout(() => setVersionNotice(null), 4000);
    return () => window.clearTimeout(t);
  }, [versionNotice]);

  // Ctrl+S / Cmd+S: 즉시 저장, Ctrl+Shift+S: 수동 버전 저장
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        if (e.shiftKey) void quickVersion();
        else saveNow();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [saveNow, quickVersion]);

  // ---- 집중 모드 ----
  const toggleFocus = useCallback(
    (on: boolean) => {
      setFocusOn(on);
      focusModeStorage.set(on);
      if (editor) {
        setFocusMode(editor, on);
        if (on) editor.commands.focus();
      }
    },
    [editor],
  );

  // ESC: 일반 모드로 복귀 (버전 기록 창이 열려 있으면 그 창이 먼저 처리한다)
  useEffect(() => {
    if (!focusOn || versionsOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !e.defaultPrevented && !e.isComposing) toggleFocus(false);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [focusOn, versionsOpen, toggleFocus]);

  const togglePanel = (panel: 'storyboard' | 'preview') => setSidePanel((cur) => (cur === panel ? null : panel));

  const reloadServer = () => {
    if (!window.confirm('이 기기에서 저장하지 못한 변경 내용을 버리고 서버 버전을 불러올까요?')) return;
    discard();
    onReloadFromServer();
  };

  const overwriteServer = () => {
    if (!window.confirm('다른 곳에서 저장한 서버 버전을 지금 이 화면의 원고로 덮어씁니다. 계속할까요?')) return;
    overwrite();
  };

  return (
    <div className="flex-1 flex flex-col min-w-0 min-h-0 bg-[#F8FAFC] dark:bg-slate-950">
      {/* 툴바 */}
      <div className="px-3 sm:px-4 py-2 bg-white dark:bg-slate-900 border-b border-slate-200/80 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2 shrink-0">
        <div className="flex items-center gap-2 flex-wrap min-w-0">
          {!listOpen && (
            <button
              onClick={onOpenList}
              className="px-2.5 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 hover:bg-slate-100 dark:hover:bg-slate-700 text-xs font-semibold flex items-center gap-1.5"
              title="회차 목록 열기"
            >
              <PanelLeftOpen className="w-3.5 h-3.5 text-indigo-600" />
              <span className="hidden sm:inline">회차 목록</span>
            </button>
          )}
          {editor && <EditorToolbar editor={editor} />}
        </div>
        <div className="flex items-center gap-2 ml-auto">
          <span className="text-[11px] text-slate-500 dark:text-slate-400 whitespace-nowrap" title="공백 포함, 줄바꿈 제외">
            <strong className="text-slate-800 dark:text-slate-200">{num(counts.withSpaces)}</strong>자
          </span>
          <SaveStatusBadge status={status} message={message} />
          <button
            onClick={saveNow}
            disabled={status === 'saved' || status === 'saving' || status === 'conflict'}
            className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
            title="지금 저장 (Ctrl+S)"
            aria-label="지금 저장"
          >
            <Save className="w-3.5 h-3.5" />
          </button>
          <button
            onClick={() => toggleFocus(!focusOn)}
            aria-pressed={focusOn}
            className={`px-2 py-1.5 rounded-lg border text-xs font-semibold flex items-center gap-1 ${
              focusOn
                ? 'border-indigo-300 dark:border-indigo-800 bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                : 'border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800'
            }`}
            title="집중 모드 (ESC로 해제)"
            aria-label="집중 모드"
          >
            <Focus className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">집중</span>
          </button>
          <button
            onClick={() => togglePanel('storyboard')}
            aria-pressed={sidePanel === 'storyboard'}
            className={`px-2 py-1.5 rounded-lg border text-xs font-semibold flex items-center gap-1 ${
              sidePanel === 'storyboard'
                ? 'border-indigo-300 dark:border-indigo-800 bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                : 'border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800'
            }`}
            title="연결된 스토리보드 항목"
            aria-label="연결된 스토리보드 항목"
          >
            <ClipboardList className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">스토리보드</span>
          </button>
          <button
            onClick={() => togglePanel('preview')}
            aria-pressed={sidePanel === 'preview'}
            className={`px-2 py-1.5 rounded-lg border text-xs font-semibold flex items-center gap-1 ${
              sidePanel === 'preview'
                ? 'border-indigo-300 dark:border-indigo-800 bg-indigo-50 dark:bg-indigo-950 text-indigo-700 dark:text-indigo-300'
                : 'border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800'
            }`}
            title="모바일 미리보기"
            aria-label="모바일 미리보기"
          >
            <Smartphone className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">미리보기</span>
          </button>
          <button
            onClick={() => {
              // 내보내기는 서버에 저장된 원고 기준이므로 남은 변경을 먼저 저장한다
              saveNow();
              setExportOpen(true);
            }}
            className="px-2 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 text-xs font-semibold flex items-center gap-1"
            title="원고 내보내기 (TXT)"
            aria-label="원고 내보내기"
          >
            <Download className="w-3.5 h-3.5" />
            <span className="hidden xl:inline">내보내기</span>
          </button>
          <button
            onClick={() => setVersionsOpen(true)}
            className="px-2 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 text-xs font-semibold flex items-center gap-1"
            title="버전 기록 (Ctrl+Shift+S: 현재 원고 버전 저장)"
            aria-label="버전 기록"
          >
            <History className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">버전</span>
          </button>
        </div>
      </div>

      {versionNotice && (
        <div
          className={`px-4 py-1.5 border-b text-[11px] shrink-0 ${
            versionNotice.kind === 'ok'
              ? 'bg-emerald-50 dark:bg-emerald-950/40 border-emerald-200 dark:border-emerald-900 text-emerald-700 dark:text-emerald-300'
              : 'bg-red-50 dark:bg-red-950/40 border-red-200 dark:border-red-900 text-red-700 dark:text-red-300'
          }`}
        >
          {versionNotice.text}
        </div>
      )}

      {exportOpen && (
        <ExportModal
          novelId={chapter.novelId}
          novelTitle={novelTitle ?? ''}
          initialChapterIds={[chapter.chapterId]}
          onClose={() => setExportOpen(false)}
        />
      )}

      {versionsOpen && (
        <VersionPanel
          chapterId={chapter.chapterId}
          getCurrentContent={getCurrentContent}
          onCreateManual={createManualVersion}
          onRestore={restoreVersion}
          blockedReason={status === 'conflict' ? '저장 충돌을 먼저 해결해야 버전을 저장하거나 복원할 수 있습니다.' : null}
          refreshKey={versionRefresh}
          onClose={() => setVersionsOpen(false)}
        />
      )}

      {/* 충돌 배너 */}
      {status === 'conflict' && (
        <div className="px-4 py-3 bg-red-50 dark:bg-red-950/50 border-b border-red-200 dark:border-red-900 flex flex-col sm:flex-row sm:items-center gap-2.5 shrink-0">
          <div className="flex items-start gap-2 flex-1 min-w-0">
            <AlertTriangle className="w-4 h-4 text-red-600 dark:text-red-400 shrink-0 mt-0.5" />
            <div className="text-xs text-red-800 dark:text-red-200">
              <p className="font-bold">다른 기기(또는 다른 창)에서 이 회차를 먼저 수정했습니다. 자동 저장을 멈췄습니다.</p>
              <p className="mt-0.5 text-red-700/80 dark:text-red-300/80">
                {conflict
                  ? `서버 버전: ${shortDateTime(conflict.currentUpdatedAt)} 저장, ${num(conflict.currentWordCount)}자. `
                  : ''}
                지금 화면의 원고는 이 기기에 임시 저장되어 있습니다.
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            <button
              onClick={reloadServer}
              className="px-3 py-1.5 rounded-lg border border-red-300 dark:border-red-800 bg-white dark:bg-slate-900 text-xs font-semibold text-red-700 dark:text-red-300 hover:bg-red-100 dark:hover:bg-red-950"
            >
              서버 버전 불러오기
            </button>
            {conflict && (
              <button
                onClick={overwriteServer}
                className="px-3 py-1.5 rounded-lg bg-red-600 hover:bg-red-700 text-white text-xs font-semibold"
              >
                내 버전으로 덮어쓰기
              </button>
            )}
          </div>
        </div>
      )}

      {(status === 'offline' || status === 'error') && message && (
        <div className="px-4 py-2 bg-orange-50 dark:bg-orange-950/40 border-b border-orange-200 dark:border-orange-900 text-[11px] text-orange-800 dark:text-orange-200 shrink-0">
          {message} {status === 'offline' ? '연결되면 자동으로 다시 저장합니다.' : 'Ctrl+S로 다시 시도할 수 있습니다.'}
        </div>
      )}

      {focusOn && (
        <div className="px-4 py-1 border-b border-indigo-100 dark:border-indigo-950 bg-indigo-50/70 dark:bg-indigo-950/30 text-[11px] text-indigo-700 dark:text-indigo-300 flex items-center justify-between gap-2 shrink-0">
          <span>집중 모드: 커서가 있는 문단만 선명하게 표시합니다.</span>
          <button onClick={() => toggleFocus(false)} className="font-semibold hover:underline shrink-0">
            해제 (ESC)
          </button>
        </div>
      )}

      <div className="flex-1 flex min-h-0">
        {/* 원고 용지 */}
        <div className="flex-1 min-w-0 overflow-y-auto p-3 sm:p-6 flex justify-center">
          <div
            style={{ maxWidth: `${editorSettings.editorWidth}px` }}
            className="w-full bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-card flex flex-col min-h-[540px] h-fit">
            <div className="px-5 sm:px-10 pt-6 sm:pt-7 pb-4 border-b border-slate-100 dark:border-slate-800">
              {novelTitle && <p className="text-[11px] font-semibold text-indigo-600 dark:text-indigo-400 truncate mb-1">{novelTitle}</p>}
              <div className="flex items-center gap-2">
                <span className="text-xl sm:text-2xl font-bold text-slate-400 shrink-0">{chapter.chapterNo}화.</span>
                <TitleInput chapter={chapter} onRenamed={onRenamed} />
              </div>
            </div>

            <div
              className="writer-editor relative flex-1 px-5 sm:px-10 py-6"
              style={editorTextStyle(editorSettings)}
              onClick={() => editor?.commands.focus()}
            >
              {isEmpty && (
                <p className="absolute left-5 sm:left-10 top-6 text-slate-300 dark:text-slate-600 pointer-events-none select-none">
                  여기에 원고를 써 보세요. 입력을 멈추면 자동으로 저장됩니다.
                </p>
              )}
              <EditorContent editor={editor} />
            </div>

            <div className="px-5 sm:px-6 py-2.5 bg-slate-50/80 dark:bg-slate-850/80 border-t border-slate-100 dark:border-slate-800 rounded-b-2xl flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400">
              <div className="flex items-center gap-4">
                <span>
                  공백 포함 <strong className="text-slate-800 dark:text-slate-200">{num(counts.withSpaces)}자</strong>
                </span>
                <span>
                  공백 제외 <strong className="text-slate-800 dark:text-slate-200">{num(counts.withoutSpaces)}자</strong>
                </span>
              </div>
              <span className="text-[11px] text-slate-400">Ctrl+S 즉시 저장 · Ctrl+Shift+S 버전 저장</span>
            </div>
          </div>
        </div>

        {/* 오른쪽 보조 패널 (데스크톱: 원고 옆, 태블릿·모바일: 오버레이 드로어) */}
        {sidePanel && (
          <>
            <div className="fixed inset-0 bg-black/30 z-20 lg:hidden" onClick={() => setSidePanel(null)} />
            <aside
              className={`absolute lg:static z-30 inset-y-0 right-0 w-full max-w-[90vw] shrink-0 border-l border-slate-200/80 dark:border-slate-800 shadow-xl lg:shadow-none ${
                sidePanel === 'preview' ? 'sm:w-[440px]' : 'sm:w-80'
              }`}
            >
              {sidePanel === 'storyboard' ? (
                <StoryboardLinksPanel chapterId={chapter.chapterId} onClose={() => setSidePanel(null)} />
              ) : editor ? (
                <MobilePreviewPanel editor={editor} onClose={() => setSidePanel(null)} />
              ) : null}
            </aside>
          </>
        )}
      </div>
    </div>
  );
}

/** 회차 제목 인라인 수정 (Enter 또는 포커스 해제 시 저장, Esc 취소) */
function TitleInput({ chapter, onRenamed }: { chapter: ChapterDetail; onRenamed: (s: ChapterSummary) => void }) {
  const [saved, setSaved] = useState(chapter.title);
  const [value, setValue] = useState(chapter.title);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const commit = async () => {
    const title = value.trim();
    if (!title) {
      setValue(saved);
      setError('제목은 비워 둘 수 없습니다.');
      return;
    }
    if (title === saved) {
      setValue(saved);
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const summary = await chapterApi.rename(chapter.chapterId, title);
      setSaved(summary.title);
      setValue(summary.title);
      onRenamed(summary);
    } catch (err) {
      setError(errorMessage(err, '제목을 바꾸지 못했습니다.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="flex-1 min-w-0">
      <input
        type="text"
        value={value}
        maxLength={200}
        disabled={busy}
        onChange={(e) => setValue(e.target.value)}
        onBlur={() => void commit()}
        onKeyDown={(e) => {
          if (e.key === 'Enter') {
            e.preventDefault();
            e.currentTarget.blur();
          } else if (e.key === 'Escape') {
            setValue(saved);
            setError(null);
            // blur 시 commit이 호출되지만 값이 같으므로 요청하지 않는다
            setTimeout(() => (document.activeElement as HTMLElement | null)?.blur(), 0);
          }
        }}
        aria-label="회차 제목"
        className="w-full text-xl sm:text-2xl font-bold bg-transparent focus:outline-none tracking-tight disabled:opacity-60 border-b border-transparent focus:border-indigo-300 dark:focus:border-indigo-700"
      />
      {error && <p className="mt-1 text-[11px] text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}
