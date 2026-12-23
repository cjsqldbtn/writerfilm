import axios from 'axios';
import { api, type ApiErrorBody } from './client';
import { fileNameFromDisposition } from './export';

/** 지급 상태 (SETTLEMENT.PAYMENT_STATUS) */
export type PaymentStatus = 'PENDING' | 'PAID';

export const PAYMENT_STATUS_LABEL: Record<PaymentStatus, string> = {
  PENDING: '지급 예정',
  PAID: '지급 완료',
};

export type ContractStatus = 'NEGOTIATING' | 'ACTIVE' | 'ENDED' | 'CANCELLED';

export const CONTRACT_STATUS_LABEL: Record<ContractStatus, string> = {
  NEGOTIATING: '협의중',
  ACTIVE: '유효',
  ENDED: '종료',
  CANCELLED: '취소',
};

/** GET /api/settlements/contract-options (삭제되지 않은 작품의 계약) */
export interface ContractOption {
  contractId: number;
  publisherId: number;
  publisherName: string;
  novelId: number;
  novelTitle: string;
  royaltyRate: number;
  contractStatus: ContractStatus;
  contractDate: string;
}

/** 백엔드 SettlementRequest */
export interface SettlementInput {
  contractId: number;
  /** YYYY-MM */
  settlementMonth: string;
  grossAmount: number;
  deductionAmount: number;
  /** null이면 서버가 총매출 − 공제액으로 계산 */
  netAmount: number | null;
  paymentStatus: PaymentStatus;
  paymentDueDate: string | null;
  /** PAID인데 비우면 서버가 오늘로, PENDING이면 비움 */
  paidDate: string | null;
  memo: string | null;
}

/** 백엔드 SettlementDto */
export interface Settlement {
  settlementId: number;
  contractId: number;
  settlementMonth: string;
  grossAmount: number;
  deductionAmount: number;
  netAmount: number;
  paymentStatus: PaymentStatus;
  paymentDueDate: string | null;
  paidDate: string | null;
  memo: string | null;
  publisherId: number;
  publisherName: string;
  novelId: number;
  novelTitle: string;
  novelDeleted: boolean;
  royaltyRate: number;
  contractStatus: ContractStatus;
}

export interface AmountTotals {
  gross: number;
  deduction: number;
  net: number;
  paidNet: number;
  pendingNet: number;
  count: number;
}

export interface MonthTotals extends AmountTotals {
  /** 1~12 */
  month: number;
}

export interface PublisherTotals extends AmountTotals {
  publisherId: number;
  publisherName: string;
}

export interface NovelTotals extends AmountTotals {
  novelId: number;
  novelTitle: string;
  novelDeleted: boolean;
}

export interface UpcomingPayment {
  settlementId: number;
  settlementMonth: string;
  publisherId: number;
  publisherName: string;
  novelId: number;
  novelTitle: string;
  netAmount: number;
  paymentDueDate: string;
  /** 0 = 오늘, 음수 = 지남 */
  daysUntilDue: number;
  overdue: boolean;
}

/** GET /api/settlements/summary?year= (정산 월의 연도 기준) */
export interface SettlementSummary {
  year: number;
  totals: AmountTotals;
  /** 항상 12개 */
  months: MonthTotals[];
  byPublisher: PublisherTotals[];
  byNovel: NovelTotals[];
  /** 연도와 관계없이 지급 예정일이 지났거나 30일 안인 지급 예정 건 */
  upcoming: UpcomingPayment[];
}

export interface SettlementFilter {
  year?: number | null;
  month?: number | null;
  publisherId?: number | null;
  novelId?: number | null;
  status?: PaymentStatus | null;
}

/** SettlementRules와 같은 제한 */
export const SETTLEMENT_LIMITS = {
  amountMax: 9_999_999_999_999.99,
  memoMaxBytes: 2000,
  yearMin: 1990,
  yearMax: 2100,
} as const;

function params(f: SettlementFilter): Record<string, string | number> {
  const p: Record<string, string | number> = {};
  if (f.year != null) p.year = f.year;
  if (f.year != null && f.month != null) p.month = f.month;
  if (f.publisherId != null) p.publisherId = f.publisherId;
  if (f.novelId != null) p.novelId = f.novelId;
  if (f.status) p.status = f.status;
  return p;
}

/** responseType 'blob'으로 받은 오류 응답 본문(JSON)을 errorMessage가 읽을 수 있는 형태로 바꾼다 */
async function unwrapBlobError(error: unknown): Promise<never> {
  if (axios.isAxiosError(error) && error.response?.data instanceof Blob) {
    try {
      error.response.data = JSON.parse(await error.response.data.text()) as ApiErrorBody;
    } catch {
      error.response.data = undefined;
    }
  }
  throw error;
}

function triggerDownload(blob: Blob, fileName: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  a.style.display = 'none';
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export const settlementApi = {
  contractOptions: () => api.get<ContractOption[]>('/settlements/contract-options').then((r) => r.data),
  list: (f: SettlementFilter) => api.get<Settlement[]>('/settlements', { params: params(f) }).then((r) => r.data),
  summary: (year: number) =>
    api.get<SettlementSummary>('/settlements/summary', { params: { year } }).then((r) => r.data),
  create: (input: SettlementInput) => api.post<Settlement>('/settlements', input).then((r) => r.data),
  update: (id: number, input: SettlementInput) => api.put<Settlement>(`/settlements/${id}`, input).then((r) => r.data),
  /** 지급 상태만 변경 (PAID: 지급일 비우면 오늘, PENDING: 지급일 비움) */
  changeStatus: (id: number, paymentStatus: PaymentStatus, paidDate: string | null = null) =>
    api.put<Settlement>(`/settlements/${id}/payment-status`, { paymentStatus, paidDate }).then((r) => r.data),
  remove: (id: number) => api.delete(`/settlements/${id}`).then(() => undefined),
  /** 엑셀(XLSX) 다운로드. 반환값은 저장한 파일명 */
  downloadExcel: async (f: SettlementFilter): Promise<string> => {
    try {
      const res = await api.get<Blob>('/settlements/export', { params: params(f), responseType: 'blob' });
      const fallback = f.year != null ? `정산_${f.year}.xlsx` : '정산.xlsx';
      const fileName = fileNameFromDisposition(res.headers['content-disposition'] as string | undefined) ?? fallback;
      triggerDownload(res.data, fileName);
      return fileName;
    } catch (error) {
      return unwrapBlobError(error);
    }
  },
};

/** 원화 표시: 1,000,000원 (소수는 반올림) */
export const won = (n: number | null | undefined) =>
  n == null ? '-' : `${Math.round(n).toLocaleString('ko-KR')}원`;

/** 입력란 표시용 천 단위 구분 (소수 둘째 자리까지 유지) */
export function formatAmountInput(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '';
  return n.toLocaleString('ko-KR', { maximumFractionDigits: 2 });
}

/** '1,000,000' → 1000000, 빈 값·잘못된 값은 null. 음수 허용 여부는 allowNegative */
export function parseAmountInput(s: string, allowNegative = false): number | null {
  const cleaned = s.replace(/[,\s원]/g, '');
  if (cleaned === '' || cleaned === '-') return null;
  const re = allowNegative ? /^-?\d+(\.\d{0,2})?$/ : /^\d+(\.\d{0,2})?$/;
  if (!re.test(cleaned)) return null;
  return Number(cleaned);
}

/** UTF-8 바이트 수 (서버 ByteLength와 같은 기준) */
export const utf8Bytes = (s: string) => new TextEncoder().encode(s).length;
