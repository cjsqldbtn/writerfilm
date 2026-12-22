import axios from 'axios';
import { api, type ApiErrorBody } from './client';

export type NovelStatus = 'PLANNING' | 'WRITING' | 'PAUSED' | 'COMPLETED';

export const NOVEL_STATUS_LABEL: Record<NovelStatus, string> = {
  PLANNING: '기획',
  WRITING: '연재·집필중',
  PAUSED: '휴재',
  COMPLETED: '완결',
};

/** 백엔드 NovelDto */
export interface Novel {
  novelId: number;
  title: string;
  targetWordCount: number;
  deadline: string | null;
  status: NovelStatus;
  /** 작품 목록 표시 순서 (v4.5) */
  displayOrder: number;
  currentWordCount: number;
  chapterCount: number;
  progressRate: number | null;
}

export interface NovelRequest {
  title: string;
  targetWordCount: number;
  deadline: string | null;
  status?: NovelStatus;
}

export type ContractStatus = 'NEGOTIATING' | 'ACTIVE' | 'ENDED' | 'CANCELLED';

export const CONTRACT_STATUS_LABEL: Record<ContractStatus, string> = {
  NEGOTIATING: '협의 중',
  ACTIVE: '계약 중',
  ENDED: '계약 종료',
  CANCELLED: '계약 취소',
};

/** 백엔드 NovelContractDto - 작품 삭제 확인(409)에 함께 오는 출판 계약 요약 [N5] */
export interface NovelContract {
  contractId: number;
  publisherName: string;
  /** 'YYYY-MM-DD' */
  contractDate: string | null;
  contractStatus: ContractStatus | string;
}

/** 백엔드 NovelDeleteConflictResponse (409, code = CONTRACTS_EXIST) */
export interface NovelDeleteConflict {
  status: number;
  message: string;
  code: 'CONTRACTS_EXIST';
  contracts: NovelContract[];
}

/** 작품 삭제 오류가 '출판 계약 있음(확인 필요)' 409이면 응답 본문을, 아니면 null을 돌려준다 */
export function contractsConflict(error: unknown): NovelDeleteConflict | null {
  if (!axios.isAxiosError<ApiErrorBody>(error) || error.response?.status !== 409) return null;
  const body = error.response.data;
  if (body?.code !== 'CONTRACTS_EXIST') return null;
  return {
    status: body.status,
    message: body.message,
    code: 'CONTRACTS_EXIST',
    contracts: Array.isArray(body.contracts) ? (body.contracts as NovelContract[]) : [],
  };
}

export const novelApi = {
  list: () => api.get<Novel[]>('/novels').then((r) => r.data),
  get: (novelId: number) => api.get<Novel>(`/novels/${novelId}`).then((r) => r.data),
  create: (body: NovelRequest) => api.post<Novel>('/novels', body).then((r) => r.data),
  update: (novelId: number, body: NovelRequest) => api.put<Novel>(`/novels/${novelId}`, body).then((r) => r.data),
  /**
   * 작품 삭제(소프트 삭제, 집필 기록은 통계에 보존). 출판 계약이 있으면 confirm 없이는 409(CONTRACTS_EXIST)이므로
   * 사용자 확인 후 confirm=true로 다시 호출한다.
   */
  /** v4.5: 작품 목록 순서 변경 (회원의 전체 작품 ID를 원하는 순서로) */
  reorder: (novelIds: number[]) => api.put<Novel[]>('/novels/order', { novelIds }).then((r) => r.data),
  remove: (novelId: number, confirm = false) =>
    api.delete<void>(`/novels/${novelId}`, { params: confirm ? { confirm: true } : {} }),
};
