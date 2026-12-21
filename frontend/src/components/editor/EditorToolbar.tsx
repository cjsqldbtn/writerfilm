import type { ReactNode } from 'react';
import { useEditorState, type Editor } from '@tiptap/react';
import {
  Bold, Heading1, Heading2, Heading3, Italic, List, ListOrdered, Minus, Pilcrow, Quote, Redo2, Strikethrough,
  Underline, Undo2, type LucideIcon,
} from 'lucide-react';

function ToolButton({
  icon: Icon, label, active = false, disabled = false, onClick,
}: { icon: LucideIcon; label: string; active?: boolean; disabled?: boolean; onClick: () => void }) {
  return (
    <button
      type="button"
      title={label}
      aria-label={label}
      aria-pressed={active}
      disabled={disabled}
      // 마우스 클릭으로 에디터 포커스(선택 영역)를 잃지 않도록
      onMouseDown={(e) => e.preventDefault()}
      onClick={onClick}
      className={`p-1.5 rounded-md transition-colors disabled:opacity-30 disabled:cursor-not-allowed ${
        active
          ? 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300'
          : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
      }`}
    >
      <Icon className="w-3.5 h-3.5" />
    </button>
  );
}

function Group({ children }: { children: ReactNode }) {
  return <div className="flex items-center gap-0.5 pr-1.5 mr-0.5 border-r border-slate-200 dark:border-slate-800 last:border-r-0">{children}</div>;
}

/** TipTap 서식 툴바 (단축키는 StarterKit 기본: Ctrl+B/I/U, Ctrl+Shift+S/X, Ctrl+Alt+1~3, Ctrl+Z/Y 등) */
export default function EditorToolbar({ editor }: { editor: Editor }) {
  const s = useEditorState({
    editor,
    selector: ({ editor: e }) => ({
      bold: e.isActive('bold'),
      italic: e.isActive('italic'),
      underline: e.isActive('underline'),
      strike: e.isActive('strike'),
      h1: e.isActive('heading', { level: 1 }),
      h2: e.isActive('heading', { level: 2 }),
      h3: e.isActive('heading', { level: 3 }),
      paragraph: e.isActive('paragraph'),
      blockquote: e.isActive('blockquote'),
      bulletList: e.isActive('bulletList'),
      orderedList: e.isActive('orderedList'),
      canUndo: e.can().undo(),
      canRedo: e.can().redo(),
    }),
  });
  const chain = () => editor.chain().focus();

  return (
    <div className="flex flex-wrap items-center gap-y-1">
      <Group>
        <ToolButton icon={Undo2} label="실행 취소 (Ctrl+Z)" disabled={!s.canUndo} onClick={() => chain().undo().run()} />
        <ToolButton icon={Redo2} label="다시 실행 (Ctrl+Shift+Z)" disabled={!s.canRedo} onClick={() => chain().redo().run()} />
      </Group>
      <Group>
        <ToolButton icon={Bold} label="굵게 (Ctrl+B)" active={s.bold} onClick={() => chain().toggleBold().run()} />
        <ToolButton icon={Italic} label="기울임 (Ctrl+I)" active={s.italic} onClick={() => chain().toggleItalic().run()} />
        <ToolButton icon={Underline} label="밑줄 (Ctrl+U)" active={s.underline} onClick={() => chain().toggleUnderline().run()} />
        <ToolButton icon={Strikethrough} label="취소선 (Ctrl+Shift+S)" active={s.strike} onClick={() => chain().toggleStrike().run()} />
      </Group>
      <Group>
        <ToolButton icon={Pilcrow} label="본문" active={s.paragraph} onClick={() => chain().setParagraph().run()} />
        <ToolButton icon={Heading1} label="제목 1" active={s.h1} onClick={() => chain().toggleHeading({ level: 1 }).run()} />
        <ToolButton icon={Heading2} label="제목 2" active={s.h2} onClick={() => chain().toggleHeading({ level: 2 }).run()} />
        <ToolButton icon={Heading3} label="제목 3" active={s.h3} onClick={() => chain().toggleHeading({ level: 3 }).run()} />
      </Group>
      <Group>
        <ToolButton icon={Quote} label="인용" active={s.blockquote} onClick={() => chain().toggleBlockquote().run()} />
        <ToolButton icon={Minus} label="구분선" onClick={() => chain().setHorizontalRule().run()} />
        <ToolButton icon={List} label="글머리 목록" active={s.bulletList} onClick={() => chain().toggleBulletList().run()} />
        <ToolButton icon={ListOrdered} label="번호 목록" active={s.orderedList} onClick={() => chain().toggleOrderedList().run()} />
      </Group>
    </div>
  );
}
