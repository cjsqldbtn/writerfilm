import { api } from './client';

/** 스토리 항목 유형 (STORYBOARD_ITEM.ITEM_TYPE) */
export type StoryboardItemType = 'EVENT' | 'FORESHADOW' | 'PAYOFF' | 'CHARACTER' | 'ETC';
/** 진행 상태 (STORYBOARD_ITEM.STATUS) */
export type StoryboardItemStatus = 'PLANNED' | 'IN_PROGRESS' | 'DONE';
/** 항목-회차 연결 역할 (STORYBOARD_ITEM_CHAPTER.LINK_ROLE) */
export type StoryboardLinkRole = 'SETUP' | 'CLUE' | 'PAYOFF' | 'RELATED';
/** 항목 간 관계 유형 (STORYBOARD_ITEM_RELATION.RELATION_TYPE), 출발 → 대상 */
export type StoryboardRelationType = 'CLUE' | 'PAYOFF' | 'RESOLUTION';

export const ITEM_TYPE_LABEL: Record<StoryboardItemType, string> = {
  EVENT: '사건',
  FORESHADOW: '복선',
  PAYOFF: '회수',
  CHARACTER: '인물 변화',
  ETC: '기타',
};

export const ITEM_STATUS_LABEL: Record<StoryboardItemStatus, string> = {
  PLANNED: '기획',
  IN_PROGRESS: '진행 중',
  DONE: '완료',
};

export const LINK_ROLE_LABEL: Record<StoryboardLinkRole, string> = {
  SETUP: '설정',
  CLUE: '단서',
  PAYOFF: '회수',
  RELATED: '관련 회차',
};

export const RELATION_TYPE_LABEL: Record<StoryboardRelationType, string> = {
  CLUE: '설정 → 단서',
  PAYOFF: '단서 → 회수',
  RESOLUTION: '설정 → 회수',
};

export interface ItemChapterLink {
  itemId: number;
  chapterId: number;
  chapterNo: number;
  chapterTitle: string;
  linkRole: StoryboardLinkRole;
  createdAt: string;
}

export interface StoryboardItem {
  itemId: number;
  novelId: number;
  storyboardChapterId: number;
  storyboardChapterTitle: string;
  storyboardChapterOrder: number;
  itemType: StoryboardItemType;
  title: string;
  content: string;
  status: StoryboardItemStatus;
  needsCheck: boolean;
  displayOrder: number;
  links: ItemChapterLink[];
}

export interface StoryboardChapter {
  storyboardChapterId: number;
  novelId: number;
  chapterOrder: number;
  title: string;
  items: StoryboardItem[];
}

export interface StoryboardBoard {
  novelId: number;
  needsCheckOnly: boolean;
  totalItemCount: number;
  needsCheckCount: number;
  chapters: StoryboardChapter[];
}

export interface RelationEnd {
  itemId: number;
  title: string;
  itemType: StoryboardItemType;
  status: StoryboardItemStatus;
  needsCheck: boolean;
  storyboardChapterId: number;
  storyboardChapterTitle: string;
}

export interface StoryboardRelation {
  relationId: number;
  relationType: StoryboardRelationType;
  source: RelationEnd;
  target: RelationEnd;
}

export interface StoryboardItemDetail extends StoryboardItem {
  relations: StoryboardRelation[];
}

/** 원고 회차에 연결된 항목 (에디터 패널용) */
export interface ChapterStoryboardItem {
  linkRole: StoryboardLinkRole;
  item: StoryboardItem;
}

export interface StoryboardItemInput {
  itemType: StoryboardItemType;
  title: string;
  content?: string;
  status?: StoryboardItemStatus;
  needsCheck?: boolean;
}

export const storyboardApi = {
  board: (novelId: number, needsCheckOnly = false) =>
    api
      .get<StoryboardBoard>(`/novels/${novelId}/storyboard`, { params: { needsCheckOnly } })
      .then((r) => r.data),
  needsCheck: (novelId: number) =>
    api.get<StoryboardItem[]>(`/novels/${novelId}/storyboard/needs-check`).then((r) => r.data),

  // 챕터
  createChapter: (novelId: number, title: string) =>
    api.post<StoryboardChapter>(`/novels/${novelId}/storyboard/chapters`, { title }).then((r) => r.data),
  renameChapter: (storyboardChapterId: number, title: string) =>
    api.put<StoryboardChapter>(`/storyboard/chapters/${storyboardChapterId}`, { title }).then((r) => r.data),
  removeChapter: (storyboardChapterId: number) => api.delete<void>(`/storyboard/chapters/${storyboardChapterId}`),
  reorderChapters: (novelId: number, storyboardChapterIds: number[]) =>
    api
      .put<StoryboardChapter[]>(`/novels/${novelId}/storyboard/chapters/order`, { storyboardChapterIds })
      .then((r) => r.data),

  // 항목
  getItem: (itemId: number) => api.get<StoryboardItemDetail>(`/storyboard/items/${itemId}`).then((r) => r.data),
  createItem: (storyboardChapterId: number, body: StoryboardItemInput) =>
    api.post<StoryboardItem>(`/storyboard/chapters/${storyboardChapterId}/items`, body).then((r) => r.data),
  updateItem: (itemId: number, body: StoryboardItemInput) =>
    api.put<StoryboardItem>(`/storyboard/items/${itemId}`, body).then((r) => r.data),
  setNeedsCheck: (itemId: number, needsCheck: boolean) =>
    api.put<StoryboardItem>(`/storyboard/items/${itemId}/needs-check`, { needsCheck }).then((r) => r.data),
  moveItem: (itemId: number, storyboardChapterId: number) =>
    api.put<StoryboardItem>(`/storyboard/items/${itemId}/move`, { storyboardChapterId }).then((r) => r.data),
  removeItem: (itemId: number) => api.delete<void>(`/storyboard/items/${itemId}`),
  reorderItems: (storyboardChapterId: number, itemIds: number[]) =>
    api
      .put<StoryboardItem[]>(`/storyboard/chapters/${storyboardChapterId}/items/order`, { itemIds })
      .then((r) => r.data),

  // 원고 회차 연결
  link: (itemId: number, chapterId: number, linkRole: StoryboardLinkRole) =>
    api.post<ItemChapterLink[]>(`/storyboard/items/${itemId}/chapters`, { chapterId, linkRole }).then((r) => r.data),
  changeLinkRole: (itemId: number, chapterId: number, linkRole: StoryboardLinkRole) =>
    api.put<ItemChapterLink[]>(`/storyboard/items/${itemId}/chapters/${chapterId}`, { linkRole }).then((r) => r.data),
  unlink: (itemId: number, chapterId: number) =>
    api.delete<ItemChapterLink[]>(`/storyboard/items/${itemId}/chapters/${chapterId}`).then((r) => r.data),
  /** 원고 회차에 연결된 스토리 항목 (확인 필요 먼저) */
  itemsForChapter: (chapterId: number) =>
    api.get<ChapterStoryboardItem[]>(`/chapters/${chapterId}/storyboard-items`).then((r) => r.data),

  // 항목 간 관계
  relations: (novelId: number) =>
    api.get<StoryboardRelation[]>(`/novels/${novelId}/storyboard/relations`).then((r) => r.data),
  createRelation: (
    novelId: number,
    body: { sourceItemId: number; targetItemId: number; relationType: StoryboardRelationType },
  ) => api.post<StoryboardRelation>(`/novels/${novelId}/storyboard/relations`, body).then((r) => r.data),
  removeRelation: (relationId: number) => api.delete<void>(`/storyboard/relations/${relationId}`),
};
