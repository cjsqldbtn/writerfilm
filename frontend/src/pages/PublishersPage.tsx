import { useCallback, useEffect, useState } from 'react';
import { Building2, Plus, RefreshCw } from 'lucide-react';
import { errorMessage } from '../api/client';
import {
  CONTRACT_FILTER_LABEL,
  contractApi,
  publisherApi,
  type Contract,
  type ContractFilter,
  type Publisher,
} from '../api/publishers';
import { useNovels } from '../auth/NovelContext';
import { StateBox } from '../components/dashboard/Card';
import ContractFormModal from '../components/publisher/ContractFormModal';
import PublisherCard from '../components/publisher/PublisherCard';
import PublisherFormModal from '../components/publisher/PublisherFormModal';

const FILTERS: ContractFilter[] = ['ALL', 'ACTIVE', 'ENDED', 'NONE'];

/** 출판사 · 계약 (설계서 5.10): 계약 출판사 표시, 계약 상태 필터, 선택한 작품 기준 보기, 출판사·계약 관리 */
export default function PublishersPage() {
  const { novels, selected } = useNovels();
  const [filter, setFilter] = useState<ContractFilter>('ALL');
  const [byNovel, setByNovel] = useState(false);
  const [list, setList] = useState<Publisher[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [expanded, setExpanded] = useState<Set<number>>(new Set());
  const [editing, setEditing] = useState<Publisher | 'new' | null>(null);
  const [contractEdit, setContractEdit] = useState<{ publisher: Publisher; contract: Contract | null } | null>(null);

  const basisNovel = byNovel ? selected : null;
  const basisId = basisNovel?.novelId ?? null;

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setList(await publisherApi.list({ novelId: basisId, contractFilter: filter }));
    } catch (err) {
      setError(errorMessage(err, '출판사 목록을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, [basisId, filter]);

  useEffect(() => {
    load();
  }, [load]);

  const toggle = (id: number) =>
    setExpanded((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  const removePublisher = async (p: Publisher) => {
    const mails = p.mailCount > 0 ? `\n\n메일 기록 ${p.mailCount}건과 첨부 파일이 함께 삭제되며 되돌릴 수 없습니다.` : '';
    if (!window.confirm(`'${p.publisherName}' 출판사를 삭제할까요?${mails}`)) return;
    setActionError(null);
    try {
      await publisherApi.remove(p.publisherId);
      load();
    } catch (err) {
      setActionError(errorMessage(err, '출판사를 삭제하지 못했습니다.'));
    }
  };

  const removeContract = async (c: Contract) => {
    if (!window.confirm(`'${c.novelTitle}' 계약(${c.contractDate})을 삭제할까요?`)) return;
    setActionError(null);
    try {
      await contractApi.remove(c.contractId);
      load();
    } catch (err) {
      setActionError(errorMessage(err, '계약을 삭제하지 못했습니다.'));
    }
  };

  const contracted = list.filter((p) => p.contracted).length;

  return (
    <div className="p-4 lg:p-7 max-w-5xl mx-auto space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-lg font-bold flex items-center gap-2">
            <Building2 className="w-5 h-5 text-indigo-500" /> 출판사 · 계약
          </h1>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
            계약 여부는 등록한 출판 계약으로 판단합니다. '계약 중'인 계약이 있을 때만 계약 출판사로 표시됩니다.
          </p>
        </div>
        <div className="flex gap-2">
          <button
            onClick={load}
            className="inline-flex items-center gap-1 px-3 py-2 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
            aria-label="새로고침"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
          <button onClick={() => setEditing('new')} className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white">
            <Plus className="w-3.5 h-3.5" /> 출판사 추가
          </button>
        </div>
      </div>

      <div className="p-4 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-1.5" role="group" aria-label="계약 상태 필터">
          {FILTERS.map((f) => (
            <button
              key={f}
              onClick={() => setFilter(f)}
              aria-pressed={filter === f}
              className={`px-3 py-1.5 rounded-full text-xs font-semibold border transition-colors ${
                filter === f
                  ? 'bg-indigo-600 border-indigo-600 text-white'
                  : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
              }`}
            >
              {CONTRACT_FILTER_LABEL[f]}
            </button>
          ))}
        </div>
        <label className={`inline-flex items-center gap-2 text-xs font-semibold ${selected ? '' : 'opacity-50'}`}>
          <input type="checkbox" checked={byNovel && !!selected} disabled={!selected} onChange={(e) => setByNovel(e.target.checked)} className="accent-indigo-600" />
          선택한 작품 기준{selected ? ` (${selected.title})` : ''}
        </label>
      </div>

      {actionError && (
        <div role="alert" className="flex items-start justify-between gap-3 text-xs text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-950/40 border border-rose-200/70 dark:border-rose-900 rounded-lg px-3 py-2">
          <span className="break-keep">{actionError}</span>
          <button onClick={() => setActionError(null)} className="shrink-0 font-semibold hover:underline">
            닫기
          </button>
        </div>
      )}

      {loading && list.length === 0 ? (
        <StateBox loading />
      ) : error ? (
        <StateBox error={error} onRetry={load} />
      ) : list.length === 0 ? (
        <div className="py-16 text-center text-sm text-slate-500">
          {filter === 'ALL' ? '등록된 출판사가 없습니다. 출판사를 추가해 보세요.' : '조건에 맞는 출판사가 없습니다.'}
        </div>
      ) : (
        <>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">
            {list.length}곳 · 계약 출판사 {contracted}곳{basisNovel ? ` · '${basisNovel.title}' 계약 기준` : ''}
          </p>
          <ul className="space-y-3">
            {list.map((p) => (
              <PublisherCard
                key={p.publisherId}
                publisher={p}
                expanded={expanded.has(p.publisherId)}
                basisTitle={basisNovel?.title ?? null}
                onToggle={() => toggle(p.publisherId)}
                onEdit={() => setEditing(p)}
                onDelete={() => removePublisher(p)}
                onAddContract={() => setContractEdit({ publisher: p, contract: null })}
                onEditContract={(c) => setContractEdit({ publisher: p, contract: c })}
                onDeleteContract={removeContract}
              />
            ))}
          </ul>
        </>
      )}

      {editing && (
        <PublisherFormModal
          publisher={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            load();
          }}
        />
      )}
      {contractEdit && (
        <ContractFormModal
          publisher={contractEdit.publisher}
          contract={contractEdit.contract}
          novels={novels}
          defaultNovelId={selected?.novelId ?? null}
          onClose={() => setContractEdit(null)}
          onSaved={() => {
            setExpanded((prev) => new Set(prev).add(contractEdit.publisher.publisherId));
            setContractEdit(null);
            load();
          }}
        />
      )}
    </div>
  );
}
