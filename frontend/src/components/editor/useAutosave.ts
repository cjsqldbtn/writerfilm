import { useCallback, useEffect, useRef, useState } from 'react';
import { getHTMLFromFragment, type Editor } from '@tiptap/react';
import type { ChapterConflict, ChapterSaveResult } from '../../api/chapters';
import { getEditorSettings } from '../../lib/editorSettings';
import { AutosaveSession, type SaveStatus } from './autosave';

interface Options {
  editor: Editor | null;
  chapterId: number;
  /** 서버에서 받은 updatedAt (또는 복원한 임시 원고의 기준 토큰) */
  baseUpdatedAt: string;
  /** 서버 저장본 HTML. null이면 에디터 초기 내용을 저장본으로 본다 */
  savedContent: string | null;
  /** 임시 원고를 복원해 열었으면 true (열자마자 저장 대상) */
  restored: boolean;
  onSaved: (result: ChapterSaveResult, upToDate: boolean) => void;
}

/** 에디터와 AutosaveSession을 연결한다. 회차가 바뀌면(컴포넌트 재생성) 이전 세션은 남은 변경을 보내고 분리된다. */
export function useAutosave({ editor, chapterId, baseUpdatedAt, savedContent, restored, onSaved }: Options) {
  const [status, setStatus] = useState<SaveStatus>(restored ? 'dirty' : 'saved');
  const [message, setMessage] = useState<string | null>(null);
  const [conflict, setConflict] = useState<ChapterConflict | null>(null);
  const sessionRef = useRef<AutosaveSession | null>(null);
  const onSavedRef = useRef(onSaved);
  const initialRef = useRef({ baseUpdatedAt, savedContent, restored });

  useEffect(() => {
    onSavedRef.current = onSaved;
  }, [onSaved]);

  useEffect(() => {
    if (!editor) return;
    const init = initialRef.current;
    // 문서 노드는 불변이므로 참조만 보관하고, 저장 시점에만 HTML로 직렬화한다 (키 입력마다 직렬화하지 않음)
    let latestDoc = editor.state.doc;
    const schema = editor.schema;
    const getContent = () => getHTMLFromFragment(latestDoc.content, schema);

    const session = new AutosaveSession(
      chapterId,
      init.baseUpdatedAt,
      init.savedContent ?? getContent(),
      getContent,
      {
        status: (s, m) => {
          setStatus(s);
          setMessage(m);
          if (s !== 'conflict') setConflict(null);
        },
        saved: (r, upToDate) => onSavedRef.current(r, upToDate),
        conflict: (c) => setConflict(c),
      },
      // 환경 설정 > 자동 저장 설정 값을 입력마다 읽는다 (회차를 연 채로 바꿔도 다음 입력부터 적용)
      () => getEditorSettings().autosaveDelayMs,
    );
    sessionRef.current = session;
    if (init.restored) session.change();

    const onUpdate = () => {
      latestDoc = editor.state.doc;
      session.change();
    };
    const onOnline = () => session.retryNow();
    const onBeforeUnload = (e: BeforeUnloadEvent) => {
      if (!session.hasUnsaved()) return;
      session.emergencyDraft();
      session.flush(); // 최선 노력: 페이지가 닫히기 전에 요청이 끝나지 않을 수 있다
      e.preventDefault();
      e.returnValue = '';
    };
    editor.on('update', onUpdate);
    window.addEventListener('online', onOnline);
    window.addEventListener('beforeunload', onBeforeUnload);
    return () => {
      editor.off('update', onUpdate);
      window.removeEventListener('online', onOnline);
      window.removeEventListener('beforeunload', onBeforeUnload);
      session.detach();
      if (sessionRef.current === session) sessionRef.current = null;
    };
  }, [editor, chapterId]);

  const saveNow = useCallback(() => sessionRef.current?.flush(), []);

  /** 충돌 해결 (b) 내 버전으로 덮어쓰기 */
  const overwrite = useCallback(() => {
    if (!conflict) return;
    sessionRef.current?.resolveOverwrite(conflict.currentUpdatedAt);
    setConflict(null);
  }, [conflict]);

  /** 충돌 해결 (a) 로컬 변경 폐기 (이후 호출자가 서버 버전을 다시 불러온다) */
  const discard = useCallback(() => {
    sessionRef.current?.discard();
    setConflict(null);
  }, []);

  /** 버전 작업 전: 남은 변경을 저장하고 서버 본문의 수정 토큰을 받는다 (autosave.ts syncNow) */
  const syncNow = useCallback(async (): Promise<{ base: string } | { error: string }> => {
    const session = sessionRef.current;
    if (!session) return { error: '에디터가 아직 준비되지 않았습니다.' };
    return session.syncNow();
  }, []);

  return { status, message, conflict, saveNow, overwrite, discard, syncNow };
}
