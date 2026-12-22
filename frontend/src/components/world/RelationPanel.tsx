import { useState, type FormEvent } from 'react';
import { ArrowLeft, ArrowRight, Link2, Trash2 } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { WORLD_LIMITS, worldApi, type WorldRelation, type WorldSettingSummary } from '../../api/world';
import { ErrorText, btnPrimary, input, isOverBytes, label } from '../calendar/ui';

interface Props {
  settingId: number;
  relations: WorldRelation[];
  /** 연결 대상 후보 (같은 작품의 전체 설정) */
  candidates: WorldSettingSummary[];
  onChanged: () => void;
  onOpen: (settingId: number) => void;
}

const RELATION_SUGGESTIONS = ['소속', '위치', '동맹', '적대', '기원', '영향', '관련 사건', '하위 개념'];

/** 세계관 간 연결 관계 (WORLD_RELATION): 같은 작품, 자기 자신 제외, 같은 출발·대상·유형 중복 불가 */
export default function RelationPanel({ settingId, relations, candidates, onChanged, onOpen }: Props) {
  const [targetId, setTargetId] = useState<string>('');
  const [relationType, setRelationType] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const others = candidates.filter((c) => c.settingId !== settingId);

  const add = async (e: FormEvent) => {
    e.preventDefault();
    if (!targetId) return setError('연결할 설정을 선택해 주세요.');
    if (!relationType.trim()) return setError('관계 유형을 입력해 주세요.');
    if (isOverBytes(relationType, WORLD_LIMITS.relationType)) return setError('관계 유형이 너무 깁니다.');
    setBusy(true);
    setError(null);
    try {
      await worldApi.addRelation(settingId, { targetSettingId: Number(targetId), relationType: relationType.trim() });
      setRelationType('');
      setTargetId('');
      onChanged();
    } catch (err) {
      setError(errorMessage(err, '관계를 추가하지 못했습니다.'));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (r: WorldRelation) => {
    if (!window.confirm(`'${r.sourceTitle} → ${r.targetTitle}' (${r.relationType}) 관계를 삭제할까요?`)) return;
    setError(null);
    try {
      await worldApi.removeRelation(r.relationId);
      onChanged();
    } catch (err) {
      setError(errorMessage(err, '관계를 삭제하지 못했습니다.'));
    }
  };

  return (
    <div className="space-y-3">
      <h4 className="font-bold text-sm flex items-center gap-1.5">
        <Link2 className="w-4 h-4 text-indigo-600" /> 연결 관계 ({relations.length})
      </h4>
      {relations.length === 0 ? (
        <p className="text-xs text-slate-400">연결된 설정이 없습니다.</p>
      ) : (
        <ul className="space-y-1.5">
          {relations.map((r) => {
            const outgoing = r.sourceSettingId === settingId;
            const otherId = outgoing ? r.targetSettingId : r.sourceSettingId;
            const otherTitle = outgoing ? r.targetTitle : r.sourceTitle;
            const otherCategory = outgoing ? r.targetCategory : r.sourceCategory;
            return (
              <li key={r.relationId} className="px-3 py-2 rounded-lg bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800 flex items-center gap-2 text-xs">
                {outgoing ? <ArrowRight className="w-3.5 h-3.5 text-indigo-500 shrink-0" /> : <ArrowLeft className="w-3.5 h-3.5 text-amber-500 shrink-0" />}
                <span className="font-bold px-1.5 py-0.5 rounded bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-300 shrink-0">{r.relationType}</span>
                <button onClick={() => onOpen(otherId)} className="min-w-0 text-left hover:underline truncate" title={otherTitle}>
                  {otherTitle} <span className="text-slate-400">· {otherCategory}</span>
                </button>
                <span className="ml-auto text-[10px] text-slate-400 shrink-0">{outgoing ? '이 설정에서' : '이 설정으로'}</span>
                <button onClick={() => remove(r)} className="p-1 rounded text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/50 shrink-0" aria-label="관계 삭제">
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </li>
            );
          })}
        </ul>
      )}

      <form onSubmit={add} className="p-3 rounded-xl border border-dashed border-slate-300 dark:border-slate-700 space-y-2">
        <span className={label}>새 관계 (이 설정 → 대상)</span>
        <div className="flex flex-wrap sm:flex-nowrap gap-2">
          <select value={targetId} onChange={(e) => setTargetId(e.target.value)} className={`${input} sm:flex-1`} disabled={others.length === 0}>
            <option value="">{others.length === 0 ? '연결할 다른 설정이 없습니다' : '대상 설정 선택'}</option>
            {others.map((c) => (
              <option key={c.settingId} value={c.settingId}>
                [{c.category}] {c.title}
              </option>
            ))}
          </select>
          <input
            list="relation-type-options"
            value={relationType}
            onChange={(e) => setRelationType(e.target.value)}
            placeholder="관계 유형 (예: 소속)"
            className={`${input} sm:w-40`}
          />
          <datalist id="relation-type-options">
            {RELATION_SUGGESTIONS.map((s) => (
              <option key={s} value={s} />
            ))}
          </datalist>
          <button type="submit" disabled={busy || others.length === 0} className={`${btnPrimary} shrink-0`}>
            연결
          </button>
        </div>
        <ErrorText message={error} />
      </form>
    </div>
  );
}
