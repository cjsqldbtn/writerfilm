import { api } from './client';

/** 백엔드 ChapterSummaryDto (updatedAt은 자동 저장 충돌 감지 토큰. 받은 문자열을 그대로 돌려보내야 한다) */
export interface ChapterSummary {
  chapterId: number;
  novelId: number;
  chapterNo: number;
  title: string;
  wordCount: number;
  updatedAt: string;
}

export interface ChapterDetail extends ChapterSummary {
  content: string | null;
}

export interface ChapterSaveResult {
  chapterId: number;
  wordCount: number;
  updatedAt: string;
}

/** 자동 저장 409 응답 본문 (ChapterConflictResponse) */
export interface ChapterConflict {
  status: 409;
  message: string;
  chapterId: number;
  currentUpdatedAt: string;
  currentWordCount: number;
}

export const chapterApi = {
  list: (novelId: number) => api.get<ChapterSummary[]>(`/novels/${novelId}/chapters`).then((r) => r.data),
  create: (novelId: number, body: { title: string; content?: string }) =>
    api.post<ChapterDetail>(`/novels/${novelId}/chapters`, body).then((r) => r.data),
  reorder: (novelId: number, chapterIds: number[]) =>
    api.put<ChapterSummary[]>(`/novels/${novelId}/chapters/order`, { chapterIds }).then((r) => r.data),
  get: (chapterId: number) => api.get<ChapterDetail>(`/chapters/${chapterId}`).then((r) => r.data),
  rename: (chapterId: number, title: string) =>
    api.put<ChapterSummary>(`/chapters/${chapterId}`, { title }).then((r) => r.data),
  /** 자동 저장. baseUpdatedAt이 서버 값과 다르면 409(ChapterConflict) */
  saveContent: (chapterId: number, content: string, baseUpdatedAt: string) =>
    api.put<ChapterSaveResult>(`/chapters/${chapterId}/content`, { content, baseUpdatedAt }).then((r) => r.data),
  remove: (chapterId: number) => api.delete<void>(`/chapters/${chapterId}`),
};
