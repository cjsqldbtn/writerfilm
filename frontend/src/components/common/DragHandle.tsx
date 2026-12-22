import { useEffect, useRef, useState, type DragEvent, type KeyboardEvent } from 'react';
import { ArrowDown, ArrowLeft, ArrowRight, ArrowUp, GripVertical } from 'lucide-react';

interface Props {
  /** 스크린 리더용 이름 (예: '항목 순서 이동') */
  label: string;
  /** 키보드 이동 뒤 포커스를 되돌릴 고유 키 (목록 안에서 유일해야 함) */
  focusKey: string;
  axis?: 'x' | 'y';
  disabled?: boolean;
  /** 비활성 이유 (툴팁) */
  disabledReason?: string;
  canPrev: boolean;
  canNext: boolean;
  onPrev: () => void;
  onNext: () => void;
  /** useDragSort().handleProps(...) */
  dragProps: {
    draggable: boolean;
    onDragStart: (e: DragEvent<HTMLElement>) => void;
    onDragEnd: () => void;
  };
  className?: string;
}

/**
 * 드래그 손잡이. 마우스로 끌어서 순서를 바꾼다.
 * 드래그가 안 되는 환경(터치 기기, 키보드)을 위해 클릭하면 '위로/아래로' 메뉴가 열리고,
 * 손잡이에 포커스한 상태에서 Alt+방향키로도 한 칸씩 옮길 수 있다.
 */
export default function DragHandle({
  label,
  focusKey,
  axis = 'y',
  disabled = false,
  disabledReason,
  canPrev,
  canNext,
  onPrev,
  onNext,
  dragProps,
  className = '',
}: Props) {
  const [open, setOpen] = useState(false);
  const wrapRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    const close = (e: MouseEvent | TouchEvent) => {
      if (!wrapRef.current?.contains(e.target as Node)) setOpen(false);
    };
    document.addEventListener('mousedown', close);
    document.addEventListener('touchstart', close);
    return () => {
      document.removeEventListener('mousedown', close);
      document.removeEventListener('touchstart', close);
    };
  }, [open]);

  useEffect(() => {
    if (disabled) setOpen(false);
  }, [disabled]);

  // 순서가 바뀌면 DOM 노드가 이동하며 포커스를 잃으므로 렌더 뒤 다시 잡는다
  const refocus = () =>
    requestAnimationFrame(() =>
      document.querySelector<HTMLElement>(`[data-dnd-handle="${CSS.escape(focusKey)}"]`)?.focus(),
    );

  const step = (dir: -1 | 1) => {
    if (disabled) return;
    if (dir < 0 ? !canPrev : !canNext) return;
    if (dir < 0) onPrev();
    else onNext();
    refocus();
  };

  const onKeyDown = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key === 'Escape') return setOpen(false);
    if (!e.altKey && (e.key === 'Enter' || e.key === ' ')) {
      e.preventDefault();
      if (!disabled) setOpen((o) => !o);
      return;
    }
    if (!e.altKey) return;
    const prevKey = axis === 'x' ? 'ArrowLeft' : 'ArrowUp';
    const nextKey = axis === 'x' ? 'ArrowRight' : 'ArrowDown';
    if (e.key === prevKey || e.key === 'ArrowUp') {
      e.preventDefault();
      step(-1);
    } else if (e.key === nextKey || e.key === 'ArrowDown') {
      e.preventDefault();
      step(1);
    }
  };

  const PrevIcon = axis === 'x' ? ArrowLeft : ArrowUp;
  const NextIcon = axis === 'x' ? ArrowRight : ArrowDown;
  const prevText = axis === 'x' ? '앞으로 이동' : '위로 이동';
  const nextText = axis === 'x' ? '뒤로 이동' : '아래로 이동';
  const hint = disabled
    ? (disabledReason ?? '지금은 순서를 바꿀 수 없습니다.')
    : `끌어서 순서 변경 · 클릭하거나 Alt+${axis === 'x' ? '←/→' : '↑/↓'}로 한 칸 이동`;
  const menuBtn =
    'w-full flex items-center gap-2 px-3 py-1.5 text-xs text-left hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40 disabled:pointer-events-none';

  return (
    <div ref={wrapRef} className={`relative shrink-0 ${className}`}>
      {/* Firefox는 <button>에서 드래그가 시작되지 않아 div[role=button]을 쓴다 */}
      <div
        role="button"
        tabIndex={0}
        data-dnd-handle={focusKey}
        {...dragProps}
        onClick={() => !disabled && setOpen((o) => !o)}
        onKeyDown={onKeyDown}
        aria-disabled={disabled || undefined}
        aria-haspopup="menu"
        aria-expanded={open}
        aria-label={`${label} (Alt+방향키로 이동)`}
        title={hint}
        className={`p-0.5 rounded text-slate-400 hover:text-slate-700 hover:bg-slate-100 dark:hover:text-slate-200 dark:hover:bg-slate-800 focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500/60 ${
          disabled ? 'opacity-30 cursor-not-allowed' : 'cursor-grab active:cursor-grabbing'
        }`}
      >
        <GripVertical className="w-4 h-4" />
      </div>
      {open && (
        <div
          role="menu"
          className="absolute left-0 top-full mt-1 z-30 min-w-[7.5rem] py-1 rounded-lg bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 shadow-lg"
        >
          <button
            type="button"
            role="menuitem"
            disabled={!canPrev}
            onClick={() => {
              step(-1);
              setOpen(false);
            }}
            className={menuBtn}
          >
            <PrevIcon className="w-3.5 h-3.5" /> {prevText}
          </button>
          <button
            type="button"
            role="menuitem"
            disabled={!canNext}
            onClick={() => {
              step(1);
              setOpen(false);
            }}
            className={menuBtn}
          >
            <NextIcon className="w-3.5 h-3.5" /> {nextText}
          </button>
        </div>
      )}
    </div>
  );
}
