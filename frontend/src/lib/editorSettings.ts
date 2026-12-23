import { useEffect, useSyncExternalStore, type CSSProperties } from 'react';
import { errorMessage, tokenStore } from '../api/client';
import {
  DEFAULT_EDITOR_SETTINGS, FONT_STACK, editorSettingsApi, type EditorSettings,
} from '../api/editorSettings';

/**
 * 에디터·자동 저장 설정 공유 저장소 (모듈 단위 캐시 + 훅). Provider 없이 어느 화면에서든 같은 값을 읽는다.
 * - 처음 쓰는 화면이 서버에서 한 번 불러오고, 이후에는 캐시를 쓴다 (로그인 계정이 바뀌면 다시 불러온다).
 * - 불러오기 전이나 실패했을 때는 기본값(기존 에디터 모습)을 쓴다.
 * - 계정 화면에서 저장하면 열린 에디터에도 바로 반영된다.
 */
export interface EditorSettingsState {
  settings: EditorSettings;
  status: 'idle' | 'loading' | 'ready' | 'error';
  error: string | null;
}

let state: EditorSettingsState = { settings: DEFAULT_EDITOR_SETTINGS, status: 'idle', error: null };
/** 현재 값을 불러온 로그인 토큰 (다른 계정으로 다시 로그인하면 다시 불러온다) */
let loadedToken: string | null = null;
let inflight: Promise<void> | null = null;
const listeners = new Set<() => void>();

function setState(next: EditorSettingsState) {
  state = next;
  listeners.forEach((l) => l());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/** 현재 설정 (렌더링 밖, 예: 자동 저장 타이머에서 읽는다) */
export function getEditorSettings(): EditorSettings {
  return state.settings;
}

/** 서버 값 불러오기. 이미 이 계정 값을 불러왔으면 아무것도 하지 않는다 (force면 다시) */
export function loadEditorSettings(force = false): Promise<void> {
  const token = tokenStore.get();
  if (!token) return Promise.resolve();
  if (inflight) return inflight;
  if (!force && loadedToken === token && state.status === 'ready') return Promise.resolve();
  setState({ ...state, status: 'loading', error: null });
  const p = editorSettingsApi
    .get()
    .then((settings) => {
      loadedToken = token;
      setState({ settings: normalize(settings), status: 'ready', error: null });
    })
    .catch((err) => {
      loadedToken = null;
      setState({ ...state, status: 'error', error: errorMessage(err, '에디터 설정을 불러오지 못했습니다.') });
    })
    .finally(() => {
      if (inflight === p) inflight = null;
    });
  inflight = p;
  return p;
}

/** 저장하고 공유 값을 바꾼다 (실패하면 예외, 공유 값은 그대로) */
export async function saveEditorSettings(next: EditorSettings): Promise<EditorSettings> {
  const saved = normalize(await editorSettingsApi.update(next));
  loadedToken = tokenStore.get();
  setState({ settings: saved, status: 'ready', error: null });
  return saved;
}

/** 다른 경로(백업 복원 등)로 서버 값이 바뀌었을 때 다시 불러온다 */
export function invalidateEditorSettings(): Promise<void> {
  return loadEditorSettings(true);
}

/** 설정 상태를 구독한다. 처음 쓰일 때 서버에서 불러온다. */
export function useEditorSettings(): EditorSettingsState {
  const snapshot = useSyncExternalStore(subscribe, () => state);
  useEffect(() => {
    void loadEditorSettings();
  }, []);
  return snapshot;
}

/** 서버 값의 숫자 표현(BigDecimal 문자열 등)을 숫자로 맞춘다 */
function normalize(s: EditorSettings): EditorSettings {
  return {
    fontFamily: s.fontFamily in FONT_STACK ? s.fontFamily : DEFAULT_EDITOR_SETTINGS.fontFamily,
    fontSize: Number(s.fontSize) || DEFAULT_EDITOR_SETTINGS.fontSize,
    lineHeight: Number(s.lineHeight) || DEFAULT_EDITOR_SETTINGS.lineHeight,
    editorWidth: Number(s.editorWidth) || DEFAULT_EDITOR_SETTINGS.editorWidth,
    autosaveDelayMs: Number(s.autosaveDelayMs) || DEFAULT_EDITOR_SETTINGS.autosaveDelayMs,
  };
}

/**
 * 원고 본문 영역에 넣을 스타일: 글꼴·글자 크기·기본 줄 간격은 상속되고, 문단 줄 간격은 index.css의
 * `.tiptap p { line-height: var(--editor-line-height, 1.9) }`가 CSS 변수로 읽는다.
 */
export function editorTextStyle(s: EditorSettings): CSSProperties {
  return {
    fontFamily: FONT_STACK[s.fontFamily],
    fontSize: `${s.fontSize}px`,
    lineHeight: s.lineHeight,
    ['--editor-font-family' as string]: FONT_STACK[s.fontFamily],
    ['--editor-font-size' as string]: `${s.fontSize}px`,
    ['--editor-line-height' as string]: String(s.lineHeight),
  };
}

// 로그아웃(토큰 만료) 시 캐시를 비워 다음 계정이 이전 계정 값을 보지 않게 한다
if (typeof window !== 'undefined') {
  window.addEventListener('auth:expired', () => {
    loadedToken = null;
    setState({ settings: DEFAULT_EDITOR_SETTINGS, status: 'idle', error: null });
  });
}
