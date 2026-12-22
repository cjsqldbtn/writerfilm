import { useState, type FormEvent } from 'react';
import { Check, Pencil, Plus, Save, Trash2, X } from 'lucide-react';
import { errorMessage, errorStatus } from '../../api/client';
import {
  CHARACTER_LIMITS,
  FIELD_TYPES,
  FIELD_TYPE_LABEL,
  characterApi,
  templateApi,
  type CharacterField,
  type FieldType,
} from '../../api/characters';
import { dropIndicatorClass, orderBy, placeId, sameOrder, stepId, useDragSort, type DropTarget } from '../../lib/dnd';
import DragHandle from '../common/DragHandle';
import { ByteCounter, ErrorText, btnGhost, btnPrimary, card, input, isOverBytes, label } from '../calendar/ui';

interface Props {
  novelId: number;
  fields: CharacterField[];
  onFieldsChange: (fields: CharacterField[]) => void;
  /** 필드 변경 뒤 서버 목록 재조회 */
  reloadFields: () => Promise<void>;
  onTemplateSaved: () => void;
}

/** 추가·수정 폼의 필수 여부·도움말·선택지 입력값 */
interface Extras {
  required: boolean;
  helpText: string;
  optionsText: string;
}

const blankExtras: Extras = { required: false, helpText: '', optionsText: '' };

const parseOptions = (text: string) => text.split('\n').map((s) => s.trim()).filter(Boolean);

/** 입력값 검증. 문제가 있으면 오류 문구 */
function checkExtras(name: string, type: FieldType, x: Extras): string | null {
  if (isOverBytes(x.helpText, CHARACTER_LIMITS.helpText)) return `'${name}' 도움말이 너무 깁니다.`;
  if (type === 'SELECT') {
    const opts = parseOptions(x.optionsText);
    if (opts.length === 0) return `'${name}' 선택형 속성의 선택지를 1개 이상 입력해 주세요.`;
    if (opts.length > CHARACTER_LIMITS.maxOptions) return `선택지는 최대 ${CHARACTER_LIMITS.maxOptions}개까지 등록할 수 있습니다.`;
  }
  return null;
}

const extrasBody = (type: FieldType, x: Extras) => ({
  required: x.required,
  helpText: x.helpText.trim() || null,
  options: type === 'SELECT' ? parseOptions(x.optionsText) : [],
});

/** 필수 여부·도움말·선택지 입력 (선택지는 선택형일 때만) */
function ExtrasInputs({ type, value, onChange }: { type: FieldType; value: Extras; onChange: (x: Extras) => void }) {
  return (
    <div className="w-full space-y-2">
      <div className="flex flex-wrap items-center gap-2">
        <input
          value={value.helpText}
          onChange={(e) => onChange({ ...value, helpText: e.target.value })}
          placeholder="입력 도움말 (선택)"
          className={`${input} flex-1 min-w-[10rem]`}
        />
        <label className="inline-flex items-center gap-1 text-xs shrink-0">
          <input
            type="checkbox"
            checked={value.required}
            onChange={(e) => onChange({ ...value, required: e.target.checked })}
            className="accent-indigo-600"
          />
          필수
        </label>
      </div>
      {type === 'SELECT' && (
        <textarea
          rows={3}
          value={value.optionsText}
          onChange={(e) => onChange({ ...value, optionsText: e.target.value })}
          placeholder={'선택지를 한 줄에 하나씩 입력 (최대 ' + CHARACTER_LIMITS.maxOptions + '개)'}
          className={`${input} resize-y`}
        />
      )}
    </div>
  );
}

const typeSelect = 'px-2.5 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700';

/** 탭 2 왼쪽: 현재 작품의 캐릭터 속성 구성 편집 + 양식으로 저장 (설계서 5.8) */
export default function FieldEditor({ novelId, fields, onFieldsChange, reloadFields, onTemplateSaved }: Props) {
  const [newName, setNewName] = useState('');
  const [newType, setNewType] = useState<FieldType>('TEXT');
  const [newExtras, setNewExtras] = useState<Extras>(blankExtras);
  const [editExtras, setEditExtras] = useState<Extras>(blankExtras);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editName, setEditName] = useState('');
  const [editType, setEditType] = useState<FieldType>('TEXT');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [tplName, setTplName] = useState('');
  const [tplDesc, setTplDesc] = useState('');
  const [tplNotice, setTplNotice] = useState<string | null>(null);

  const run = async (fn: () => Promise<void>, fallback: string) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
    } catch (err) {
      setError(errorMessage(err, fallback));
    } finally {
      setBusy(false);
    }
  };

  const add = (e: FormEvent) => {
    e.preventDefault();
    if (!newName.trim()) return setError('속성명을 입력해 주세요.');
    if (isOverBytes(newName, CHARACTER_LIMITS.fieldName)) return setError('속성명이 너무 깁니다.');
    const invalid = checkExtras(newName.trim(), newType, newExtras);
    if (invalid) return setError(invalid);
    run(async () => {
      await characterApi.createField(novelId, { fieldName: newName.trim(), fieldType: newType, ...extrasBody(newType, newExtras) });
      setNewName('');
      setNewExtras(blankExtras);
      await reloadFields();
    }, '속성을 추가하지 못했습니다.');
  };

  const startEdit = (f: CharacterField) => {
    setEditingId(f.fieldId);
    setEditName(f.fieldName);
    setEditType(f.fieldType);
    setEditExtras({ required: f.required, helpText: f.helpText ?? '', optionsText: f.options.join('\n') });
    setError(null);
  };

  const saveEdit = (f: CharacterField) => {
    if (!editName.trim()) return setError('속성명을 입력해 주세요.');
    if (isOverBytes(editName, CHARACTER_LIMITS.fieldName)) return setError('속성명이 너무 깁니다.');
    const invalid = checkExtras(editName.trim(), editType, editExtras);
    if (invalid) return setError(invalid);
    run(async () => {
      const body = { fieldName: editName.trim(), fieldType: editType, ...extrasBody(editType, editExtras) };
      try {
        await characterApi.updateField(f.fieldId, body);
      } catch (err) {
        // 값이 있는 속성의 타입·선택지 변경: 409로 영향 범위를 안내받고 확인 후 다시 요청
        if (errorStatus(err) === 409 && f.valueCount > 0) {
          if (!window.confirm(`${errorMessage(err)}\n\n계속할까요?`)) return;
          await characterApi.updateField(f.fieldId, { ...body, confirm: true });
        } else {
          throw err;
        }
      }
      setEditingId(null);
      await reloadFields();
    }, '속성을 수정하지 못했습니다.');
  };

  const remove = (f: CharacterField) => {
    const impact = f.valueCount > 0 ? `\n캐릭터 ${f.valueCount}명에게 입력된 값도 함께 삭제됩니다.` : '';
    if (!window.confirm(`'${f.fieldName}' 속성을 삭제할까요?${impact}`)) return;
    run(async () => {
      await characterApi.removeField(f.fieldId);
      await reloadFields();
    }, '속성을 삭제하지 못했습니다.');
  };

  /** 순서 변경: 낙관적으로 반영하고 실패하면 되돌린다 */
  const reorder = (ids: number[]) => {
    const prev = fields;
    if (sameOrder(ids, prev.map((f) => f.fieldId))) return;
    onFieldsChange(orderBy(prev, ids, (f) => f.fieldId));
    run(async () => {
      try {
        onFieldsChange(await characterApi.reorderFields(novelId, ids));
      } catch (err) {
        onFieldsChange(prev);
        throw err;
      }
    }, '순서를 바꾸지 못했습니다.');
  };

  const step = (fieldId: number, delta: -1 | 1) => {
    const next = stepId(fields.map((f) => f.fieldId), fieldId, delta);
    if (next) reorder(next);
  };

  const dnd = useDragSort<number>({
    disabled: busy,
    onDrop: (dragId, _from, t: DropTarget<number, string>) =>
      reorder(placeId(fields.map((f) => f.fieldId), dragId, t.id, t.pos)),
  });

  const saveTemplate = (e: FormEvent) => {
    e.preventDefault();
    setTplNotice(null);
    if (!tplName.trim()) return setError('양식명을 입력해 주세요.');
    if (isOverBytes(tplName, CHARACTER_LIMITS.templateName)) return setError('양식명이 너무 깁니다.');
    if (isOverBytes(tplDesc, CHARACTER_LIMITS.description)) return setError('설명이 너무 깁니다.');
    run(async () => {
      const saved = await templateApi.saveLayout(novelId, {
        templateName: tplName.trim(),
        description: tplDesc.trim() || null,
      });
      setTplName('');
      setTplDesc('');
      setTplNotice(`'${saved.templateName}' 양식으로 저장했습니다.`);
      onTemplateSaved();
    }, '양식을 저장하지 못했습니다.');
  };

  return (
    <div className={`${card} space-y-4`}>
      <div>
        <h3 className="font-bold text-sm">캐릭터 속성 구성 편집</h3>
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
          기본 정보(이름·나이·키·몸무게) 아래에 표시할 사용자 정의 속성을 이 작품 전용으로 구성합니다.
        </p>
      </div>

      <form onSubmit={add} className="p-3 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/80 dark:border-slate-800 space-y-2">
       <div className="flex flex-wrap sm:flex-nowrap gap-2">
        <input
          value={newName}
          onChange={(e) => setNewName(e.target.value)}
          placeholder="새 속성명 (예: 성별, 성격, 소속)"
          className={`${input} flex-1 min-w-0`}
        />
        <select value={newType} onChange={(e) => setNewType(e.target.value as FieldType)} className={typeSelect}>
          {FIELD_TYPES.map((t) => (
            <option key={t} value={t}>
              {FIELD_TYPE_LABEL[t]}
            </option>
          ))}
        </select>
        <button type="submit" disabled={busy} className={`${btnPrimary} shrink-0`}>
          <Plus className="w-3.5 h-3.5" /> 속성 추가
        </button>
       </div>
        <ExtrasInputs type={newType} value={newExtras} onChange={setNewExtras} />
      </form>

      <ErrorText message={error} />

      {fields.length === 0 ? (
        <p className="py-6 text-center text-xs text-slate-400">속성이 없습니다. 속성을 추가하거나 오른쪽 양식을 적용해 보세요.</p>
      ) : (
        <ul className="space-y-2" {...dnd.containerProps('fields')}>
          {fields.map((f, i) => (
            <li
              key={f.fieldId}
              {...dnd.rowProps(f.fieldId, 'fields')}
              className={`relative p-2.5 rounded-xl border border-slate-200/80 dark:border-slate-800 flex flex-wrap items-center gap-2 bg-white dark:bg-slate-900 transition-opacity ${
                dnd.isDragging(f.fieldId) ? 'opacity-40' : ''
              } ${dropIndicatorClass(dnd.dropPos(f.fieldId, 'fields'))}`}
            >
              <DragHandle
                label={`'${f.fieldName}' 속성 순서 이동`}
                focusKey={`field-${f.fieldId}`}
                disabled={busy}
                canPrev={i > 0}
                canNext={i < fields.length - 1}
                onPrev={() => step(f.fieldId, -1)}
                onNext={() => step(f.fieldId, 1)}
                dragProps={dnd.handleProps(f.fieldId, 'fields')}
              />
              {editingId === f.fieldId ? (
                <>
                  <input value={editName} onChange={(e) => setEditName(e.target.value)} className={`${input} flex-1 min-w-[8rem]`} autoFocus />
                  <select value={editType} onChange={(e) => setEditType(e.target.value as FieldType)} className={typeSelect}>
                    {FIELD_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {FIELD_TYPE_LABEL[t]}
                      </option>
                    ))}
                  </select>
                  <button type="button" onClick={() => saveEdit(f)} disabled={busy} className={btnPrimary} aria-label="저장">
                    <Check className="w-3.5 h-3.5" />
                  </button>
                  <button type="button" onClick={() => setEditingId(null)} className={btnGhost} aria-label="취소">
                    <X className="w-3.5 h-3.5" />
                  </button>
                  <ExtrasInputs type={editType} value={editExtras} onChange={setEditExtras} />
                </>
              ) : (
                <>
                  <div className="flex-1 min-w-0">
                    <p className="text-sm font-semibold truncate">
                      {f.fieldName}
                      {f.required && <span className="ml-1 text-rose-500">*</span>}
                    </p>
                    <p className="text-[11px] text-slate-400 truncate">
                      {FIELD_TYPE_LABEL[f.fieldType] ?? f.fieldType}
                      {f.fieldType === 'SELECT' && f.options.length > 0 && ` (${f.options.join(', ')})`} · 값 입력 {f.valueCount}명
                      {f.helpText && ` · ${f.helpText}`}
                    </p>
                  </div>
                  <button type="button" onClick={() => startEdit(f)} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="수정">
                    <Pencil className="w-3.5 h-3.5" />
                  </button>
                  <button type="button" onClick={() => remove(f)} disabled={busy} className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/50" aria-label="삭제">
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </>
              )}
            </li>
          ))}
          {dnd.overEnd('fields') && <li aria-hidden className="h-0.5 rounded-full bg-indigo-500" />}
        </ul>
      )}

      <p className="text-[11px] text-slate-400">
        <span className="text-rose-500">*</span> 필수 속성은 캐릭터를 저장할 때 값을 입력해야 합니다(체크형 제외). 양식을 적용하면 필수 여부·도움말·선택지도 함께 복사됩니다.
      </p>

      <form onSubmit={saveTemplate} className="pt-4 border-t border-slate-200/80 dark:border-slate-800 space-y-2">
        <span className={label}>이 속성 구성을 양식으로 저장 (다른 작품에서도 사용)</span>
        <input value={tplName} onChange={(e) => setTplName(e.target.value)} placeholder="양식명 (예: 판타지 마법사 표준 시트)" className={input} />
        <ByteCounter value={tplName} max={CHARACTER_LIMITS.templateName} />
        <input value={tplDesc} onChange={(e) => setTplDesc(e.target.value)} placeholder="설명 (선택)" className={input} />
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs text-emerald-600 dark:text-emerald-400">{tplNotice}</span>
          <button type="submit" disabled={busy || fields.length === 0} className={btnPrimary}>
            <Save className="w-3.5 h-3.5" /> 양식으로 저장
          </button>
        </div>
      </form>
    </div>
  );
}
