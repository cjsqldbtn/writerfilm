import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { novelApi, type Novel } from '../api/novels';
import { errorMessage } from '../api/client';

const SELECTED_KEY = 'writerfilm.selectedNovelId';

interface NovelState {
  novels: Novel[];
  /** 사이드바에서 선택한 '현재 작품' (없으면 null) */
  selected: Novel | null;
  select: (novelId: number | null) => void;
  /** 작품 생성·수정·삭제·원고 저장 뒤 호출해 목록(진행률 등)을 갱신한다 */
  reload: () => Promise<void>;
  /** 순서 변경 등으로 받은 목록을 바로 반영한다 (낙관적 반영·되돌리기용) */
  replace: (novels: Novel[]) => void;
  /** 첫 목록 조회가 끝났는지 (성공 또는 실패). false인 동안 빈 목록은 '작품 없음'이 아니다 */
  loaded: boolean;
  /** 마지막 목록 조회 실패 메시지 (성공하면 null) */
  error: string | null;
}

const NovelContext = createContext<NovelState | null>(null);

export function NovelProvider({ children }: { children: ReactNode }) {
  const [novels, setNovels] = useState<Novel[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(() => {
    const v = localStorage.getItem(SELECTED_KEY);
    return v ? Number(v) : null;
  });

  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const reload = useCallback(async () => {
    try {
      setNovels(await novelApi.list());
      setError(null);
    } catch (err) {
      setError(errorMessage(err, '작품 목록을 불러오지 못했습니다.'));
      throw err;
    } finally {
      setLoaded(true);
    }
  }, []);

  useEffect(() => {
    reload().catch(() => undefined);
  }, [reload]);

  const select = useCallback((novelId: number | null) => {
    setSelectedId(novelId);
    if (novelId == null) localStorage.removeItem(SELECTED_KEY);
    else localStorage.setItem(SELECTED_KEY, String(novelId));
  }, []);

  // 선택한 작품이 없거나 삭제되었으면 첫 작품을 선택
  const selected = novels.find((n) => n.novelId === selectedId) ?? novels[0] ?? null;

  return <NovelContext.Provider value={{ novels, selected, select, reload, replace: setNovels, loaded, error }}>{children}</NovelContext.Provider>;
}

export function useNovels() {
  const ctx = useContext(NovelContext);
  if (!ctx) throw new Error('useNovels must be used within NovelProvider');
  return ctx;
}
