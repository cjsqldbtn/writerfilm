import { useEffect, useState, type FormEvent } from 'react';
import { Plus, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  CHARACTER_LIMITS,
  FIELD_TYPES,
  FIELD_TYPE_LABEL,
  templateApi,
  type FieldType,
  type TemplateDetail,
} from '../../api/characters';
import { dropIndicatorClass, orderBy, placeId, stepId, useDragSort } from '../../lib/dnd';
import DragHandle from '../common/DragHandle';
import { ByteCounter, ErrorText, btnGhost, btnPrimary, input, isOverBytes, label } from '../calendar/ui';

interface Props {
  /** null이면 새 양식 */
  templateId: number | null;
  onClose: () => void;
  onSaved: (template: TemplateDetail) => void;
}

interface Draft {
  key: number;
  fieldName: string;
  fieldType: FieldType;
  required: boolean;
  helpText: string;
  /** 선택지: 한 줄에 하나 */
  optionsText: string;
}

let seq = 0;
const blankDraft = (): Draft => ({ key: ++seq, fieldName: '', fieldType: 'TEXT', required: false, helpText: '', optionsText: '' });

/** 양식 이름·설명·항목(타입, 필수, 도움말, 선택지) 편집 */
export default function TemplateEditorModal({ templateId, onClose, onSaved }: Props) {
  const [loading, setLoading] = useState(templateId != null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [drafts, setDrafts] = useState<Draft[]>([]);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (templateId == null) {
      setDrafts([blankDraft()]);
      return;
    }
    let alive = true;
    templateApi
      .get(templateId)
      .then((t) => {
        if (!alive) return;
        setName(t.templateName);
        setDescription(t.description ?? '');
        setDrafts(
          t.fields.map((f) => ({
            key: ++seq,
            fieldName: f.fieldName,
            fieldType: f.fieldType,
            required: f.required,
            helpText: f.helpText ?? '',
            optionsText: f.options.join('\n'),
          })),
        );
      })
      .catch((err) => alive && setError(errorMessage(err, '양식을 불러오지 못했습니다.')))
      .finally(() => alive && setLoading(false));
    return () => {
      alive = false;
    };
  }, [templateId]);

  const patch = (key: number, p: Partial<Draft>) => setDrafts((ds) => ds.map((d) => (d.key === key ? { ...d, ...p } : d)));
  const step = (key: number, delta: -1 | 1) =>
    setDrafts((ds) => {
      const ids = stepId(ds.map((d) => d.key), key, delta);
      return ids ? orderBy(ds, ids, (d) => d.key) : ds;
    });
  const dnd = useDragSort<number>({
    onDrop: (dragKey, _from, t) =>
      setDrafts((ds) => orderBy(ds, placeId(ds.map((d) => d.key), dragKey, t.id, t.pos), (d) => d.key)),
  });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return setError('양식명을 입력해 주세요.');
    if (isOverBytes(name, CHARACTER_LIMITS.templateName)) return setError('양식명이 너무 깁니다.');
    if (isOverBytes(description, CHARACTER_LIMITS.description)) return setError('설명이 너무 깁니다.');
    const filled = drafts.filter((d) => d.fieldName.trim() !== '');
    for (const d of filled) {
      if (isOverBytes(d.fieldName, CHARACTER_LIMITS.fieldName)) return setError(`속성명이 너무 깁니다: ${d.fieldName}`);
      if (isOverBytes(d.helpText, CHARACTER_LIMITS.helpText)) return setError(`'${d.fieldName}' 도움말이 너무 깁니다.`);
      if (d.fieldType === 'SELECT' && d.optionsText.trim() === '')
        return setError(`'${d.fieldName}' 선택형 속성의 선택지를 1개 이상 입력해 주세요.`);
    }
    setSaving(true);
    setError(null);
    try {
      const body = {
        templateName: name.trim(),
        description: description.trim() || null,
        fields: filled.map((d) => ({
          fieldName: d.fieldName.trim(),
          fieldType: d.fieldType,
          required: d.required,
          helpText: d.helpText.trim() || null,
          options: d.fieldType === 'SELECT' ? d.optionsText.split('\n').map((s) => s.trim()).filter(Boolean) : [],
        })),
      };
      const saved = templateId == null ? await templateApi.create(body) : await templateApi.update(templateId, body);
      onSaved(saved);
    } catch (err) {
      setError(errorMessage(err, '양식을 저장하지 못했습니다.'));
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4" onClick={onClose}>
      <form
        onSubmit={submit}
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-2xl max-h-[92vh] flex flex-col bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <h3 className="font-bold text-sm">{templateId == null ? '새 양식 만들기' : '양식 편집'}</h3>
          <button type="button" onClick={onClose} className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
            <X className="w-4 h-4" />
          </button>
        </div>

        {loading ? (
          <div className="p-10 text-center text-sm text-slate-400">양식을 불러오는 중…</div>
        ) : (
          <div className="p-5 space-y-4 overflow-y-auto">
            <div>
              <label className={label}>양식명 *</label>
              <input value={name} onChange={(e) => setName(e.target.value)} className={input} autoFocus />
              <ByteCounter value={name} max={CHARACTER_LIMITS.templateName} />
            </div>
            <div>
              <label className={label}>설명</label>
              <input value={description} onChange={(e) => setDescription(e.target.value)} className={input} />
            </div>

            <div className="space-y-2" {...dnd.containerProps('drafts')}>
              <span className={label}>항목 ({drafts.length}) · 손잡이를 끌어 순서를 바꿀 수 있습니다</span>
              {drafts.map((d, i) => (
                <div
                  key={d.key}
                  {...dnd.rowProps(d.key, 'drafts')}
                  className={`relative p-3 rounded-xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 space-y-2 transition-opacity ${
                    dnd.isDragging(d.key) ? 'opacity-40' : ''
                  } ${dropIndicatorClass(dnd.dropPos(d.key, 'drafts'))}`}
                >
                  <div className="flex flex-wrap items-center gap-2">
                    <DragHandle
                      label={`'${d.fieldName || '새 항목'}' 순서 이동`}
                      focusKey={`draft-${d.key}`}
                      canPrev={i > 0}
                      canNext={i < drafts.length - 1}
                      onPrev={() => step(d.key, -1)}
                      onNext={() => step(d.key, 1)}
                      dragProps={dnd.handleProps(d.key, 'drafts')}
                    />
                    <input
                      value={d.fieldName}
                      onChange={(e) => patch(d.key, { fieldName: e.target.value })}
                      placeholder="속성명"
                      className={`${input} flex-1 min-w-[8rem]`}
                    />
                    <select
                      value={d.fieldType}
                      onChange={(e) => patch(d.key, { fieldType: e.target.value as FieldType })}
                      className="px-2.5 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700"
                    >
                      {FIELD_TYPES.map((t) => (
                        <option key={t} value={t}>
                          {FIELD_TYPE_LABEL[t]}
                        </option>
                      ))}
                    </select>
                    <label className="inline-flex items-center gap-1 text-xs">
                      <input type="checkbox" checked={d.required} onChange={(e) => patch(d.key, { required: e.target.checked })} className="accent-indigo-600" />
                      필수
                    </label>
                    <button type="button" onClick={() => setDrafts((ds) => ds.filter((x) => x.key !== d.key))} className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/50" aria-label="항목 삭제">
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                  <input
                    value={d.helpText}
                    onChange={(e) => patch(d.key, { helpText: e.target.value })}
                    placeholder="설명/도움말 (선택)"
                    className={input}
                  />
                  {d.fieldType === 'SELECT' && (
                    <textarea
                      rows={3}
                      value={d.optionsText}
                      onChange={(e) => patch(d.key, { optionsText: e.target.value })}
                      placeholder={'선택지를 한 줄에 하나씩 입력 (최대 ' + CHARACTER_LIMITS.maxOptions + '개)'}
                      className={`${input} resize-y`}
                    />
                  )}
                </div>
              ))}
              {dnd.overEnd('drafts') && <div aria-hidden className="h-0.5 rounded-full bg-indigo-500" />}
              <button type="button" onClick={() => setDrafts((ds) => [...ds, blankDraft()])} className={btnGhost}>
                <Plus className="w-3.5 h-3.5" /> 항목 추가
              </button>
            </div>
            <ErrorText message={error} />
          </div>
        )}

        <div className="px-5 py-3 border-t border-slate-100 dark:border-slate-800 flex justify-end gap-2">
          <button type="button" onClick={onClose} className={btnGhost}>
            취소
          </button>
          <button type="submit" disabled={saving || loading} className={btnPrimary}>
            {saving ? '저장 중…' : '저장'}
          </button>
        </div>
      </form>
    </div>
  );
}
