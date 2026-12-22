import { useState, type FormEvent } from 'react';
import { errorMessage } from '../../api/client';
import { DEFAULT_WORLD_CATEGORIES, WORLD_LIMITS, worldApi, type WorldSettingDetail } from '../../api/world';
import { ByteCounter, ErrorText, btnGhost, btnPrimary, card, input, isOverBytes, label } from '../calendar/ui';

interface Props {
  novelId: number;
  /** 수정할 설정 (없으면 새 설정) */
  setting: WorldSettingDetail | null;
  /** 새 설정 기본 카테고리 */
  defaultCategory?: string | null;
  usedCategories: string[];
  onCancel: () => void;
  onSaved: (detail: WorldSettingDetail) => void;
}

/** 세계관 설정 생성/수정 폼 */
export default function WorldSettingForm({ novelId, setting, defaultCategory, usedCategories, onCancel, onSaved }: Props) {
  const [category, setCategory] = useState(setting?.category ?? defaultCategory ?? DEFAULT_WORLD_CATEGORIES[0]);
  const [title, setTitle] = useState(setting?.title ?? '');
  const [content, setContent] = useState(setting?.content ?? '');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const suggestions = Array.from(new Set<string>([...DEFAULT_WORLD_CATEGORIES, ...usedCategories]));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!category.trim()) return setError('카테고리를 입력해 주세요.');
    if (isOverBytes(category, WORLD_LIMITS.category)) return setError('카테고리가 너무 깁니다.');
    if (!title.trim()) return setError('설정 제목을 입력해 주세요.');
    if (isOverBytes(title, WORLD_LIMITS.title)) return setError('설정 제목이 너무 깁니다.');
    if (content.length > WORLD_LIMITS.contentLength) return setError('설정 본문이 너무 깁니다.');
    setSaving(true);
    setError(null);
    try {
      const body = { category: category.trim(), title: title.trim(), content: content.trim() ? content : null };
      onSaved(setting ? await worldApi.update(setting.settingId, body) : await worldApi.create(novelId, body));
    } catch (err) {
      setError(errorMessage(err, '세계관 설정을 저장하지 못했습니다.'));
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit} className={`${card} space-y-4`}>
      <h3 className="font-bold text-sm">{setting ? '세계관 설정 수정' : '새 세계관 설정'}</h3>
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        <div>
          <label className={label} htmlFor="world-category">카테고리 *</label>
          <input id="world-category" list="world-category-options" value={category} onChange={(e) => setCategory(e.target.value)} className={input} />
          <datalist id="world-category-options">
            {suggestions.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
          <ByteCounter value={category} max={WORLD_LIMITS.category} />
        </div>
        <div className="sm:col-span-2">
          <label className={label} htmlFor="world-title">설정 제목 *</label>
          <input id="world-title" value={title} onChange={(e) => setTitle(e.target.value)} className={input} autoFocus />
          <ByteCounter value={title} max={WORLD_LIMITS.title} />
        </div>
      </div>
      <div>
        <label className={label} htmlFor="world-content">설정 본문</label>
        <textarea id="world-content" rows={12} value={content} onChange={(e) => setContent(e.target.value)} className={`${input} resize-y leading-relaxed`} />
      </div>
      <ErrorText message={error} />
      <div className="flex justify-end gap-2">
        <button type="button" onClick={onCancel} className={btnGhost}>
          취소
        </button>
        <button type="submit" disabled={saving} className={btnPrimary}>
          {saving ? '저장 중…' : '저장'}
        </button>
      </div>
    </form>
  );
}
