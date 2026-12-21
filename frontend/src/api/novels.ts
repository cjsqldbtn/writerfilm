import { api } from './client';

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

export const novelApi = {
  list: () => api.get<Novel[]>('/novels').then((r) => r.data),
  get: (novelId: number) => api.get<Novel>(`/novels/${novelId}`).then((r) => r.data),
  create: (body: NovelRequest) => api.post<Novel>('/novels', body).then((r) => r.data),
  update: (novelId: number, body: NovelRequest) => api.put<Novel>(`/novels/${novelId}`, body).then((r) => r.data),
  remove: (novelId: number) => api.delete<void>(`/novels/${novelId}`),
};
