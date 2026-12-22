import { api } from './client';

/** 설계서 5.9 기본 카테고리 (CATEGORY는 자유 입력이며 이 목록은 추천값) */
export const DEFAULT_WORLD_CATEGORIES = [
  '국가 및 지역',
  '도시 및 장소',
  '종족',
  '세력 및 조직',
  '역사 및 연대표',
  '마법 및 능력 체계',
  '사회 및 문화',
  '주요 사건',
] as const;

/** 백엔드 VARCHAR2(BYTE) 제한 */
export const WORLD_LIMITS = {
  category: 50,
  title: 200,
  relationType: 50,
  contentLength: 200_000,
} as const;

export interface WorldSettingSummary {
  settingId: number;
  novelId: number;
  category: string;
  title: string;
  /** 본문 앞 200자 */
  contentPreview: string | null;
  relationCount: number;
}

export interface WorldRelation {
  relationId: number;
  sourceSettingId: number;
  sourceTitle: string;
  sourceCategory: string;
  targetSettingId: number;
  targetTitle: string;
  targetCategory: string;
  relationType: string;
}

export interface WorldSettingDetail {
  settingId: number;
  novelId: number;
  category: string;
  title: string;
  content: string | null;
  relations: WorldRelation[];
}

export interface WorldCategory {
  category: string;
  count: number;
}

export interface WorldSettingBody {
  category: string;
  title: string;
  content: string | null;
}

export const worldApi = {
  list: (novelId: number, params: { category?: string | null; keyword?: string | null } = {}) =>
    api
      .get<WorldSettingSummary[]>(`/novels/${novelId}/world-settings`, {
        params: { category: params.category || undefined, keyword: params.keyword || undefined },
      })
      .then((r) => r.data),
  categories: (novelId: number) => api.get<WorldCategory[]>(`/novels/${novelId}/world-categories`).then((r) => r.data),
  get: (settingId: number) => api.get<WorldSettingDetail>(`/world-settings/${settingId}`).then((r) => r.data),
  create: (novelId: number, body: WorldSettingBody) =>
    api.post<WorldSettingDetail>(`/novels/${novelId}/world-settings`, body).then((r) => r.data),
  update: (settingId: number, body: WorldSettingBody) =>
    api.put<WorldSettingDetail>(`/world-settings/${settingId}`, body).then((r) => r.data),
  remove: (settingId: number) => api.delete<void>(`/world-settings/${settingId}`),
  addRelation: (settingId: number, body: { targetSettingId: number; relationType: string }) =>
    api.post<WorldRelation>(`/world-settings/${settingId}/relations`, body).then((r) => r.data),
  removeRelation: (relationId: number) => api.delete<void>(`/world-relations/${relationId}`),
};
