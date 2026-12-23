import { useState, type FormEvent } from 'react';
import { errorMessage } from '../../api/client';
import type { Novel } from '../../api/novels';
import {
  CONTRACT_STATUSES,
  CONTRACT_STATUS_LABEL,
  contractApi,
  type Contract,
  type ContractStatus,
  type Publisher,
} from '../../api/publishers';
import { ymd } from '../../lib/format';
import ModalShell from './ModalShell';
import { inputCls, labelCls } from './publisherUi';

interface Props {
  publisher: Pick<Publisher, 'publisherId' | 'publisherName'>;
  /** 수정할 계약 (없으면 새 계약) */
  contract: Contract | null;
  novels: Novel[];
  defaultNovelId: number | null;
  onClose: () => void;
  onSaved: (c: Contract) => void;
}

export default function ContractFormModal({ publisher, contract, novels, defaultNovelId, onClose, onSaved }: Props) {
  const [novelId, setNovelId] = useState<string>(String(contract?.novelId ?? defaultNovelId ?? novels[0]?.novelId ?? ''));
  const [rate, setRate] = useState(contract ? String(contract.royaltyRate) : '');
  const [date, setDate] = useState(contract?.contractDate ?? ymd(new Date()));
  const [status, setStatus] = useState<ContractStatus>(contract?.contractStatus ?? 'NEGOTIATING');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // 삭제된 작품에 걸린 기존 계약이면 그 작품도 선택지에 남긴다
  const keepDeleted = contract && !novels.some((n) => n.novelId === contract.novelId);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!novelId) return setError('작품을 선택해 주세요.');
    const r = Number(rate);
    if (rate.trim() === '' || !Number.isFinite(r) || r < 0 || r > 100) return setError('수익 배분율은 0 ~ 100% 사이여야 합니다.');
    if (!/^\d+(\.\d{1,2})?$/.test(rate.trim())) return setError('수익 배분율은 소수 둘째 자리까지 입력할 수 있습니다.');
    if (!date) return setError('계약일을 입력해 주세요.');
    setBusy(true);
    setError(null);
    try {
      const body = { publisherId: publisher.publisherId, novelId: Number(novelId), royaltyRate: r, contractDate: date, contractStatus: status };
      onSaved(contract ? await contractApi.update(contract.contractId, body) : await contractApi.create(body));
    } catch (err) {
      setError(errorMessage(err, '계약을 저장하지 못했습니다.'));
      setBusy(false);
    }
  };

  return (
    <ModalShell title={`${publisher.publisherName} · ${contract ? '계약 수정' : '계약 추가'}`} onClose={onClose} onSubmit={submit} busy={busy} error={error}>
      <label className="block">
        <span className={labelCls}>작품</span>
        <select value={novelId} onChange={(e) => setNovelId(e.target.value)} className={inputCls}>
          {novels.length === 0 && !keepDeleted && <option value="">작품이 없습니다</option>}
          {keepDeleted && contract && <option value={contract.novelId}>{contract.novelTitle} (삭제된 작품)</option>}
          {novels.map((n) => (
            <option key={n.novelId} value={n.novelId}>
              {n.title}
            </option>
          ))}
        </select>
      </label>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <label className="block">
          <span className={labelCls}>수익 배분율 (%)</span>
          <input type="number" min={0} max={100} step={0.01} value={rate} onChange={(e) => setRate(e.target.value)} className={inputCls} placeholder="예: 70" />
        </label>
        <label className="block">
          <span className={labelCls}>계약일</span>
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className={inputCls} />
        </label>
      </div>
      <fieldset>
        <legend className={labelCls}>계약 상태</legend>
        <div className="flex flex-wrap gap-1.5">
          {CONTRACT_STATUSES.map((s) => (
            <button
              key={s}
              type="button"
              onClick={() => setStatus(s)}
              aria-pressed={status === s}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold border ${
                status === s
                  ? 'bg-indigo-600 border-indigo-600 text-white'
                  : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
              }`}
            >
              {CONTRACT_STATUS_LABEL[s]}
            </button>
          ))}
        </div>
        <p className="mt-1.5 text-[11px] text-slate-400">'계약 중'인 계약이 있으면 출판사에 '계약 출판사' 라벨이 표시됩니다.</p>
      </fieldset>
    </ModalShell>
  );
}
