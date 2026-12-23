import { ChevronDown, ChevronRight, Mail, Pencil, Plus, Trash2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { CONTRACT_STATUS_LABEL, type Contract, type Publisher } from '../../api/publishers';
import { CONTRACT_STATUS_BADGE, publisherLabelClass, rateText } from './publisherUi';

interface Props {
  publisher: Publisher;
  expanded: boolean;
  /** 작품 기준으로 보고 있으면 그 작품 제목 (계약 목록 안내용) */
  basisTitle: string | null;
  onToggle: () => void;
  onEdit: () => void;
  onDelete: () => void;
  onAddContract: () => void;
  onEditContract: (c: Contract) => void;
  onDeleteContract: (c: Contract) => void;
}

/** 출판사 한 줄: 계약 라벨, 계약 작품·계약일 요약, 펼치면 계약 목록 */
export default function PublisherCard({
  publisher: p,
  expanded,
  basisTitle,
  onToggle,
  onEdit,
  onDelete,
  onAddContract,
  onEditContract,
  onDeleteContract,
}: Props) {
  const active = p.contracts.filter((c) => c.contractStatus === 'ACTIVE');
  return (
    <li className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card">
      <div className="p-4 flex flex-wrap items-start gap-3">
        <button onClick={onToggle} className="mt-0.5 p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label={expanded ? '계약 목록 접기' : '계약 목록 펼치기'} aria-expanded={expanded}>
          {expanded ? <ChevronDown className="w-4 h-4" /> : <ChevronRight className="w-4 h-4" />}
        </button>
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-1.5">
            <h3 className="font-bold text-sm truncate" title={p.publisherName}>
              {p.publisherName}
            </h3>
            <span className={`text-[10px] font-bold px-1.5 py-0.5 rounded ${publisherLabelClass(p)}`}>{p.contractLabel}</span>
          </div>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 truncate">{p.email || '대표 이메일 없음'}</p>
          {active.length > 0 && (
            <ul className="mt-1.5 flex flex-wrap gap-1.5">
              {active.map((c) => (
                <li key={c.contractId} className="text-[11px] px-2 py-0.5 rounded-full bg-emerald-50 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-300">
                  {c.novelTitle}
                  {c.novelDeleted && ' (삭제됨)'} · {c.contractDate}
                </li>
              ))}
            </ul>
          )}
        </div>
        <div className="flex items-center gap-1.5 shrink-0">
          <Link
            to={`/mails?publisherId=${p.publisherId}`}
            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
            title="이 출판사의 메일 기록 보기"
          >
            <Mail className="w-3.5 h-3.5" /> 메일 {p.mailCount}
          </Link>
          <button onClick={onEdit} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="출판사 수정" title="출판사 수정">
            <Pencil className="w-3.5 h-3.5" />
          </button>
          <button onClick={onDelete} className="p-1.5 rounded-lg text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/50" aria-label="출판사 삭제" title="출판사 삭제">
            <Trash2 className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {expanded && (
        <div className="px-4 pb-4">
          <div className="rounded-xl border border-slate-200 dark:border-slate-800">
            <div className="px-3 py-2 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
              <span className="text-[11px] font-semibold text-slate-500 dark:text-slate-400">
                출판 계약 {p.contractCount}건{basisTitle ? ` · '${basisTitle}' 기준` : ''}
              </span>
              <button onClick={onAddContract} className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
                <Plus className="w-3.5 h-3.5" /> 계약 추가
              </button>
            </div>
            {p.contracts.length === 0 ? (
              <p className="px-3 py-4 text-xs text-slate-400 text-center">등록된 계약이 없습니다.</p>
            ) : (
              <ul className="divide-y divide-slate-100 dark:divide-slate-800">
                {p.contracts.map((c) => (
                  <li key={c.contractId} className="px-3 py-2.5 flex flex-wrap items-center gap-2 text-xs">
                    <span className={`shrink-0 text-[10px] font-bold px-1.5 py-0.5 rounded ${CONTRACT_STATUS_BADGE[c.contractStatus]}`}>
                      {CONTRACT_STATUS_LABEL[c.contractStatus] ?? c.contractStatus}
                    </span>
                    <span className={`font-semibold truncate min-w-0 flex-1 ${c.novelDeleted ? 'line-through text-slate-400' : ''}`} title={c.novelTitle}>
                      {c.novelTitle}
                      {c.novelDeleted && <span className="no-underline ml-1 text-[10px] text-slate-400">(삭제된 작품)</span>}
                    </span>
                    <span className="text-slate-500 dark:text-slate-400">배분율 {rateText(c.royaltyRate)}</span>
                    <span className="text-slate-500 dark:text-slate-400">계약일 {c.contractDate}</span>
                    {c.settlementCount > 0 && <span className="text-[10px] text-slate-400">정산 {c.settlementCount}건</span>}
                    <span className="flex gap-1">
                      <button onClick={() => onEditContract(c)} className="p-1 rounded hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="계약 수정" title="계약 수정">
                        <Pencil className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={() => onDeleteContract(c)}
                        disabled={c.settlementCount > 0}
                        className="p-1 rounded text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/50 disabled:opacity-30 disabled:cursor-not-allowed"
                        aria-label="계약 삭제"
                        title={c.settlementCount > 0 ? '정산 기록이 있어 삭제할 수 없습니다.' : '계약 삭제'}
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </li>
  );
}
