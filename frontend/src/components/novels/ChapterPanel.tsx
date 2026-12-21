import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check, ChevronDown, ChevronUp, FileText, PenTool, Pencil, Plus, RefreshCw, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { chapterApi, type ChapterSummary } from '../../api/chapters';
import { num, shortDateTime } from '../../lib/format';

interface Props {
  novelId: number;
  /** 회차 추가·삭제처럼 작품 글자 수/회차 수가 바뀌었을 때 호출 */
  onChanged: () => void;
}

const TITLE_MAX = 200;
const inputCls =
  'w-full px-2.5 py-1.5 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500';

export default function ChapterPanel({ novelId, onChanged }: Props) {
  const navigate = useNavigate();
  const [chapters, setChapters] = useState<ChapterSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editTitle, setEditTitle] = useState('');

  /** 작품을 빠르게 바꿀 때 이전 작품의 늦은 응답이 현재 목록을 덮어쓰지 않도록 하는 요청 번호 */
  const requestRef = useRef(0);
  const load = useCallback(async () => {
    const id = ++requestRef.current;
    setLoading(true);
    setLoadError(null);
    try {
      const list = await chapterApi.list(novelId);
      if (id === requestRef.current) setChapters(list);
    } catch (err) {
      if (id === requestRef.current) setLoadError(errorMessage(err, '회차 목록을 불러오지 못했습니다.'));
    } finally {
      if (id === requestRef.current) setLoading(false);
    }
  }, [novelId]);

  useEffect(() => {
    setChapters([]);
    setEditingId(null);
    setActionError(null);
    setNewTitle('');
    load();
  }, [load]);

  /** 공통 실행: 오류 메시지 처리 + 진행 중 잠금 */
  const run = async (fn: () => Promise<void>, fallback: string) => {
    setBusy(true);
    setActionError(null);
    try {
      await fn();
    } catch (err) {
      setActionError(errorMessage(err, fallback));
    } finally {
      setBusy(false);
    }
  };

  const create = (e: FormEvent) => {
    e.preventDefault();
    const title = newTitle.trim() || `${chapters.length + 1}화`;
    run(async () => {
      await chapterApi.create(novelId, { title });
      setNewTitle('');
      await load();
      onChanged();
    }, '회차를 추가하지 못했습니다.');
  };

  const startEdit = (c: ChapterSummary) => {
    setEditingId(c.chapterId);
    setEditTitle(c.title);
    setActionError(null);
  };

  const saveTitle = (c: ChapterSummary) => {
    const title = editTitle.trim();
    if (!title) {
      setActionError('회차 제목을 입력해 주세요.');
      return;
    }
    if (title === c.title) {
      setEditingId(null);
      return;
    }
    run(async () => {
      const updated = await chapterApi.rename(c.chapterId, title);
      setChapters((list) => list.map((x) => (x.chapterId === updated.chapterId ? updated : x)));
      setEditingId(null);
    }, '회차 제목을 바꾸지 못했습니다.');
  };

  const remove = (c: ChapterSummary) => {
    if (!window.confirm(`'${c.chapterNo}화 ${c.title}' 회차를 삭제할까요?\n원고 본문(${num(c.wordCount)}자)도 함께 삭제되며 되돌릴 수 없습니다.`)) {
      return;
    }
    run(async () => {
      await chapterApi.remove(c.chapterId);
      await load();
      onChanged();
    }, '회차를 삭제하지 못했습니다.');
  };

  const move = (index: number, delta: -1 | 1) => {
    const target = index + delta;
    if (target < 0 || target >= chapters.length) return;
    const ids = chapters.map((c) => c.chapterId);
    [ids[index], ids[target]] = [ids[target], ids[index]];
    run(async () => {
      try {
        setChapters(await chapterApi.reorder(novelId, ids));
      } catch (err) {
        // 다른 기기에서 회차가 바뀌어 목록이 어긋났을 수 있으므로 서버 목록으로 다시 맞춘다
        load();
        throw err;
      }
    }, '회차 순서를 바꾸지 못했습니다.');
  };

  const totalWords = chapters.reduce((s, c) => s + c.wordCount, 0);

  return (
    <div className="p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card">
      <div className="flex items-center justify-between mb-3">
        <h3 className="font-bold text-sm flex items-center gap-1.5">
          <FileText className="w-4 h-4 text-indigo-600" />
          회차 관리
        </h3>
        <span className="text-[11px] text-slate-500 dark:text-slate-400">
          {chapters.length}화 · {num(totalWords)}자
        </span>
      </div>

      <form onSubmit={create} className="flex gap-2 mb-3">
        <input
          value={newTitle}
          maxLength={TITLE_MAX}
          onChange={(e) => setNewTitle(e.target.value)}
          placeholder={`새 회차 제목 (비우면 '${chapters.length + 1}화')`}
          className={inputCls}
          disabled={loading || !!loadError}
        />
        <button
          type="submit"
          disabled={busy || loading || !!loadError}
          className="shrink-0 inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
        >
          <Plus className="w-3.5 h-3.5" /> 회차 추가
        </button>
      </form>

      {actionError && (
        <p className="mb-3 text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{actionError}</p>
      )}

      {loading && chapters.length === 0 ? (
        <div className="py-8 text-center text-xs text-slate-400">불러오는 중…</div>
      ) : loadError ? (
        <div className="py-6 text-center space-y-2">
          <p className="text-xs text-red-600 dark:text-red-400">{loadError}</p>
          <button
            onClick={load}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            <RefreshCw className="w-3 h-3" /> 다시 시도
          </button>
        </div>
      ) : chapters.length === 0 ? (
        <div className="py-8 text-center text-xs text-slate-400">아직 회차가 없습니다. 첫 회차를 추가해 집필을 시작하세요.</div>
      ) : (
        <ul className="divide-y divide-slate-100 dark:divide-slate-800 -mx-1">
          {chapters.map((c, i) => (
            <li key={c.chapterId} className="px-1 py-2 flex items-center gap-2">
              <div className="flex flex-col shrink-0">
                <button
                  type="button"
                  onClick={() => move(i, -1)}
                  disabled={busy || i === 0}
                  className="p-0.5 rounded text-slate-400 hover:text-indigo-600 disabled:opacity-30 disabled:hover:text-slate-400"
                  aria-label="위로 이동"
                >
                  <ChevronUp className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => move(i, 1)}
                  disabled={busy || i === chapters.length - 1}
                  className="p-0.5 rounded text-slate-400 hover:text-indigo-600 disabled:opacity-30 disabled:hover:text-slate-400"
                  aria-label="아래로 이동"
                >
                  <ChevronDown className="w-3.5 h-3.5" />
                </button>
              </div>

              <span className="w-10 shrink-0 text-xs font-bold text-slate-400 text-right">{c.chapterNo}화</span>

              <div className="flex-1 min-w-0">
                {editingId === c.chapterId ? (
                  <div className="flex items-center gap-1">
                    <input
                      autoFocus
                      value={editTitle}
                      maxLength={TITLE_MAX}
                      onChange={(e) => setEditTitle(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                          e.preventDefault();
                          saveTitle(c);
                        } else if (e.key === 'Escape') {
                          setEditingId(null);
                        }
                      }}
                      className={inputCls}
                    />
                    <button
                      type="button"
                      onClick={() => saveTitle(c)}
                      disabled={busy}
                      className="p-1.5 rounded-lg text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/40"
                      aria-label="제목 저장"
                    >
                      <Check className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditingId(null)}
                      className="p-1.5 rounded-lg text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
                      aria-label="취소"
                    >
                      <X className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => navigate(`/editor/${c.chapterId}`)}
                    className="block w-full text-left"
                    title="에디터에서 열기"
                  >
                    <span className="block text-sm font-medium truncate hover:text-indigo-600 dark:hover:text-indigo-400">
                      {c.title}
                    </span>
                    <span className="block text-[11px] text-slate-400">
                      {num(c.wordCount)}자 · 수정 {shortDateTime(c.updatedAt)}
                    </span>
                  </button>
                )}
              </div>

              {editingId !== c.chapterId && (
                <div className="flex items-center gap-0.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => navigate(`/editor/${c.chapterId}`)}
                    className="hidden sm:inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[11px] font-semibold text-indigo-600 dark:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-950/50"
                  >
                    <PenTool className="w-3.5 h-3.5" /> 집필
                  </button>
                  <button
                    type="button"
                    onClick={() => startEdit(c)}
                    disabled={busy}
                    className="p-1.5 rounded-lg text-slate-400 hover:text-indigo-600 hover:bg-slate-100 dark:hover:bg-slate-800"
                    aria-label="제목 수정"
                    title="제목 수정"
                  >
                    <Pencil className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => remove(c)}
                    disabled={busy}
                    className="p-1.5 rounded-lg text-slate-400 hover:text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40"
                    aria-label="회차 삭제"
                    title="삭제"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
