import { useMemo, useState, type FormEvent } from 'react';
import { RotateCcw, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  CONTRACT_STATUS_LABEL,
  SETTLEMENT_LIMITS,
  formatAmountInput,
  parseAmountInput,
  settlementApi,
  utf8Bytes,
  won,
  type ContractOption,
  type PaymentStatus,
  type Settlement,
  type SettlementInput,
} from '../../api/settlements';
import AmountInput from './AmountInput';

interface Props {
  contracts: ContractOption[];
  /** 수정할 정산 (없으면 새로 등록) */
  editing: Settlement | null;
  /** 새로 등록할 때 처음 넣어 둘 정산 월 (YYYY-MM) */
  defaultMonth: string;
  onClose: () => void;
  onSaved: (saved: Settlement) => void;
}

const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500 disabled:opacity-60';
const labelCls = 'block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5';

export function contractLabel(c: { publisherName: string; novelTitle: string; royaltyRate: number }): string {
  return `${c.publisherName} · ${c.novelTitle} (${Number(c.royaltyRate).toLocaleString('ko-KR', { maximumFractionDigits: 2 })}%)`;
}

const round2 = (n: number) => Math.round(n * 100) / 100;

/** 정산 등록·수정 폼 (설계서 5.11). 실수령액은 직접 고치기 전까지 총매출 − 공제액으로 채운다 */
export default function SettlementFormModal({ contracts, editing, defaultMonth, onClose, onSaved }: Props) {
  const [contractId, setContractId] = useState<number | ''>(
    editing?.contractId ?? (contracts.length === 1 ? contracts[0].contractId : ''),
  );
  const [month, setMonth] = useState(editing?.settlementMonth ?? defaultMonth);
  const [gross, setGross] = useState(formatAmountInput(editing?.grossAmount));
  const [deduction, setDeduction] = useState(editing ? formatAmountInput(editing.deductionAmount) : '0');
  const [net, setNet] = useState(formatAmountInput(editing?.netAmount));
  const [netTouched, setNetTouched] = useState(
    editing != null && round2(editing.grossAmount - editing.deductionAmount) !== round2(editing.netAmount),
  );
  const [status, setStatus] = useState<PaymentStatus>(editing?.paymentStatus ?? 'PENDING');
  const [dueDate, setDueDate] = useState(editing?.paymentDueDate ?? '');
  const [paidDate, setPaidDate] = useState(editing?.paidDate ?? '');
  const [memo, setMemo] = useState(editing?.memo ?? '');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const grossNum = parseAmountInput(gross);
  const deductionNum = deduction.trim() === '' ? 0 : parseAmountInput(deduction);
  const autoNet = grossNum != null && deductionNum != null ? round2(grossNum - deductionNum) : null;
  const netText = netTouched ? net : formatAmountInput(autoNet);
  const netNum = netTouched ? parseAmountInput(net, true) : autoNet;

  // 수정 중인 정산의 계약이 선택 목록에 없으면(작품 삭제 등) 현재 값으로 보여 준다
  const options = useMemo(() => {
    if (!editing || contracts.some((c) => c.contractId === editing.contractId)) return contracts;
    const current: ContractOption = {
      contractId: editing.contractId,
      publisherId: editing.publisherId,
      publisherName: editing.publisherName,
      novelId: editing.novelId,
      novelTitle: editing.novelDeleted ? `${editing.novelTitle} (삭제된 작품)` : editing.novelTitle,
      royaltyRate: editing.royaltyRate,
      contractStatus: editing.contractStatus,
      contractDate: '',
    };
    return [current, ...contracts];
  }, [contracts, editing]);
  const selected = options.find((c) => c.contractId === contractId) ?? null;

  const royaltyNet =
    selected && autoNet != null ? round2((autoNet * Number(selected.royaltyRate)) / 100) : null;
  const memoBytes = utf8Bytes(memo.trim());

  const validate = (): string | null => {
    if (contractId === '') return '계약을 선택하세요.';
    if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(month)) return '정산 월을 YYYY-MM 형식으로 입력하세요.';
    const y = Number(month.slice(0, 4));
    if (y < SETTLEMENT_LIMITS.yearMin || y > SETTLEMENT_LIMITS.yearMax)
      return `정산 연도는 ${SETTLEMENT_LIMITS.yearMin} ~ ${SETTLEMENT_LIMITS.yearMax} 사이여야 합니다.`;
    if (grossNum == null) return '총매출을 입력하세요.';
    if (deductionNum == null) return '공제액을 올바르게 입력하세요.';
    if (netNum == null) return '실수령액을 올바르게 입력하세요.';
    const max = SETTLEMENT_LIMITS.amountMax;
    if (grossNum > max || deductionNum > max || Math.abs(netNum) > max) return '금액이 너무 큽니다.';
    if (memoBytes > SETTLEMENT_LIMITS.memoMaxBytes) return '메모가 너무 깁니다.';
    return null;
  };

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const v = validate();
    if (v) {
      setError(v);
      return;
    }
    const input: SettlementInput = {
      contractId: contractId as number,
      settlementMonth: month,
      grossAmount: grossNum as number,
      deductionAmount: deductionNum as number,
      netAmount: netTouched ? netNum : null,
      paymentStatus: status,
      paymentDueDate: dueDate || null,
      paidDate: status === 'PAID' ? paidDate || null : null,
      memo: memo.trim() || null,
    };
    setSaving(true);
    setError(null);
    try {
      const saved = editing
        ? await settlementApi.update(editing.settlementId, input)
        : await settlementApi.create(input);
      onSaved(saved);
    } catch (err) {
      setError(errorMessage(err, '정산을 저장하지 못했습니다.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4"
      onClick={() => !saving && onClose()}
    >
      <form
        onSubmit={submit}
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-lg max-h-[92vh] flex flex-col bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <h3 className="font-bold text-sm">{editing ? '정산 수정' : '정산 등록'}</h3>
          <button
            type="button"
            onClick={onClose}
            disabled={saving}
            className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
            aria-label="닫기"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-4 overflow-y-auto">
          <div>
            <label className={labelCls} htmlFor="settle-contract">
              계약 (출판사 · 작품)
            </label>
            <select
              id="settle-contract"
              value={contractId}
              onChange={(e) => setContractId(e.target.value ? Number(e.target.value) : '')}
              className={inputCls}
              required
            >
              <option value="">계약을 선택하세요</option>
              {options.map((c) => (
                <option key={c.contractId} value={c.contractId}>
                  {contractLabel(c)}
                  {c.contractStatus !== 'ACTIVE' ? ` - ${CONTRACT_STATUS_LABEL[c.contractStatus] ?? c.contractStatus}` : ''}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className={labelCls} htmlFor="settle-month">
              정산 월
            </label>
            <input
              id="settle-month"
              type="month"
              value={month}
              onChange={(e) => setMonth(e.target.value)}
              placeholder="YYYY-MM"
              className={inputCls}
              required
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className={labelCls} htmlFor="settle-gross">
                총매출
              </label>
              <AmountInput id="settle-gross" value={gross} onChange={setGross} className={inputCls} placeholder="0" />
            </div>
            <div>
              <label className={labelCls} htmlFor="settle-deduction">
                공제액
              </label>
              <AmountInput
                id="settle-deduction"
                value={deduction}
                onChange={setDeduction}
                className={inputCls}
                placeholder="0"
              />
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="text-xs font-semibold text-slate-600 dark:text-slate-300" htmlFor="settle-net">
                실수령액
              </label>
              {netTouched ? (
                <button
                  type="button"
                  onClick={() => setNetTouched(false)}
                  className="inline-flex items-center gap-1 text-[11px] text-indigo-600 dark:text-indigo-400 hover:underline"
                >
                  <RotateCcw className="w-3 h-3" />
                  총매출 − 공제액으로 되돌리기
                </button>
              ) : (
                <span className="text-[11px] text-slate-400">총매출 − 공제액 자동 계산 (직접 고칠 수 있음)</span>
              )}
            </div>
            <AmountInput
              id="settle-net"
              value={netText}
              onChange={(t) => {
                setNet(t);
                setNetTouched(true);
              }}
              allowNegative
              className={inputCls}
              placeholder="0"
            />
            {selected && royaltyNet != null && (
              <p className="mt-1.5 text-[11px] text-slate-500 dark:text-slate-400">
                참고: (총매출 − 공제액) × 배분율 {Number(selected.royaltyRate)}% = {won(royaltyNet)}{' '}
                <button
                  type="button"
                  onClick={() => {
                    setNet(formatAmountInput(royaltyNet));
                    setNetTouched(true);
                  }}
                  className="ml-1 text-indigo-600 dark:text-indigo-400 font-semibold hover:underline"
                >
                  적용
                </button>
              </p>
            )}
          </div>

          <div>
            <span className={labelCls}>지급 상태</span>
            <div className="flex gap-2" role="radiogroup" aria-label="지급 상태">
              {(['PENDING', 'PAID'] as const).map((s) => (
                <button
                  key={s}
                  type="button"
                  role="radio"
                  aria-checked={status === s}
                  onClick={() => setStatus(s)}
                  className={`flex-1 px-3 py-2 rounded-lg text-xs font-semibold border ${
                    status === s
                      ? s === 'PAID'
                        ? 'border-emerald-500 bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300'
                        : 'border-amber-500 bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300'
                      : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                  }`}
                >
                  {s === 'PAID' ? '지급 완료' : '지급 예정'}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className={labelCls} htmlFor="settle-due">
                지급 예정일
              </label>
              <input
                id="settle-due"
                type="date"
                value={dueDate}
                onChange={(e) => setDueDate(e.target.value)}
                className={inputCls}
              />
            </div>
            <div>
              <label className={labelCls} htmlFor="settle-paid">
                지급일
              </label>
              <input
                id="settle-paid"
                type="date"
                value={status === 'PAID' ? paidDate : ''}
                onChange={(e) => setPaidDate(e.target.value)}
                disabled={status !== 'PAID'}
                className={inputCls}
              />
              <p className="mt-1 text-[11px] text-slate-400">
                {status === 'PAID' ? '비우면 오늘 날짜로 저장됩니다.' : '지급 완료일 때 입력합니다.'}
              </p>
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="text-xs font-semibold text-slate-600 dark:text-slate-300" htmlFor="settle-memo">
                메모
              </label>
              <span
                className={`text-[11px] ${memoBytes > SETTLEMENT_LIMITS.memoMaxBytes ? 'text-red-500' : 'text-slate-400'}`}
              >
                {memoBytes.toLocaleString('ko-KR')} / {SETTLEMENT_LIMITS.memoMaxBytes.toLocaleString('ko-KR')}바이트
              </span>
            </div>
            <textarea
              id="settle-memo"
              value={memo}
              onChange={(e) => setMemo(e.target.value)}
              rows={3}
              placeholder="공제 항목, 배분 방식 등"
              className={`${inputCls} resize-y`}
            />
          </div>

          {error && <p className="text-xs text-red-500">{error}</p>}
        </div>

        <div className="px-5 py-3 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
          <button
            type="button"
            onClick={onClose}
            disabled={saving}
            className="px-4 py-2 rounded-lg text-xs font-semibold bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 hover:bg-slate-200 dark:hover:bg-slate-700 disabled:opacity-50"
          >
            취소
          </button>
          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-sm transition-colors disabled:opacity-60 disabled:cursor-not-allowed"
          >
            {saving ? '저장 중…' : editing ? '수정' : '등록'}
          </button>
        </div>
      </form>
    </div>
  );
}
