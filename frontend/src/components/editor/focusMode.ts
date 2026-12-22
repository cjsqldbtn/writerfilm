import { Extension, type Editor } from '@tiptap/react';
import { Plugin, PluginKey, type EditorState } from '@tiptap/pm/state';
import { Decoration, DecorationSet } from '@tiptap/pm/view';

/**
 * 집중 모드 (설계서 5.12): 커서가 있는 최상위 문단(블록)에 'focus-active' 클래스를 붙이고,
 * 에디터 루트에 'focus-mode' 클래스를 붙인다. 나머지 문단의 흐림 처리는 index.css에서 한다.
 *
 * 켜고 끄기는 트랜잭션 메타로만 바꾸므로 문서 내용·실행 취소 기록에는 영향이 없다.
 */
export const focusModeKey = new PluginKey<boolean>('focusMode');

const STORAGE_KEY = 'writerfilm.focusMode';

export const focusModeStorage = {
  get: (): boolean => {
    try {
      return localStorage.getItem(STORAGE_KEY) === '1';
    } catch {
      return false;
    }
  },
  set: (on: boolean) => {
    try {
      if (on) localStorage.setItem(STORAGE_KEY, '1');
      else localStorage.removeItem(STORAGE_KEY);
    } catch {
      // 저장소를 쓸 수 없으면 이 화면에서만 유지한다
    }
  },
};

function activeBlockDecorations(state: EditorState): DecorationSet {
  const { $from } = state.selection;
  if ($from.depth < 1) {
    // 문서 루트에 걸린 선택(예: 구분선 노드 선택)은 그 노드를 강조한다
    const node = state.selection.$from.nodeAfter;
    if (!node) return DecorationSet.empty;
    const pos = $from.pos;
    return DecorationSet.create(state.doc, [Decoration.node(pos, pos + node.nodeSize, { class: 'focus-active' })]);
  }
  const start = $from.before(1);
  const node = state.doc.nodeAt(start);
  if (!node) return DecorationSet.empty;
  return DecorationSet.create(state.doc, [Decoration.node(start, start + node.nodeSize, { class: 'focus-active' })]);
}

export interface FocusModeOptions {
  /** 에디터를 만들 때의 켜짐 여부 */
  initial: boolean;
}

export const FocusMode = Extension.create<FocusModeOptions>({
  name: 'focusMode',

  addOptions() {
    return { initial: false };
  },

  addProseMirrorPlugins() {
    const initial = this.options.initial;
    return [
      new Plugin<boolean>({
        key: focusModeKey,
        state: {
          init: () => initial,
          apply: (tr, value) => {
            const meta = tr.getMeta(focusModeKey) as boolean | undefined;
            return meta === undefined ? value : meta;
          },
        },
        props: {
          decorations(state) {
            return focusModeKey.getState(state) ? activeBlockDecorations(state) : null;
          },
          attributes(state): Record<string, string> {
            return focusModeKey.getState(state) ? { class: 'focus-mode' } : {};
          },
        },
      }),
    ];
  },
});

export function isFocusMode(editor: Editor): boolean {
  return !editor.isDestroyed && focusModeKey.getState(editor.state) === true;
}

export function setFocusMode(editor: Editor, on: boolean) {
  if (editor.isDestroyed) return;
  editor.view.dispatch(editor.state.tr.setMeta(focusModeKey, on).setMeta('addToHistory', false));
}
