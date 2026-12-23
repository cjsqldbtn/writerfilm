import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  BarChart3,
  BookOpen,
  Building2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Download,
  Filter,
  MinusCircle,
  Pencil,
  Plus,
  ReceiptText,
  Trash2,
  Wallet,
  Banknote,
} from 'lucide-react';
import { errorMessage } from '../api/client';
import {
  PAYMENT_STATUS_LABEL,
  SETTLEMENT_LIMITS,
  settlementApi,
  won,
  type ContractOption,
  type PaymentStatus,
  type Settlement,
  type SettlementFilter,
  type SettlementSummary,
} from '../api/settlements';
import { KpiCard, StateBox } from '../components/dashboard/Card';
import SettlementBarChart from '../components/settlement/SettlementBarChart';
import BreakdownList, { type BreakdownItem } from '../components/settlement/BreakdownList';
import UpcomingPayments from '../components/settlement/UpcomingPayments';
import SettlementFormModal from '../components/settlement/SettlementFormModal';

const inputCls =
  'px-2.5 py-1.5 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 text-xs focus:outline-none focus:border-indigo-400';
const primaryBtn =
  'inline-flex items-center justify-center gap-1.5 px-3.5 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold shadow-sm transition-colors disabled:opacity-60 disabled:cursor-not-allowed';
const secondaryBtn =
  'inline-flex items-center justify-center gap-1.5 px-3.5 py-2 rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 text-xs font-semibold hover:bg-slate-200 dark:hover:bg-slate-700 disabled:opacity-60 disabled:cursor-not-allowed';

const pad2 = (n: number) => String(n).padStart(2, '0');

/** 출판사별 정산 관리 (설계서 5.11) */
export default function SettlementsPage() {
  const thisYear = new Date().getFullYear();
  const [year, setYear] = useState(thisYear);
  const [month, setMonth] = useState<number | null>(null);
  const [publisherId, setPublisherId] = useState<number | null>(null);
  const [novelId, setNovelId] = useState<number | null>(null);
  const [status, setStatus] = useState<PaymentStatus | null>(null);

  const [contracts, setContracts] = useState<ContractOption[] | null>(null);
  const [summary, setSummary] = useState<SettlementSummary | null>(null);
  const [rows, setRows] = useState<Settlement[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [listLoading, setListLoading] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [downloading, setDownloading] = useState(false);
  const [form, setForm] = useState<{ editing: Settlement | null } | null>(null);

  const filter: SettlementFilter = useMemo(
    () => ({ year, month, publisherId, novelId, status }),
    [year, month, publisherId, novelId, status],
  );

  const loadContracts = useCallback(async () => {
    try {
      setContracts(await settlementApi.contractOptions());
    } catch (e) {
      setLoadError(errorMessage(e, '계약 목록을 불러오지 못했습니다.'));
    }
  }, []);

  const summaryReq = useRef(0);
  const loadSummary = useCallback(async () => {
    const id = ++summaryReq.current;
    try {
      const s = await settlementApi.summary(year);
      if (id === summaryReq.current) setSummary(s);
    } catch (e) {
      if (id === summaryReq.current) setLoadError(errorMessage(e, '정산 통계를 불러오지 못했습니다.'));
    }
  }, [year]);

  /** 늦게 도착한 이전 조건의 응답은 무시한다 */
  const listReq = useRef(0);
  const loadList = useCallback(async () => {
    const id = ++listReq.current;
    setListLoading(true);
    try {
      const list = await settlementApi.list(filter);
      if (id === listReq.current) setRows(list);
    } catch (e) {
      if (id === listReq.current) setLoadError(errorMessage(e, '정산 내역을 불러오지 못했습니다.'));
    } finally {
      if (id === listReq.current) setListLoading(false);
    }
  }, [filter]);

  useEffect(() => {
    loadContracts();
  }, [loadContracts]);
  useEffect(() => {
    loadSummary();
  }, [loadSummary]);
  useEffect(() => {
    loadList();
  }, [loadList]);

  const reloadAll = () => {
    setLoadError(null);
    loadContracts();
    loadSummary();
    loadList();
  };

  /** 저장·삭제·상태 변경 뒤 통계와 목록을 함께 새로 고친다 */
  const refreshData = () => {
    loadSummary();
    loadList();
  };

  // 필터 선택지: 계약 목록 + 이 연도 통계(삭제된 작품의 정산 포함)
  const publisherOptions = useMemo(() => {
    const map = new Map<number, string>();
    contracts?.forEach((c) => map.set(c.publisherId, c.publisherName));
    summary?.byPublisher.forEach((p) => map.set(p.publisherId, p.publisherName));
    return [...map.entries()].map(([id, name]) => ({ id, name })).sort((a, b) => a.name.localeCompare(b.name));
  }, [contracts, summary]);
  const novelOptions = useMemo(() => {
    const map = new Map<number, string>();
    contracts?.forEach((c) => map.set(c.novelId, c.novelTitle));
    summary?.byNovel.forEach((n) => map.set(n.novelId, n.novelDeleted ? `${n.novelTitle} (삭제됨)` : n.novelTitle));
    return [...map.entries()].map(([id, name]) => ({ id, name })).sort((a, b) => a.name.localeCompare(b.name));
  }, [contracts, summary]);

  const publisherItems = useMemo<BreakdownItem[]>(
    () => (summary?.byPublisher ?? []).map((p) => ({ ...p, id: p.publisherId, label: p.publisherName })),
    [summary],
  );
  const novelItems = useMemo<BreakdownItem[]>(
    () =>
      (summary?.byNovel ?? []).map((n) => ({
        ...n,
        id: n.novelId,
        label: n.novelTitle,
        badge: n.novelDeleted ? '삭제된 작품' : undefined,
      })),
    [summary],
  );

  const list = useMemo(() => rows ?? [], [rows]);
  const listTotals = useMemo(
    () =>
      list.reduce(
        (t, r) => ({
          gross: t.gross + r.grossAmount,
          deduction: t.deduction + r.deductionAmount,
          net: t.net + r.netAmount,
        }),
        { gross: 0, deduction: 0, net: 0 },
      ),
    [list],
  );

  const filtersActive = month != null || publisherId != null || novelId != null || status != null;
  const clearFilters = () => {
    setMonth(null);
    setPublisherId(null);
    setNovelId(null);
    setStatus(null);
  };

  const togglePaid = async (id: number, next: PaymentStatus) => {
    setBusyId(id);
    setActionError(null);
    try {
      await settlementApi.changeStatus(id, next);
      refreshData();
    } catch (e) {
      setActionError(errorMessage(e, '지급 상태를 바꾸지 못했습니다.'));
    } finally {
      setBusyId(null);
    }
  };

  const remove = async (s: Settlement) => {
    if (!window.confirm(`${s.settlementMonth} ${s.publisherName} · ${s.novelTitle} 정산 내역을 삭제할까요?`)) return;
    setBusyId(s.settlementId);
    setActionError(null);
    try {
      await settlementApi.remove(s.settlementId);
      refreshData();
    } catch (e) {
      setActionError(errorMessage(e, '정산 내역을 삭제하지 못했습니다.'));
    } finally {
      setBusyId(null);
    }
  };

  const download = async () => {
    setDownloading(true);
    setActionError(null);
    try {
      await settlementApi.downloadExcel(filter);
    } catch (e) {
      setActionError(errorMessage(e, '엑셀 파일을 내려받지 못했습니다.'));
    } finally {
      setDownloading(false);
    }
  };

  const defaultMonth = `${year}-${pad2(month ?? (year === thisYear ? new Date().getMonth() + 1 : 1))}`;
  const noContracts = contracts != null && contracts.length === 0;
  const years = useMemo(() => {
    const out: number[] = [];
    for (let y = Math.min(SETTLEMENT_LIMITS.yearMax, thisYear + 1); y >= Math.max(SETTLEMENT_LIMITS.yearMin, thisYear - 10); y--)
      out.push(y);
    if (!out.includes(year)) out.push(year);
    return out.sort((a, b) => b - a);
  }, [thisYear, year]);

  if (loadError && (contracts == null || summary == null || rows == null)) {
    return (
      <div className="p-4 lg:p-7 max-w-6xl mx-auto">
        <StateBox error={loadError} onRetry={reloadAll} />
      </div>
    );
  }
  if (contracts == null || summary == null || rows == null) {
    return (
      <div className="p-4 lg:p-7 max-w-6xl mx-auto">
        <StateBox loading />
      </div>
    );
  }

  return (
    <div className="p-4 lg:p-7 space-y-5 max-w-6xl mx-auto">
      {/* 연도 · 필터 · 작업 */}
      <div className="p-4 sm:p-5 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-3">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-wrap items-end gap-3">
            <div className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
              <span>정산 연도</span>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => setYear((y) => Math.max(SETTLEMENT_LIMITS.yearMin, y - 1))}
                  className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
                  aria-label="이전 연도"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
                <select
                  value={year}
                  onChange={(e) => setYear(Number(e.target.value))}
                  className={`${inputCls} font-bold`}
                  aria-label="정산 연도"
                >
                  {years.map((y) => (
                    <option key={y} value={y}>
                      {y}년
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  onClick={() => setYear((y) => Math.min(SETTLEMENT_LIMITS.yearMax, y + 1))}
                  className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
                  aria-label="다음 연도"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
              </div>
            </div>
            <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
              <span className="flex items-center gap-1">
                <Filter className="w-3.5 h-3.5" />월
              </span>
              <select
                value={month ?? ''}
                onChange={(e) => setMonth(e.target.value ? Number(e.target.value) : null)}
                className={inputCls}
              >
                <option value="">전체</option>
                {Array.from({ length: 12 }, (_, i) => i + 1).map((m) => (
                  <option key={m} value={m}>
                    {m}월
                  </option>
                ))}
              </select>
            </label>
            <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
              <span>출판사</span>
              <select
                value={publisherId ?? ''}
                onChange={(e) => setPublisherId(e.target.value ? Number(e.target.value) : null)}
                className={`${inputCls} min-w-32 max-w-48`}
              >
                <option value="">전체 출판사</option>
                {publisherOptions.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
              <span>작품</span>
              <select
                value={novelId ?? ''}
                onChange={(e) => setNovelId(e.target.value ? Number(e.target.value) : null)}
                className={`${inputCls} min-w-32 max-w-56`}
              >
                <option value="">전체 작품</option>
                {novelOptions.map((n) => (
                  <option key={n.id} value={n.id}>
                    {n.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="flex flex-col gap-1 text-[11px] text-slate-500 dark:text-slate-400">
              <span>지급 상태</span>
              <select
                value={status ?? ''}
                onChange={(e) => setStatus((e.target.value || null) as PaymentStatus | null)}
                className={inputCls}
              >
                <option value="">전체</option>
                <option value="PENDING">지급 예정</option>
                <option value="PAID">지급 완료</option>
              </select>
            </label>
            {filtersActive && (
              <button type="button" onClick={clearFilters} className="pb-1.5 text-xs text-indigo-600 dark:text-indigo-400 hover:underline">
                필터 초기화
              </button>
            )}
          </div>
          <div className="flex flex-wrap gap-2">
            <button type="button" onClick={download} disabled={downloading} className={secondaryBtn}>
              <Download className="w-3.5 h-3.5" />
              {downloading ? '내려받는 중…' : '엑셀 다운로드'}
            </button>
            <button type="button" onClick={() => setForm({ editing: null })} disabled={noContracts} className={primaryBtn}>
              <Plus className="w-3.5 h-3.5" />
              정산 등록
            </button>
          </div>
        </div>
        {(actionError ?? loadError) && (
          <p className="text-xs text-red-500">
            {actionError ?? loadError}{' '}
            {!actionError && (
              <button type="button" onClick={reloadAll} className="underline">
                다시 시도
              </button>
            )}
          </p>
        )}
      </div>

      {noContracts && (
        <div className="p-4 sm:p-5 rounded-2xl border border-dashed border-indigo-300 dark:border-indigo-800 bg-indigo-50/60 dark:bg-indigo-950/30 text-sm space-y-1">
          <p className="font-semibold text-indigo-700 dark:text-indigo-300">정산을 등록하려면 먼저 출판 계약이 필요합니다.</p>
          <p className="text-xs text-slate-600 dark:text-slate-400">
            계약은{' '}
            <Link to="/publishers" className="text-indigo-600 dark:text-indigo-400 font-semibold underline">
              출판사 · 계약
            </Link>{' '}
            화면에서 등록합니다. 계약별 수익 배분율을 함께 입력해 두면 정산 입력 시 참고할 수 있습니다.
          </p>
        </div>
      )}

      {/* 연간 합계 */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
        <KpiCard label={`${summary.year}년 총매출`} icon={Banknote} tone="indigo" value={won(summary.totals.gross)} sub={`${summary.totals.count}건`} />
        <KpiCard label="공제 합계" icon={MinusCircle} tone="rose" value={won(summary.totals.deduction)} />
        <KpiCard
          label="실수령 합계"
          icon={Wallet}
          tone="emerald"
          value={won(summary.totals.net)}
          sub={`지급 완료 ${won(summary.totals.paidNet)}`}
        />
        <KpiCard label="지급 예정 금액" icon={Clock} tone="amber" value={won(summary.totals.pendingNet)} />
      </div>

      {/* 월별 그래프 */}
      <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-4">
        <h3 className="font-bold text-base flex items-center gap-2">
          <BarChart3 className="w-4 h-4 text-indigo-600" />
          {summary.year}년 월별 실수령액
          <span className="text-[11px] font-normal text-slate-400">(정산 월 기준)</span>
        </h3>
        <SettlementBarChart year={summary.year} months={summary.months} selectedMonth={month} onSelectMonth={setMonth} />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        <BreakdownList
          title="출판사별 수익"
          icon={Building2}
          items={publisherItems}
          selectedId={publisherId}
          onSelect={setPublisherId}
          emptyText={`${summary.year}년 정산 내역이 없습니다.`}
        />
        <BreakdownList
          title="작품별 수익"
          icon={BookOpen}
          items={novelItems}
          selectedId={novelId}
          onSelect={setNovelId}
          emptyText={`${summary.year}년 정산 내역이 없습니다.`}
        />
        <UpcomingPayments items={summary.upcoming} busyId={busyId} onMarkPaid={(id) => togglePaid(id, 'PAID')} />
      </div>

      {/* 정산 내역 표 */}
      <div className="p-4 sm:p-6 rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-card space-y-4">
        <h3 className="font-bold text-base flex items-center gap-2">
          <ReceiptText className="w-4 h-4 text-indigo-600" />
          정산 내역
          <span className="text-[11px] font-normal text-slate-400">
            {year}년{month != null ? ` ${month}월` : ''} · {list.length}건
          </span>
        </h3>
        {list.length === 0 ? (
          <p className="py-8 text-center text-xs text-slate-400">
            {filtersActive ? '조건에 맞는 정산 내역이 없습니다.' : `${year}년 정산 내역이 없습니다.`}
          </p>
        ) : (
          <div className={`overflow-x-auto max-h-[560px] overflow-y-auto transition-opacity ${listLoading ? 'opacity-50' : ''}`}>
            <table className="w-full min-w-[920px] text-xs text-left border-collapse">
              <thead className="sticky top-0 bg-white dark:bg-slate-900 z-10">
                <tr className="border-b border-slate-200 dark:border-slate-800 text-slate-400">
                  <th className="py-2.5 font-semibold">정산 월</th>
                  <th className="py-2.5 font-semibold">출판사 · 작품</th>
                  <th className="py-2.5 font-semibold text-right">배분율</th>
                  <th className="py-2.5 font-semibold text-right">총매출</th>
                  <th className="py-2.5 font-semibold text-right">공제액</th>
                  <th className="py-2.5 font-semibold text-right">실수령액</th>
                  <th className="py-2.5 font-semibold text-center">지급 상태</th>
                  <th className="py-2.5 font-semibold text-center">예정일 / 지급일</th>
                  <th className="py-2.5 font-semibold text-right">관리</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {list.map((r) => {
                  const busy = busyId === r.settlementId;
                  const paid = r.paymentStatus === 'PAID';
                  return (
                    <tr key={r.settlementId} className="align-top">
                      <td className="py-3 font-semibold whitespace-nowrap">{r.settlementMonth}</td>
                      <td className="py-3 pr-2 max-w-64">
                        <p className="font-semibold truncate">{r.publisherName}</p>
                        <p className={`truncate ${r.novelDeleted ? 'text-slate-400' : 'text-slate-500 dark:text-slate-400'}`}>
                          {r.novelTitle}
                          {r.novelDeleted && ' (삭제된 작품)'}
                        </p>
                        {r.memo && (
                          <p className="mt-0.5 text-[11px] text-slate-400 truncate" title={r.memo}>
                            {r.memo}
                          </p>
                        )}
                      </td>
                      <td className="py-3 text-right whitespace-nowrap">{Number(r.royaltyRate)}%</td>
                      <td className="py-3 text-right whitespace-nowrap">{won(r.grossAmount)}</td>
                      <td className="py-3 text-right whitespace-nowrap text-rose-500">{won(r.deductionAmount)}</td>
                      <td className={`py-3 text-right whitespace-nowrap font-bold ${r.netAmount < 0 ? 'text-rose-500' : ''}`}>
                        {won(r.netAmount)}
                      </td>
                      <td className="py-3 text-center">
                        <button
                          type="button"
                          onClick={() => togglePaid(r.settlementId, paid ? 'PENDING' : 'PAID')}
                          disabled={busy}
                          title={paid ? '누르면 지급 예정으로 되돌립니다' : '누르면 오늘 날짜로 지급 완료 처리합니다'}
                          className={`px-2 py-1 rounded-md text-[11px] font-semibold whitespace-nowrap disabled:opacity-50 ${
                            paid
                              ? 'bg-emerald-50 dark:bg-emerald-950 text-emerald-700 dark:text-emerald-400 hover:bg-emerald-100 dark:hover:bg-emerald-900'
                              : 'bg-amber-50 dark:bg-amber-950 text-amber-700 dark:text-amber-400 hover:bg-amber-100 dark:hover:bg-amber-900'
                          }`}
                        >
                          {PAYMENT_STATUS_LABEL[r.paymentStatus]}
                        </button>
                      </td>
                      <td className="py-3 text-center whitespace-nowrap text-slate-500 dark:text-slate-400">
                        <p>{r.paymentDueDate ?? '-'}</p>
                        <p className={paid ? 'text-emerald-600 dark:text-emerald-400' : ''}>{r.paidDate ?? '-'}</p>
                      </td>
                      <td className="py-3 text-right whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => setForm({ editing: r })}
                          disabled={busy}
                          className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
                          aria-label="수정"
                          title="수정"
                        >
                          <Pencil className="w-3.5 h-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => remove(r)}
                          disabled={busy}
                          className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950 disabled:opacity-50"
                          aria-label="삭제"
                          title="삭제"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
              <tfoot className="sticky bottom-0 bg-slate-50 dark:bg-slate-850">
                <tr className="border-t-2 border-slate-200 dark:border-slate-700 font-bold">
                  <td className="py-3 px-1" colSpan={3}>
                    합계 ({list.length}건)
                  </td>
                  <td className="py-3 text-right whitespace-nowrap">{won(listTotals.gross)}</td>
                  <td className="py-3 text-right whitespace-nowrap text-rose-500">{won(listTotals.deduction)}</td>
                  <td className="py-3 text-right whitespace-nowrap">{won(listTotals.net)}</td>
                  <td colSpan={3} />
                </tr>
              </tfoot>
            </table>
          </div>
        )}
      </div>

      {form && (
        <SettlementFormModal
          contracts={contracts}
          editing={form.editing}
          defaultMonth={defaultMonth}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null);
            refreshData();
          }}
        />
      )}
    </div>
  );
}
