import { useCallback, useEffect, useMemo, useState } from 'react';
import { EditorContent, useEditor } from '@tiptap/react';
import StarterKit from '@tiptap/starter-kit';
import { ArrowLeft, GitCompare, History, Loader2, Pencil, RotateCcw, Save, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { versionApi, versionErrorText, VERSION_TYPE_LABEL, type VersionDetail, type VersionSummary, type VersionType } from '../../api/versions';
import { num, shortDateTime } from '../../lib/format';
import { diffHtml, summarize, type ParagraphDiff } from './versionDiff';

interface Props {
  chapterId: number;
  /** 지금 에디터의 HTML (비교 기준 '현재 원고') */
  getCurrentContent: () => string;
  /** 수동 버전 생성 (자동 저장 동기화 포함). 실패 시 오류를 던진다 */
  onCreateManual: (memo: string | null) => Promise<VersionSummary>;
  /** 복원 (자동 저장 동기화, 에디터 다시 불러오기 포함). 실패 시 오류를 던진다 */
  onRestore: (version: VersionSummary) => Promise<void>;
  /** 저장 충돌 등으로 버전 작업을 할 수 없으면 이유 */
  blockedReason: string | null;
  /** 바뀌면 목록을 다시 불러온다 (단축키로 수동 버전을 만든 경우 등) */
  refreshKey: number;
  onClose: () => void;
}

type ViewMode = 'preview' | 'diffCurrent' | 'diffPrevious';

const TYPE_STYLE: Record<VersionType, string> = {
  AUTO: 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300',
  MANUAL: 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300',
  RESTORE: 'bg-amber-50 text-amber-700 dark:bg-amber-950 dark:text-amber-300',
};

/** 원고 버전 기록 패널 (설계서 5.5: 목록, 비교, 복원, 메모) */
export default function VersionPanel({
  chapterId, getCurrentContent, onCreateManual, onRestore, blockedReason, refreshKey, onClose,
}: Props) {
  const [versions, setVersions] = useState<VersionSummary[] | null>(null);
  const [listError, setListError] = useState<string | null>(null);
  const [listToken, setListToken] = useState(0);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [details, setDetails] = useState<Record<number, VersionDetail>>({});
  const [detailError, setDetailError] = useState<string | null>(null);
  const [mode, setMode] = useState<ViewMode>('preview');
  const [memo, setMemo] = useState('');
  const [busy, setBusy] = useState<string | null>(null);
  const [notice, setNotice] = useState<{ kind: 'ok' | 'error'; text: string } | null>(null);

  // ---- 목록 ----
  useEffect(() => {
    let cancelled = false;
    setListError(null);
    versionApi
      .list(chapterId)
      .then((items) => {
        if (cancelled) return;
        setVersions(items);
        setSelectedId((cur) => (cur != null && items.some((v) => v.versionId === cur) ? cur : null));
      })
      .catch((err) => {
        if (!cancelled) setListError(errorMessage(err, '버전 목록을 불러오지 못했습니다.'));
      });
    return () => {
      cancelled = true;
    };
  }, [chapterId, listToken, refreshKey]);

  const selected = versions?.find((v) => v.versionId === selectedId) ?? null;
  const selectedIndex = versions && selected ? versions.indexOf(selected) : -1;
  /** 목록은 최신순이므로 바로 다음 항목이 직전 버전 */
  const previous = versions && selectedIndex >= 0 ? (versions[selectedIndex + 1] ?? null) : null;

  // ---- 본문 (선택 버전과, 직전 버전 비교 시 직전 버전) ----
  const needIds = useMemo(() => {
    const ids: number[] = [];
    if (selected) ids.push(selected.versionId);
    if (mode === 'diffPrevious' && previous) ids.push(previous.versionId);
    return ids;
  }, [selected, previous, mode]);

  useEffect(() => {
    const missing = needIds.filter((id) => !details[id]);
    if (missing.length === 0) return;
    let cancelled = false;
    setDetailError(null);
    Promise.all(missing.map((id) => versionApi.get(id)))
      .then((loaded) => {
        if (cancelled) return;
        setDetails((prev) => {
          const next = { ...prev };
          loaded.forEach((d) => (next[d.versionId] = d));
          return next;
        });
      })
      .catch((err) => {
        if (!cancelled) setDetailError(errorMessage(err, '버전 내용을 불러오지 못했습니다.'));
      });
    return () => {
      cancelled = true;
    };
  }, [needIds, details]);

  const selectedDetail = selected ? (details[selected.versionId] ?? null) : null;
  const previousDetail = previous ? (details[previous.versionId] ?? null) : null;

  // ---- 작업 ----
  const run = useCallback(async (label: string, task: () => Promise<string | null>) => {
    setBusy(label);
    setNotice(null);
    try {
      const ok = await task();
      if (ok) setNotice({ kind: 'ok', text: ok });
    } catch (err) {
      setNotice({ kind: 'error', text: versionErrorText(err, `${label}에 실패했습니다.`) });
    } finally {
      setBusy(null);
    }
  }, []);

  const createManual = () =>
    run('버전 저장', async () => {
      const created = await onCreateManual(memo.trim() || null);
      setMemo('');
      setVersions((prev) => (prev ? [created, ...prev] : [created]));
      return '현재 원고를 버전으로 저장했습니다.';
    });

  const restore = (v: VersionSummary) => {
    const msg =
      `${shortDateTime(v.createdAt)} ${VERSION_TYPE_LABEL[v.versionType]} 버전(${num(v.wordCount)}자)으로 원고를 복원할까요?\n\n` +
      '지금 원고는 복원 전에 자동 버전으로 보관되고, 복원한 내용은 새 복원 버전으로 남습니다.';
    if (!window.confirm(msg)) return;
    void run('복원', async () => {
      await onRestore(v);
      return null; // 복원 후 에디터가 다시 열리며 패널도 닫힌다
    });
  };

  const remove = (v: VersionSummary) => {
    if (!window.confirm(`${shortDateTime(v.createdAt)} ${VERSION_TYPE_LABEL[v.versionType]} 버전을 삭제할까요? 되돌릴 수 없습니다.`)) return;
    void run('삭제', async () => {
      await versionApi.remove(v.versionId);
      setVersions((prev) => prev?.filter((x) => x.versionId !== v.versionId) ?? null);
      setSelectedId(null);
      return '버전을 삭제했습니다.';
    });
  };

  const editMemo = (v: VersionSummary) => {
    const next = window.prompt('버전 메모 (변경 사항 기록, 비우면 삭제)', v.versionMemo ?? '');
    if (next == null) return;
    void run('메모 저장', async () => {
      const updated = await versionApi.updateMemo(v.versionId, next.trim() || null);
      setVersions((prev) => prev?.map((x) => (x.versionId === updated.versionId ? updated : x)) ?? null);
      return null;
    });
  };

  const disabled = busy != null || blockedReason != null;

  return (
    <>
      <div className="fixed inset-0 bg-black/30 z-40" onClick={onClose} />
      <aside
        className="fixed z-50 inset-y-0 right-0 w-full max-w-4xl bg-white dark:bg-slate-900 border-l border-slate-200 dark:border-slate-800 shadow-2xl flex flex-col"
        role="dialog"
        aria-label="버전 기록"
      >
        {/* 헤더 */}
        <div className="px-4 py-3 border-b border-slate-200 dark:border-slate-800 flex items-center gap-2 shrink-0">
          <History className="w-4 h-4 text-indigo-600" />
          <h2 className="text-sm font-bold flex-1">버전 기록</h2>
          <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* 수동 버전 저장 */}
        <div className="px-4 py-2.5 border-b border-slate-100 dark:border-slate-800 flex flex-wrap items-center gap-2 shrink-0">
          <input
            type="text"
            value={memo}
            onChange={(e) => setMemo(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && !disabled) {
                e.preventDefault();
                createManual();
              }
            }}
            maxLength={166}
            placeholder="버전 메모 (선택) 예: 1차 퇴고 완료"
            className="flex-1 min-w-[180px] px-2.5 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs focus:outline-none focus:border-indigo-400"
          />
          <button
            onClick={createManual}
            disabled={disabled}
            className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold flex items-center gap-1.5 disabled:opacity-50"
            title="현재 원고를 수동 버전으로 저장 (Ctrl+Shift+S)"
          >
            {busy === '버전 저장' ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
            현재 원고 버전 저장
          </button>
        </div>
        {(blockedReason || notice) && (
          <div
            className={`px-4 py-2 text-[11px] border-b shrink-0 ${
              blockedReason || notice?.kind === 'error'
                ? 'bg-red-50 dark:bg-red-950/40 border-red-200 dark:border-red-900 text-red-700 dark:text-red-300'
                : 'bg-emerald-50 dark:bg-emerald-950/40 border-emerald-200 dark:border-emerald-900 text-emerald-700 dark:text-emerald-300'
            }`}
          >
            {blockedReason ?? notice?.text}
          </div>
        )}

        <div className="flex-1 min-h-0 flex">
          {/* 목록 */}
          <div
            className={`w-full md:w-72 md:shrink-0 border-r border-slate-100 dark:border-slate-800 overflow-y-auto ${
              selected ? 'hidden md:block' : ''
            }`}
          >
            {listError ? (
              <div className="p-4 text-xs text-red-600 dark:text-red-400 space-y-2">
                <p>{listError}</p>
                <button onClick={() => setListToken((t) => t + 1)} className="font-semibold text-indigo-600 hover:underline">
                  다시 시도
                </button>
              </div>
            ) : versions == null ? (
              <p className="p-4 text-xs text-slate-400 flex items-center gap-1.5">
                <Loader2 className="w-4 h-4 animate-spin" /> 불러오는 중…
              </p>
            ) : versions.length === 0 ? (
              <p className="p-4 text-xs text-slate-500 leading-relaxed">
                아직 버전이 없습니다. 집필하는 동안 일정 시간마다, 또는 많은 내용을 한 번에 바꿀 때 자동으로 버전이 만들어집니다.
              </p>
            ) : (
              <ul>
                {versions.map((v) => (
                  <li key={v.versionId}>
                    <button
                      onClick={() => {
                        setSelectedId(v.versionId);
                        setNotice(null);
                      }}
                      className={`w-full text-left px-4 py-2.5 border-b border-slate-100 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/60 ${
                        v.versionId === selectedId ? 'bg-indigo-50/70 dark:bg-indigo-950/40' : ''
                      }`}
                    >
                      <div className="flex items-center gap-2">
                        <span className={`px-1.5 py-0.5 rounded text-[10px] font-bold ${TYPE_STYLE[v.versionType]}`}>
                          {VERSION_TYPE_LABEL[v.versionType]}
                        </span>
                        <span className="text-xs font-semibold">{shortDateTime(v.createdAt)}</span>
                        <span className="ml-auto text-[11px] text-slate-400">{num(v.wordCount)}자</span>
                      </div>
                      {v.versionMemo && <p className="mt-1 text-[11px] text-slate-500 dark:text-slate-400 truncate">{v.versionMemo}</p>}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          {/* 상세 */}
          <div className={`flex-1 min-w-0 flex flex-col ${selected ? '' : 'hidden md:flex'}`}>
            {!selected ? (
              <div className="flex-1 flex items-center justify-center p-6 text-xs text-slate-400 text-center">
                버전을 선택하면 내용을 미리 보고 현재 원고와 비교할 수 있습니다.
              </div>
            ) : (
              <>
                <div className="px-4 py-2.5 border-b border-slate-100 dark:border-slate-800 flex flex-wrap items-center gap-2 shrink-0">
                  <button
                    onClick={() => setSelectedId(null)}
                    className="md:hidden p-1 rounded hover:bg-slate-100 dark:hover:bg-slate-800"
                    aria-label="목록으로"
                  >
                    <ArrowLeft className="w-4 h-4" />
                  </button>
                  <div className="flex rounded-lg border border-slate-200 dark:border-slate-700 overflow-hidden text-[11px] font-semibold">
                    {(
                      [
                        ['preview', '미리 보기'],
                        ['diffCurrent', '현재 원고와 비교'],
                        ['diffPrevious', '직전 버전과 비교'],
                      ] as [ViewMode, string][]
                    ).map(([m, label]) => (
                      <button
                        key={m}
                        onClick={() => setMode(m)}
                        disabled={m === 'diffPrevious' && !previous}
                        className={`px-2.5 py-1 disabled:opacity-40 ${
                          mode === m ? 'bg-indigo-600 text-white' : 'hover:bg-slate-100 dark:hover:bg-slate-800'
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                  <div className="ml-auto flex items-center gap-1.5">
                    <button
                      onClick={() => editMemo(selected)}
                      disabled={busy != null}
                      className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                      title="메모 수정"
                      aria-label="메모 수정"
                    >
                      <Pencil className="w-3.5 h-3.5" />
                    </button>
                    {selected.versionType !== 'AUTO' && (
                      <button
                        onClick={() => remove(selected)}
                        disabled={busy != null}
                        className="p-1.5 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-red-50 dark:hover:bg-red-950 text-red-600 disabled:opacity-40"
                        title="버전 삭제"
                        aria-label="버전 삭제"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                    <button
                      onClick={() => restore(selected)}
                      disabled={disabled}
                      className="px-3 py-1.5 rounded-lg bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold flex items-center gap-1.5 disabled:opacity-50"
                    >
                      {busy === '복원' ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <RotateCcw className="w-3.5 h-3.5" />}
                      이 버전으로 복원
                    </button>
                  </div>
                </div>
                {selected.versionMemo && (
                  <p className="px-4 py-2 text-[11px] text-slate-600 dark:text-slate-300 border-b border-slate-100 dark:border-slate-800 shrink-0">
                    메모: {selected.versionMemo}
                  </p>
                )}
                <div className="flex-1 overflow-y-auto p-4 sm:p-6">
                  {detailError ? (
                    <p className="text-xs text-red-600 dark:text-red-400">{detailError}</p>
                  ) : !selectedDetail || (mode === 'diffPrevious' && previous && !previousDetail) ? (
                    <p className="text-xs text-slate-400 flex items-center gap-1.5">
                      <Loader2 className="w-4 h-4 animate-spin" /> 불러오는 중…
                    </p>
                  ) : mode === 'preview' ? (
                    <VersionPreview html={selectedDetail.content} />
                  ) : mode === 'diffCurrent' ? (
                    <DiffView
                      oldHtml={selectedDetail.content}
                      newHtml={getCurrentContent()}
                      oldLabel={`선택 버전 (${shortDateTime(selected.createdAt)})`}
                      newLabel="현재 원고"
                    />
                  ) : previous && previousDetail ? (
                    <DiffView
                      oldHtml={previousDetail.content}
                      newHtml={selectedDetail.content}
                      oldLabel={`직전 버전 (${shortDateTime(previous.createdAt)})`}
                      newLabel={`선택 버전 (${shortDateTime(selected.createdAt)})`}
                    />
                  ) : (
                    <p className="text-xs text-slate-400">직전 버전이 없습니다.</p>
                  )}
                </div>
              </>
            )}
          </div>
        </div>
      </aside>
    </>
  );
}

/** 읽기 전용 미리 보기. 에디터 스키마로 다시 그려 허용되지 않은 HTML은 표시하지 않는다. */
function VersionPreview({ html }: { html: string }) {
  const editor = useEditor({
    extensions: [StarterKit.configure({ link: { openOnClick: false } })],
    content: html,
    editable: false,
    editorProps: { attributes: { class: 'tiptap font-serif text-[15px] leading-[1.85] focus:outline-none' } },
  });
  useEffect(() => {
    if (editor && !editor.isDestroyed) editor.commands.setContent(html);
  }, [editor, html]);
  if (!html.replace(/<[^>]*>/g, '').trim()) return <p className="text-xs text-slate-400">빈 원고입니다.</p>;
  return <EditorContent editor={editor} />;
}

/** 문단·단어 단위 비교 (같은 문단이 길게 이어지면 접어서 표시) */
function DiffView({ oldHtml, newHtml, oldLabel, newLabel }: { oldHtml: string; newHtml: string; oldLabel: string; newLabel: string }) {
  const diff = useMemo(() => diffHtml(oldHtml, newHtml), [oldHtml, newHtml]);
  const stat = summarize(diff);
  const blocks = useMemo(() => collapse(diff), [diff]);

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-slate-500">
        <span className="flex items-center gap-1">
          <GitCompare className="w-3.5 h-3.5" />
          <span className="line-through decoration-red-500">{oldLabel}</span> → <span className="font-semibold">{newLabel}</span>
        </span>
        <span className="text-emerald-600">추가 {stat.added}문단</span>
        <span className="text-red-600">삭제 {stat.deleted}문단</span>
        <span className="text-amber-600">수정 {stat.changed}문단</span>
      </div>
      {stat.added + stat.deleted + stat.changed === 0 ? (
        <p className="text-xs text-slate-400">문단 내용에 차이가 없습니다. (서식만 다를 수 있습니다)</p>
      ) : (
        <div className="font-serif text-[15px] leading-[1.85] space-y-2">
          {blocks.map((b, i) =>
            b.kind === 'gap' ? (
              <p key={i} className="text-[11px] font-sans text-slate-400 text-center py-1 border-y border-dashed border-slate-200 dark:border-slate-700">
                … 같은 문단 {b.count}개 …
              </p>
            ) : (
              <ParagraphRow key={i} d={b.d} />
            ),
          )}
        </div>
      )}
    </div>
  );
}

function ParagraphRow({ d }: { d: ParagraphDiff }) {
  if (d.type === 'equal') return <p className="text-slate-500 dark:text-slate-400 whitespace-pre-wrap">{d.text}</p>;
  if (d.type === 'del')
    return (
      <p className="whitespace-pre-wrap px-2 rounded bg-red-50 dark:bg-red-950/40 text-red-800 dark:text-red-300 line-through decoration-red-400/70">
        {d.text}
      </p>
    );
  if (d.type === 'add')
    return <p className="whitespace-pre-wrap px-2 rounded bg-emerald-50 dark:bg-emerald-950/40 text-emerald-800 dark:text-emerald-300">{d.text}</p>;
  return (
    <p className="whitespace-pre-wrap px-2 rounded bg-amber-50/60 dark:bg-amber-950/30">
      {d.parts.map((p, i) =>
        p.type === 'equal' ? (
          <span key={i}>{p.value}</span>
        ) : p.type === 'del' ? (
          <del key={i} className="bg-red-100 dark:bg-red-900/50 text-red-800 dark:text-red-300">
            {p.value}
          </del>
        ) : (
          <ins key={i} className="no-underline bg-emerald-100 dark:bg-emerald-900/50 text-emerald-800 dark:text-emerald-300">
            {p.value}
          </ins>
        ),
      )}
    </p>
  );
}

type Block = { kind: 'row'; d: ParagraphDiff } | { kind: 'gap'; count: number };

/** 변경 주변 1문단만 남기고 같은 문단 묶음을 접는다 */
function collapse(diff: ParagraphDiff[]): Block[] {
  const CONTEXT = 1;
  const keep = diff.map(() => false);
  diff.forEach((d, i) => {
    if (d.type === 'equal') return;
    for (let k = Math.max(0, i - CONTEXT); k <= Math.min(diff.length - 1, i + CONTEXT); k++) keep[k] = true;
  });
  const out: Block[] = [];
  let gap = 0;
  diff.forEach((d, i) => {
    if (keep[i]) {
      if (gap > 0) out.push({ kind: 'gap', count: gap });
      gap = 0;
      out.push({ kind: 'row', d });
    } else gap++;
  });
  if (gap > 0) out.push({ kind: 'gap', count: gap });
  return out;
}
