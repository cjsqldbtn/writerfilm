/** 서버에 저장하지 못한 원고를 회차별로 localStorage에 보관한다 (설계서 5.2 오프라인 임시 저장). */
export interface ChapterDraft {
  /** 에디터 HTML */
  content: string;
  /** 이 원고가 기반으로 삼은 서버 updatedAt (받은 문자열 그대로) */
  baseUpdatedAt: string;
  /** 임시 저장 시각 (ISO) */
  savedAt: string;
}

const key = (chapterId: number) => `writerfilm.draft.${chapterId}`;

export const draftStorage = {
  get(chapterId: number): ChapterDraft | null {
    try {
      const raw = localStorage.getItem(key(chapterId));
      if (!raw) return null;
      const v = JSON.parse(raw) as Partial<ChapterDraft>;
      if (typeof v.content !== 'string' || typeof v.baseUpdatedAt !== 'string' || typeof v.savedAt !== 'string') {
        return null;
      }
      return { content: v.content, baseUpdatedAt: v.baseUpdatedAt, savedAt: v.savedAt };
    } catch {
      return null;
    }
  },

  save(chapterId: number, content: string, baseUpdatedAt: string): void {
    const draft: ChapterDraft = { content, baseUpdatedAt, savedAt: new Date().toISOString() };
    try {
      localStorage.setItem(key(chapterId), JSON.stringify(draft));
    } catch {
      // 저장 공간 부족 등: 임시 저장은 최선 노력
    }
  },

  remove(chapterId: number): void {
    try {
      localStorage.removeItem(key(chapterId));
    } catch {
      // 무시
    }
  },
};
