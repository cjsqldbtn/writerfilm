import axios from 'axios';
import { api, errorMessage } from './client';

/** WRITING_VERSION.VERSION_TYPE (설계서 5.5) */
export type VersionType = 'AUTO' | 'MANUAL' | 'RESTORE';

export const VERSION_TYPE_LABEL: Record<VersionType, string> = {
  AUTO: '자동',
  MANUAL: '수동',
  RESTORE: '복원',
};

/** 백엔드 VersionSummaryDto (본문 제외) */
export interface VersionSummary {
  versionId: number;
  chapterId: number;
  novelId: number;
  versionType: VersionType;
  versionMemo: string | null;
  wordCount: number;
  createdAt: string;
}

export interface VersionDetail extends VersionSummary {
  content: string;
}

export interface VersionRestoreResult {
  chapterId: number;
  wordCount: number;
  /** 복원 후 회차 수정 토큰 */
  updatedAt: string;
  /** 현재 본문과 같아 바뀌지 않았으면 false */
  changed: boolean;
  /** 복원 직전 본문을 보관한 자동 버전 */
  backupVersion: VersionSummary | null;
  restoreVersion: VersionSummary | null;
}

/** 버전 작업 오류 문구: API 오류는 서버 메시지, 자동 저장 동기화 실패(Error)는 그 메시지 */
export function versionErrorText(err: unknown, fallback: string): string {
  if (!axios.isAxiosError(err) && err instanceof Error && err.message) return err.message;
  return errorMessage(err, fallback);
}

export const versionApi = {
  /** 회차 버전 목록 (최신순) */
  list: (chapterId: number) => api.get<VersionSummary[]>(`/chapters/${chapterId}/versions`).then((r) => r.data),
  get: (versionId: number) => api.get<VersionDetail>(`/versions/${versionId}`).then((r) => r.data),
  /** 수동 버전: 서버에 저장된 현재 본문을 남긴다. baseUpdatedAt이 서버 값과 다르면 409(ChapterConflict) */
  create: (chapterId: number, body: { memo?: string | null; baseUpdatedAt?: string }) =>
    api.post<VersionSummary>(`/chapters/${chapterId}/versions`, body).then((r) => r.data),
  updateMemo: (versionId: number, memo: string | null) =>
    api.put<VersionSummary>(`/versions/${versionId}`, { memo }).then((r) => r.data),
  /** 수동·복원 버전만 삭제 가능 (자동 버전은 400) */
  remove: (versionId: number) => api.delete<void>(`/versions/${versionId}`),
  /** 복원. baseUpdatedAt이 서버 값과 다르면 409(ChapterConflict) */
  restore: (versionId: number, baseUpdatedAt: string, memo?: string | null) =>
    api.post<VersionRestoreResult>(`/versions/${versionId}/restore`, { baseUpdatedAt, memo }).then((r) => r.data),
};
