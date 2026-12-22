import { useState, type FormEvent } from 'react';
import { AlertTriangle, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  ITEM_STATUS_LABEL,
  ITEM_TYPE_LABEL,
  storyboardApi,
  type StoryboardChapter,
  type StoryboardItem,
  type StoryboardItemStatus,
  type StoryboardItemType,
} from '../../api/storyboard';
import { inputCls, TITLE_MAX_BYTES, utf8Length } from './storyboardUi';

interface Props {
  chapters: StoryboardChapter[];
  /** 수정할 항목 (없으면 새 항목) */
  item: StoryboardItem | null;
  /** 새 항목의 기본 소속 챕터 */
  defaultChapterId: number | null;
  onClose: () => void;
  onSaved: () => void;
}

const TYPES = Object.keys(ITEM_TYPE_LABEL) as StoryboardItemType[];
const STATUSES = Object.keys(ITEM_STATUS_LABEL) as StoryboardItemStatus[];

/** 스토리 항목 추가/수정 (v3 목업 '새 스토리보드 항목 추가' 모달) */
export default function ItemFormModal({ chapters, item, defaultChapterId, onClose, onSaved }: Props) {
  const [chapterId, setChapterId] = useState<number | null>(
    item?.storyboardChapterId ?? defaultChapterId ?? chapters[0]?.storyboardChapterId ?? null,
  );
  const [itemType, setItemType] = useState<StoryboardItemType>(item?.itemType ?? 'FORESHADOW');
  const [status, setStatus] = useState<StoryboardItemStatus>(item?.status ?? 'PLANNED');
  const [title, setTitle] = useState(item?.title ?? '');
  const [content, setContent] = useState(item?.content ?? '');
  const [needsCheck, setNeedsCheck] = useState(item?.needsCheck ?? false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmed = title.trim();
    if (!trimmed) return setError('항목 제목을 입력해 주세요.');
    if (utf8Length(trimmed) > TITLE_MAX_BYTES) return setError('항목 제목이 너무 깁니다. (한글 약 66자)');
    if (chapterId == null) return setError('소속 챕터를 선택해 주세요.');

    setSaving(true);
    setError(null);
    const body = { itemType, title: trimmed, content, status, needsCheck };
    try {
      if (item) {
        await storyboardApi.updateItem(item.itemId, body);
        if (chapterId !== item.storyboardChapterId) await storyboardApi.moveItem(item.itemId, chapterId);
      } else {
        await storyboardApi.createItem(chapterId, body);
      }
      onSaved();
    } catch (err) {
      setError(errorMessage(err, '스토리 항목을 저장하지 못했습니다.'));
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4" onClick={onClose}>
      <form
        onSubmit={submit}
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-md bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <h3 className="font-bold text-sm">{item ? '스토리 항목 수정' : '새 스토리 항목 추가'}</h3>
          <button type="button" onClick={onClose} className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-3 text-xs">
          <label className="block">
            <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">소속 챕터</span>
            <select
              value={chapterId ?? ''}
              onChange={(e) => setChapterId(Number(e.target.value))}
              className={inputCls}
            >
              {chapters.map((c) => (
                <option key={c.storyboardChapterId} value={c.storyboardChapterId}>
                  {c.chapterOrder}. {c.title}
                </option>
              ))}
            </select>
          </label>
          <div className="grid grid-cols-2 gap-2">
            <label className="block">
              <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">항목 유형</span>
              <select value={itemType} onChange={(e) => setItemType(e.target.value as StoryboardItemType)} className={inputCls}>
                {TYPES.map((t) => (
                  <option key={t} value={t}>
                    {ITEM_TYPE_LABEL[t]}
                  </option>
                ))}
              </select>
            </label>
            <label className="block">
              <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">진행 상태</span>
              <select value={status} onChange={(e) => setStatus(e.target.value as StoryboardItemStatus)} className={inputCls}>
                {STATUSES.map((s) => (
                  <option key={s} value={s}>
                    {ITEM_STATUS_LABEL[s]}
                  </option>
                ))}
              </select>
            </label>
          </div>
          <label className="block">
            <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">항목 제목</span>
            <input
              autoFocus
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className={inputCls}
              placeholder="예: 2황자의 수상한 행적 암시"
            />
          </label>
          <label className="block">
            <span className="block font-semibold text-slate-600 dark:text-slate-300 mb-1">상세 설정 메모</span>
            <textarea
              rows={4}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              className={inputCls}
              placeholder="사건 전개 및 복선 회수 조건을 입력하세요."
            />
          </label>
          <label className="flex items-center gap-2 p-2.5 rounded-xl bg-red-50 dark:bg-red-950/40 border border-red-200 dark:border-red-900 text-red-700 dark:text-red-300 font-semibold cursor-pointer select-none">
            <input
              type="checkbox"
              checked={needsCheck}
              onChange={(e) => setNeedsCheck(e.target.checked)}
              className="rounded accent-red-600"
            />
            <AlertTriangle className="w-3.5 h-3.5" />
            <span>확인 필요 상태로 표시 (붉은색 강조)</span>
          </label>

          {error && (
            <p className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{error}</p>
          )}
        </div>

        <div className="px-5 py-4 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            취소
          </button>
          <button
            type="submit"
            disabled={saving}
            className="px-4 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
          >
            {saving ? '저장 중…' : '저장'}
          </button>
        </div>
      </form>
    </div>
  );
}
