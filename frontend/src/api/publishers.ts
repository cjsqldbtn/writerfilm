import { api } from './client';

/** PUBLISHER_CONTRACT.CONTRACT_STATUS */
export type ContractStatus = 'NEGOTIATING' | 'ACTIVE' | 'ENDED' | 'CANCELLED';

export const CONTRACT_STATUSES: ContractStatus[] = ['NEGOTIATING', 'ACTIVE', 'ENDED', 'CANCELLED'];

export const CONTRACT_STATUS_LABEL: Record<ContractStatus, string> = {
  NEGOTIATING: '협의중',
  ACTIVE: '유효',
  ENDED: '종료',
  CANCELLED: '취소',
};

/** 계약 상태 분류 / 필터 (설계서 5.10): ACTIVE = 협의중·유효 계약 있음, ENDED = 종료·취소뿐, NONE = 계약 없음 */
export type ContractState = 'ACTIVE' | 'ENDED' | 'NONE';
export type ContractFilter = 'ALL' | ContractState;

export const CONTRACT_FILTER_LABEL: Record<ContractFilter, string> = {
  ALL: '전체',
  ACTIVE: '계약 진행·유효',
  ENDED: '계약 종료',
  NONE: '미계약',
};

/** 백엔드 ContractDto */
export interface Contract {
  contractId: number;
  publisherId: number;
  publisherName: string;
  novelId: number;
  novelTitle: string;
  /** 작품이 삭제됨 (계약 기록은 보존) */
  novelDeleted: boolean;
  royaltyRate: number;
  /** 'YYYY-MM-DD' */
  contractDate: string;
  contractStatus: ContractStatus;
  /** 정산 기록 수 (있으면 삭제 불가) */
  settlementCount: number;
}

/** 백엔드 PublisherDto */
export interface Publisher {
  publisherId: number;
  publisherName: string;
  email: string | null;
  /** 메일 기록 수 (출판사 삭제 시 함께 삭제) */
  mailCount: number;
  contractCount: number;
  contractState: ContractState;
  /** '계약 출판사' 라벨 (유효 계약 있음) */
  contracted: boolean;
  contractLabel: string;
  contracts: Contract[];
}

export interface PublisherInput {
  publisherName: string;
  email: string | null;
}

export interface ContractInput {
  publisherId: number;
  novelId: number;
  royaltyRate: number;
  contractDate: string;
  contractStatus: ContractStatus;
}

/** 백엔드 검증과 같은 제한 (VARCHAR2 바이트 기준) */
export const PUBLISHER_NAME_MAX_BYTES = 150;
export const EMAIL_MAX_BYTES = 200;
export const EMAIL_PATTERN =
  /^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$/;

export const utf8Bytes = (v: string) => new TextEncoder().encode(v).length;

export const publisherApi = {
  list: (params: { novelId?: number | null; contractFilter?: ContractFilter } = {}) =>
    api
      .get<Publisher[]>('/publishers', {
        params: {
          novelId: params.novelId ?? undefined,
          contractFilter: params.contractFilter && params.contractFilter !== 'ALL' ? params.contractFilter : undefined,
        },
      })
      .then((r) => r.data),
  create: (body: PublisherInput) => api.post<Publisher>('/publishers', body).then((r) => r.data),
  update: (publisherId: number, body: PublisherInput) =>
    api.put<Publisher>(`/publishers/${publisherId}`, body).then((r) => r.data),
  remove: (publisherId: number) => api.delete<void>(`/publishers/${publisherId}`),
};

export const contractApi = {
  list: (params: { publisherId?: number; novelId?: number } = {}) =>
    api.get<Contract[]>('/contracts', { params }).then((r) => r.data),
  create: (body: ContractInput) => api.post<Contract>('/contracts', body).then((r) => r.data),
  update: (contractId: number, body: ContractInput) =>
    api.put<Contract>(`/contracts/${contractId}`, body).then((r) => r.data),
  remove: (contractId: number) => api.delete<void>(`/contracts/${contractId}`),
};
