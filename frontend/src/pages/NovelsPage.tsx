import { useCallback, useEffect, useState } from 'react';
import { BookOpen, Download, Mail, Pencil, Plus, RefreshCw } from 'lucide-react';
import { Link } from 'react-router-dom';
import { errorMessage } from '../api/client';
import { contractsConflict, NOVEL_STATUS_LABEL, novelApi, type Novel, type NovelDeleteConflict } from '../api/novels';
import { useNovels } from '../auth/NovelContext';
import ChapterPanel from '../components/novels/ChapterPanel';
import DeleteContractsModal from '../components/novels/DeleteContractsModal';
import GoalCard from '../components/novels/GoalCard';
import NovelCard from '../components/novels/NovelCard';
import NovelFormModal from '../components/novels/NovelFormModal';
import { STATUS_BADGE } from '../components/novels/novelUi';
import DragHandle from '../components/common/DragHandle';
import ExportModal from '../components/export/ExportModal';
import { dropIndicatorClass, orderBy, placeId, sameOrder, stepId, useDragSort } from '../lib/dnd';

/** 작품 · 회차 관리 (설계서 5.2, 메뉴 2) */
export default function NovelsPage() {
  const { novels, selected, select, reload, replace } = useNovels();
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  /** undefined = 닫힘, null = 새 작품, Novel = 수정 */
  const [editing, setEditing] = useState<Novel | null | undefined>(undefined);
  /** 목표 카드 재조회 트리거 */
  const [refreshKey, setRefreshKey] = useState(0);
  /** 출판 계약 경고(409 CONTRACTS_EXIST) 확인 대기 중인 삭제 */
  const [pendingDelete, setPendingDelete] = useState<{ novel: Novel; conflict: NovelDeleteConflict } | null>(null);
  const [deleteBusy, setDeleteBusy] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [exporting, setExporting] = useState(false);

  const refresh = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      await reload();
    } catch (err) {
      setLoadError(errorMessage(err, '작품 목록을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, [reload]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  /** 회차·작품 변경 뒤 사이드바 진행률과 목표 카드를 함께 갱신 */
  const afterChange = useCallback(() => {
    setRefreshKey((k) => k + 1);
    reload().catch(() => undefined);
  }, [reload]);

  const onSaved = (saved: Novel) => {
    setEditing(undefined);
    setActionError(null);
    select(saved.novelId);
    afterChange();
  };

  const afterRemoved = (novel: Novel) => {
    if (selected?.novelId === novel.novelId) {
      const next = novels.find((n) => n.novelId !== novel.novelId);
      select(next ? next.novelId : null);
    }
    afterChange();
  };

  /** v4.5: 작품 순서 변경. 낙관적으로 반영하고 실패하면 되돌린다 */
  const [orderBusy, setOrderBusy] = useState(false);
  const reorder = async (ids: number[]) => {
    const prev = novels;
    if (sameOrder(ids, prev.map((n) => n.novelId))) return;
    replace(orderBy(prev, ids, (n) => n.novelId));
    setActionError(null);
    setOrderBusy(true);
    try {
      replace(await novelApi.reorder(ids));
    } catch (err) {
      replace(prev);
      setActionError(errorMessage(err, '작품 순서를 바꾸지 못했습니다.'));
    } finally {
      setOrderBusy(false);
    }
  };
  const step = (novelId: number, delta: -1 | 1) => {
    const next = stepId(novels.map((n) => n.novelId), novelId, delta);
    if (next) reorder(next);
  };
  const dnd = useDragSort<number>({
    disabled: orderBusy,
    onDrop: (dragId, _from, t) => reorder(placeId(novels.map((n) => n.novelId), dragId, t.id, t.pos)),
  });

  const remove = async (novel: Novel) => {
    const msg =
      `'${novel.title}' 작품을 삭제할까요?\n\n` +
      `작품과 회차 ${novel.chapterCount}개가 목록·편집 화면에서 사라집니다.\n` +
      `집필 기록(잔디·스트릭·통계)은 삭제되지 않고 그대로 남습니다.`;
    if (!window.confirm(msg)) return;
    setActionError(null);
    try {
      await novelApi.remove(novel.novelId);
      afterRemoved(novel);
    } catch (err) {
      // 출판 계약이 있는 작품은 409(CONTRACTS_EXIST)와 계약 목록이 온다 → 경고 후 confirm=true로 다시 삭제
      const conflict = contractsConflict(err);
      if (conflict) {
        setDeleteError(null);
        setPendingDelete({ novel, conflict });
        return;
      }
      setActionError(errorMessage(err, '작품을 삭제하지 못했습니다.'));
    }
  };

  const confirmRemove = async () => {
    if (!pendingDelete) return;
    const { novel } = pendingDelete;
    setDeleteBusy(true);
    setDeleteError(null);
    try {
      await novelApi.remove(novel.novelId, true);
      setPendingDelete(null);
      afterRemoved(novel);
    } catch (err) {
      setDeleteError(errorMessage(err, '작품을 삭제하지 못했습니다.'));
    } finally {
      setDeleteBusy(false);
    }
  };

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-7xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-bold text-base flex items-center gap-1.5">
            <BookOpen className="w-4 h-4 text-indigo-600" />
            내 작품
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            작품을 선택하면 현재 작품으로 설정되고, 오른쪽에서 목표와 회차를 관리할 수 있습니다.
          </p>
        </div>
        <button
          onClick={() => setEditing(null)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white shadow-sm"
        >
          <Plus className="w-3.5 h-3.5" /> 새 작품
        </button>
      </div>

      {actionError && (
        <div className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 rounded-xl px-4 py-3 flex items-start justify-between gap-3">
          <span>{actionError}</span>
          <button onClick={() => setActionError(null)} className="shrink-0 font-semibold hover:underline">
            닫기
          </button>
        </div>
      )}

      {loading && novels.length === 0 ? (
        <div className="py-20 text-center text-sm text-slate-400">작품 목록을 불러오는 중…</div>
      ) : loadError && novels.length === 0 ? (
        <div className="py-16 text-center space-y-3">
          <p className="text-sm text-red-600 dark:text-red-400">{loadError}</p>
          <button
            onClick={refresh}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
          </button>
        </div>
      ) : novels.length === 0 ? (
        <div className="py-16 px-6 text-center rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 bg-white/50 dark:bg-slate-900/50">
          <BookOpen className="w-8 h-8 mx-auto text-slate-300 dark:text-slate-600" />
          <p className="mt-3 text-sm font-semibold">아직 등록한 작품이 없습니다.</p>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
            작품을 만들고 목표 글자 수와 마감일을 정하면 일일 목표가 자동으로 계산됩니다.
          </p>
          <button
            onClick={() => setEditing(null)}
            className="mt-4 inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white"
          >
            <Plus className="w-3.5 h-3.5" /> 첫 작품 만들기
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div
            className="lg:col-span-5 xl:col-span-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-1 gap-3"
            {...dnd.containerProps('novels')}
          >
            {novels.map((n, i) => (
              <div
                key={n.novelId}
                {...dnd.rowProps(n.novelId, 'novels')}
                className={`relative transition-opacity ${dnd.isDragging(n.novelId) ? 'opacity-40' : ''} ${dropIndicatorClass(
                  dnd.dropPos(n.novelId, 'novels'),
                )}`}
              >
                <NovelCard
                  novel={n}
                  active={selected?.novelId === n.novelId}
                  onSelect={() => select(n.novelId)}
                  onEdit={() => setEditing(n)}
                  onDelete={() => remove(n)}
                  handle={
                    novels.length > 1 && (
                      <DragHandle
                        label={`'${n.title}' 작품 순서 이동`}
                        focusKey={`novel-${n.novelId}`}
                        disabled={orderBusy}
                        canPrev={i > 0}
                        canNext={i < novels.length - 1}
                        onPrev={() => step(n.novelId, -1)}
                        onNext={() => step(n.novelId, 1)}
                        dragProps={dnd.handleProps(n.novelId, 'novels')}
                      />
                    )
                  }
                />
              </div>
            ))}
          </div>

          {selected && (
            <div className="lg:col-span-7 xl:col-span-8 space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="min-w-0">
                  <span className={`inline-block text-[10px] font-bold px-1.5 py-0.5 rounded ${STATUS_BADGE[selected.status]}`}>
                    {NOVEL_STATUS_LABEL[selected.status] ?? selected.status}
                  </span>
                  <h2 className="mt-1 font-bold text-lg truncate" title={selected.title}>
                    {selected.title}
                  </h2>
                </div>
                <div className="flex gap-2">
                <Link
                  to={`/mails?novelId=${selected.novelId}`}
                  title="이 작품과 연결된 출판사 메일 기록 보기"
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
                >
                  <Mail className="w-3.5 h-3.5" /> 메일 기록
                </Link>
                <button
                  onClick={() => setExporting(true)}
                  disabled={selected.chapterCount === 0}
                  title={selected.chapterCount === 0 ? '내보낼 회차가 없습니다.' : '원고를 TXT 파일로 내보내기'}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed"
                >
                  <Download className="w-3.5 h-3.5" /> 원고 내보내기
                </button>
                <button
                  onClick={() => setEditing(selected)}
                  className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
                >
                  <Pencil className="w-3.5 h-3.5" /> 작품 정보 수정
                </button>
                </div>
              </div>
              <div className="space-y-5">
                <GoalCard novelId={selected.novelId} refreshKey={refreshKey} />
                <ChapterPanel novelId={selected.novelId} onChanged={afterChange} />
              </div>
            </div>
          )}
        </div>
      )}

      {pendingDelete && (
        <DeleteContractsModal
          novel={pendingDelete.novel}
          conflict={pendingDelete.conflict}
          busy={deleteBusy}
          error={deleteError}
          onCancel={() => setPendingDelete(null)}
          onConfirm={confirmRemove}
        />
      )}

      {exporting && selected && (
        <ExportModal novelId={selected.novelId} novelTitle={selected.title} onClose={() => setExporting(false)} />
      )}

      {editing !== undefined && (
        <NovelFormModal novel={editing} onClose={() => setEditing(undefined)} onSaved={onSaved} />
      )}
    </div>
  );
}
