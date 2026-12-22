import { useEffect, useState, type FormEvent } from 'react';
import { Save, Trash2 } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  CHARACTER_LIMITS,
  FIELD_TYPE_LABEL,
  characterApi,
  type CharacterDetail,
  type CharacterField,
} from '../../api/characters';
import { ByteCounter, ErrorText, btnDanger, btnPrimary, card, input, isOverBytes, label } from '../calendar/ui';
import FieldInput from './FieldInput';

interface Props {
  novelId: number;
  /** null이면 새 캐릭터 */
  characterId: number | null;
  fields: CharacterField[];
  onSaved: (detail: CharacterDetail) => void;
  onDeleted: (characterId: number) => void;
  onGoFields: () => void;
}

const toText = (v: number | null | undefined) => (v == null ? '' : String(v));

/** '' → null, 숫자가 아니면 NaN */
const parseNum = (v: string) => (v.trim() === '' ? null : Number(v));

/** 캐릭터 상세 시트: 기본 항목(이름·나이·키·몸무게) + 작품 사용자 정의 속성 값 */
export default function CharacterSheet({ novelId, characterId, fields, onSaved, onDeleted, onGoFields }: Props) {
  const [loading, setLoading] = useState(characterId != null);
  const [name, setName] = useState('');
  const [age, setAge] = useState('');
  const [height, setHeight] = useState('');
  const [weight, setWeight] = useState('');
  const [values, setValues] = useState<Record<number, string>>({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const fill = (d: CharacterDetail) => {
    setName(d.name);
    setAge(toText(d.age));
    setHeight(toText(d.height));
    setWeight(toText(d.weight));
    const map: Record<number, string> = {};
    d.values.forEach((v) => (map[v.fieldId] = v.value ?? ''));
    setValues(map);
  };

  useEffect(() => {
    if (characterId == null) return;
    let alive = true;
    setLoading(true);
    setError(null);
    characterApi
      .get(characterId)
      .then((d) => alive && fill(d))
      .catch((err) => alive && setError(errorMessage(err, '캐릭터를 불러오지 못했습니다.')))
      .finally(() => alive && setLoading(false));
    return () => {
      alive = false;
    };
  }, [characterId]);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setNotice(null);
    if (!name.trim()) return setError('캐릭터 이름을 입력해 주세요.');
    if (isOverBytes(name, CHARACTER_LIMITS.name)) return setError('캐릭터 이름이 너무 깁니다.');
    const ageNum = parseNum(age);
    if (ageNum != null && (!Number.isInteger(ageNum) || ageNum < 0 || ageNum > CHARACTER_LIMITS.ageMax))
      return setError(`나이는 0~${CHARACTER_LIMITS.ageMax} 사이의 정수로 입력해 주세요.`);
    const h = parseNum(height);
    const w = parseNum(weight);
    for (const [v, l] of [
      [h, '키'],
      [w, '몸무게'],
    ] as const) {
      if (v != null && (Number.isNaN(v) || v < 0 || v > CHARACTER_LIMITS.bodyMax))
        return setError(`${l}는 0~${CHARACTER_LIMITS.bodyMax} 사이로 입력해 주세요.`);
    }

    setSaving(true);
    setError(null);
    try {
      const body = {
        name: name.trim(),
        age: ageNum,
        height: h,
        weight: w,
        values: fields.map((f) => ({ fieldId: f.fieldId, value: values[f.fieldId]?.trim() ? values[f.fieldId] : null })),
      };
      const saved = characterId == null ? await characterApi.create(novelId, body) : await characterApi.update(characterId, body);
      fill(saved);
      setNotice('저장했습니다.');
      onSaved(saved);
    } catch (err) {
      setError(errorMessage(err, '캐릭터를 저장하지 못했습니다.'));
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    if (characterId == null) return;
    if (!window.confirm(`'${name}' 캐릭터를 삭제할까요?\n입력한 속성 값도 함께 삭제됩니다.`)) return;
    try {
      await characterApi.remove(characterId);
      onDeleted(characterId);
    } catch (err) {
      setError(errorMessage(err, '캐릭터를 삭제하지 못했습니다.'));
    }
  };

  if (loading) return <div className={`${card} py-16 text-center text-sm text-slate-400`}>캐릭터를 불러오는 중…</div>;

  return (
    <form onSubmit={submit} className="space-y-5">
      <div className={`${card} space-y-4`}>
        <div className="flex items-center justify-between gap-2">
          <h3 className="font-bold text-sm">{characterId == null ? '새 캐릭터' : '기본 정보'}</h3>
          <div className="flex gap-2">
            {characterId != null && (
              <button type="button" onClick={remove} className={btnDanger}>
                <Trash2 className="w-3.5 h-3.5" /> 삭제
              </button>
            )}
            <button type="submit" disabled={saving} className={btnPrimary}>
              <Save className="w-3.5 h-3.5" /> {saving ? '저장 중…' : '저장'}
            </button>
          </div>
        </div>
        <ErrorText message={error} />
        {notice && <p className="text-xs text-emerald-600 dark:text-emerald-400">{notice}</p>}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div className="sm:col-span-2 lg:col-span-1">
            <label className={label} htmlFor="char-name">이름 *</label>
            <input id="char-name" value={name} onChange={(e) => setName(e.target.value)} className={input} autoFocus={characterId == null} />
            <ByteCounter value={name} max={CHARACTER_LIMITS.name} />
          </div>
          <div>
            <label className={label} htmlFor="char-age">나이</label>
            <input id="char-age" inputMode="numeric" value={age} onChange={(e) => setAge(e.target.value)} className={input} />
          </div>
          <div>
            <label className={label} htmlFor="char-height">키 (cm)</label>
            <input id="char-height" inputMode="decimal" value={height} onChange={(e) => setHeight(e.target.value)} className={input} />
          </div>
          <div>
            <label className={label} htmlFor="char-weight">몸무게 (kg)</label>
            <input id="char-weight" inputMode="decimal" value={weight} onChange={(e) => setWeight(e.target.value)} className={input} />
          </div>
        </div>
      </div>

      <div className={`${card} space-y-4`}>
        <div className="flex items-center justify-between gap-2">
          <h3 className="font-bold text-sm">사용자 정의 속성</h3>
          <button type="button" onClick={onGoFields} className="text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline">
            속성 구성 편집
          </button>
        </div>
        {fields.length === 0 ? (
          <p className="text-xs text-slate-500 dark:text-slate-400">
            이 작품에는 아직 사용자 정의 속성이 없습니다. '캐릭터 속성 편집' 탭에서 속성을 추가하거나 저장된 양식을 적용해 보세요.
          </p>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {fields.map((f) => (
              <div key={f.fieldId} className={f.fieldType === 'TEXTAREA' ? 'md:col-span-2' : ''}>
                <label className={label} htmlFor={`field-${f.fieldId}`}>
                  {f.fieldName}
                  {f.required && f.fieldType !== 'CHECK' && <span className="ml-0.5 text-rose-500">*</span>}{' '}
                  <span className="font-normal text-slate-400">· {FIELD_TYPE_LABEL[f.fieldType] ?? f.fieldType}</span>
                </label>
                {f.helpText && <p className="-mt-0.5 mb-1 text-[11px] text-slate-400">{f.helpText}</p>}
                <FieldInput
                  field={f}
                  value={values[f.fieldId] ?? ''}
                  onChange={(v) => setValues((prev) => ({ ...prev, [f.fieldId]: v }))}
                />
              </div>
            ))}
          </div>
        )}
      </div>
    </form>
  );
}
