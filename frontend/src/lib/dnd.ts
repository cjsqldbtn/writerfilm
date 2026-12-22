import { useCallback, useEffect, useRef, useState, type DragEvent } from 'react';

/**
 * 네이티브 HTML5 드래그 앤 드롭 정렬 도우미 (외부 라이브러리 없음).
 *
 * - 손잡이(handleProps)만 draggable로 두고, 드래그 이미지는 가장 가까운 행([data-dnd-row])으로 지정한다.
 *   행 안의 입력칸 텍스트 선택이 드래그와 충돌하지 않는다.
 * - 행(rowProps)은 포인터가 앞/뒤 절반 중 어디에 있는지로 삽입 위치를 정한다.
 * - 그룹(container)은 빈 목록이나 목록 끝으로 놓을 때 쓴다. 그룹이 여러 개면 그룹 사이 이동이 된다.
 * - 같은 화면에 훅 인스턴스가 여러 개 있어도 자기 드래그가 아니면 이벤트를 무시한다 (중첩 가능).
 *
 * 모바일 브라우저는 HTML5 DnD를 지원하지 않으므로 화면에서는 DragHandle의 메뉴/키보드 이동을 함께 제공한다.
 */

export type DropPos = 'before' | 'after';
export type Key = string | number;

export interface DropTarget<K extends Key, G extends Key> {
  group: G;
  /** null이면 그룹의 끝 */
  id: K | null;
  pos: DropPos;
}

interface Options<K extends Key, G extends Key> {
  /** 'y' = 세로 목록(위/아래), 'x' = 가로 배치(왼쪽/오른쪽) */
  axis?: 'x' | 'y';
  disabled?: boolean;
  onDrop: (dragId: K, fromGroup: G, target: DropTarget<K, G>) => void;
}

const sameTarget = <K extends Key, G extends Key>(a: DropTarget<K, G> | null, b: DropTarget<K, G> | null) =>
  a === b || (!!a && !!b && a.group === b.group && a.id === b.id && a.pos === b.pos);

export function useDragSort<K extends Key, G extends Key = string>({ axis = 'y', disabled = false, onDrop }: Options<K, G>) {
  const [drag, setDrag] = useState<{ id: K; group: G } | null>(null);
  const [over, setOver] = useState<DropTarget<K, G> | null>(null);
  const dragRef = useRef<{ id: K; group: G } | null>(null);
  const overRef = useRef<DropTarget<K, G> | null>(null);
  const onDropRef = useRef(onDrop);
  useEffect(() => {
    onDropRef.current = onDrop;
  });

  const updateOver = useCallback((t: DropTarget<K, G> | null) => {
    if (sameTarget(overRef.current, t)) return;
    overRef.current = t;
    setOver(t);
  }, []);

  const reset = useCallback(() => {
    dragRef.current = null;
    overRef.current = null;
    setDrag(null);
    setOver(null);
  }, []);

  // 비활성화되면 진행 중인 드래그 표시를 지운다
  useEffect(() => {
    if (disabled) reset();
  }, [disabled, reset]);

  const finish = useCallback(
    (e: DragEvent) => {
      const d = dragRef.current;
      const t = overRef.current;
      if (!d) return;
      e.preventDefault();
      e.stopPropagation();
      reset();
      if (t) onDropRef.current(d.id, d.group, t);
    },
    [reset],
  );

  const handleProps = (id: K, group: G) => ({
    draggable: !disabled,
    onDragStart: (e: DragEvent<HTMLElement>) => {
      if (disabled) return e.preventDefault();
      e.stopPropagation();
      e.dataTransfer.effectAllowed = 'move';
      e.dataTransfer.setData('text/plain', String(id));
      const row = e.currentTarget.closest('[data-dnd-row]');
      if (row instanceof HTMLElement) {
        const r = row.getBoundingClientRect();
        e.dataTransfer.setDragImage(row, Math.min(24, r.width / 2), Math.min(20, r.height / 2));
      }
      dragRef.current = { id, group };
      // dragstart 안에서 DOM을 바로 바꾸면 일부 브라우저가 드래그를 취소하므로 다음 틱에 반영
      setTimeout(() => dragRef.current && setDrag(dragRef.current), 0);
    },
    onDragEnd: () => reset(),
  });

  const rowProps = (id: K, group: G) => ({
    'data-dnd-row': '',
    onDragOver: (e: DragEvent<HTMLElement>) => {
      if (!dragRef.current || disabled) return;
      e.preventDefault();
      e.stopPropagation();
      e.dataTransfer.dropEffect = 'move';
      const r = e.currentTarget.getBoundingClientRect();
      const first = axis === 'x' ? e.clientX < r.left + r.width / 2 : e.clientY < r.top + r.height / 2;
      updateOver({ group, id, pos: first ? 'before' : 'after' });
    },
    onDrop: (e: DragEvent<HTMLElement>) => finish(e),
  });

  const containerProps = (group: G) => ({
    onDragOver: (e: DragEvent<HTMLElement>) => {
      if (!dragRef.current || disabled) return;
      e.preventDefault();
      e.stopPropagation();
      e.dataTransfer.dropEffect = 'move';
      // 행 사이 빈틈에서는 직전 행 기준 위치를 유지한다 (끝 표시가 깜빡이지 않도록)
      if (overRef.current?.group !== group) updateOver({ group, id: null, pos: 'after' });
    },
    onDragLeave: (e: DragEvent<HTMLElement>) => {
      if (!dragRef.current) return;
      if (e.currentTarget.contains(e.relatedTarget as Node | null)) return;
      if (overRef.current?.group === group) updateOver(null);
    },
    onDrop: (e: DragEvent<HTMLElement>) => finish(e),
  });

  return {
    disabled,
    dragging: drag,
    handleProps,
    rowProps,
    containerProps,
    isDragging: (id: K) => drag?.id === id,
    /** 이 행에 표시할 삽입 위치 (자기 자신 위는 표시하지 않음) */
    dropPos: (id: K, group: G): DropPos | null =>
      drag && over && over.id === id && over.group === group && drag.id !== id ? over.pos : null,
    /** 그룹 끝(빈 목록 포함)에 놓으려는 중인지 */
    overEnd: (group: G) => !!drag && over?.group === group && over.id === null,
  };
}

export type DragSort<K extends Key, G extends Key = string> = ReturnType<typeof useDragSort<K, G>>;

/** dragId를 target 앞/뒤(또는 끝)로 옮긴 새 순서. 같은 목록 안에서의 이동과 다른 목록에서 들어온 경우 모두 쓴다 */
export function placeId<K extends Key>(ids: K[], dragId: K, targetId: K | null, pos: DropPos): K[] {
  if (targetId === dragId) return ids.includes(dragId) ? [...ids] : [...ids, dragId];
  const rest = ids.filter((x) => x !== dragId);
  let at = targetId == null ? -1 : rest.indexOf(targetId);
  if (at < 0) at = rest.length;
  else if (pos === 'after') at += 1;
  rest.splice(at, 0, dragId);
  return rest;
}

/** 한 칸 이동(키보드/메뉴용). 범위를 벗어나면 null */
export function stepId<K extends Key>(ids: K[], id: K, delta: -1 | 1): K[] | null {
  const from = ids.indexOf(id);
  const to = from + delta;
  if (from < 0 || to < 0 || to >= ids.length) return null;
  const next = [...ids];
  [next[from], next[to]] = [next[to], next[from]];
  return next;
}

export const sameOrder = <K extends Key>(a: K[], b: K[]) => a.length === b.length && a.every((x, i) => x === b[i]);

/** ids 순서대로 목록을 재배열 */
export function orderBy<T, K extends Key>(list: T[], ids: K[], keyOf: (t: T) => K): T[] {
  const map = new Map(list.map((t) => [keyOf(t), t] as const));
  return ids.map((id) => map.get(id)).filter((t): t is T => t !== undefined);
}

/** 삽입 위치 표시선 (행에 relative 필요) */
export function dropIndicatorClass(pos: DropPos | null, axis: 'x' | 'y' = 'y'): string {
  if (!pos) return '';
  const base = 'before:absolute before:rounded-full before:bg-indigo-500 before:pointer-events-none before:z-10';
  if (axis === 'x') {
    return `${base} before:inset-y-0 before:w-1 ${pos === 'before' ? 'before:-left-3' : 'before:-right-3'}`;
  }
  return `${base} before:inset-x-0 before:h-0.5 ${pos === 'before' ? 'before:-top-1.5' : 'before:-bottom-1.5'}`;
}
