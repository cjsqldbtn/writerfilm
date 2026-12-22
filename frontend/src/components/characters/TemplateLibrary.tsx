import { useState } from 'react';
import { Copy, Library, Pencil, Plus, Trash2, Wand2 } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { characterApi, templateApi, type CharacterField, type TemplateSummary } from '../../api/characters';
import { ErrorText, btnGhost, card } from '../calendar/ui';
import TemplateEditorModal from './TemplateEditorModal';

interface Props {
  novelId: number;
  novelTitle: string;
  templates: TemplateSummary[];
  loading: boolean;
  reloadTemplates: () => Promise<void>;
  onApplied: (fields: CharacterField[]) => void;
}

/** 탭 2 오른쪽: 저장된 캐릭터 속성 양식 보관함 (회원 소유, 여러 작품에서 재사용) */
export default function TemplateLibrary({ novelId, novelTitle, templates, loading, reloadTemplates, onApplied }: Props) {
  /** undefined = 닫힘, null = 새 양식 */
  const [editing, setEditing] = useState<number | null | undefined>(undefined);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const act = async (templateId: number, fn: () => Promise<void>, fallback: string) => {
    setBusyId(templateId);
    setError(null);
    setNotice(null);
    try {
      await fn();
    } catch (err) {
      setError(errorMessage(err, fallback));
    } finally {
      setBusyId(null);
    }
  };

  const apply = (t: TemplateSummary) => {
    if (!window.confirm(`'${t.templateName}' 양식을 '${novelTitle}'에 적용할까요?\n\n양식의 속성이 이 작품 전용 속성으로 복사됩니다. 같은 이름의 속성은 건너뜁니다.`))
      return;
    act(t.templateId, async () => {
      const result = await characterApi.applyTemplate(novelId, t.templateId);
      onApplied(result.fields);
      const skipped = result.skippedFieldNames.length > 0 ? ` (같은 이름이라 건너뜀: ${result.skippedFieldNames.join(', ')})` : '';
      setNotice(`속성 ${result.addedCount}개를 추가했습니다.${skipped}`);
    }, '양식을 적용하지 못했습니다.');
  };

  const copy = (t: TemplateSummary) =>
    act(t.templateId, async () => {
      const copied = await templateApi.copy(t.templateId);
      await reloadTemplates();
      setNotice(`'${copied.templateName}'(으)로 복제했습니다.`);
    }, '양식을 복제하지 못했습니다.');

  const remove = (t: TemplateSummary) => {
    if (!window.confirm(`'${t.templateName}' 양식을 삭제할까요?\n이미 적용된 작품의 속성은 그대로 남습니다.`)) return;
    act(t.templateId, async () => {
      await templateApi.remove(t.templateId);
      await reloadTemplates();
    }, '양식을 삭제하지 못했습니다.');
  };

  return (
    <div className={`${card} space-y-4`}>
      <div className="flex items-start justify-between gap-2">
        <div>
          <h3 className="font-bold text-sm flex items-center gap-1.5">
            <Library className="w-4 h-4 text-indigo-600" /> 저장된 속성 양식
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            다른 작품에서 만든 양식을 현재 작품(<strong className="text-indigo-600 dark:text-indigo-400">{novelTitle}</strong>)에 적용할 수 있습니다.
          </p>
        </div>
        <button onClick={() => setEditing(null)} className={`${btnGhost} shrink-0`}>
          <Plus className="w-3.5 h-3.5" /> 새 양식
        </button>
      </div>

      <ErrorText message={error} />
      {notice && <p className="text-xs text-emerald-600 dark:text-emerald-400 break-keep">{notice}</p>}

      {loading ? (
        <p className="py-6 text-center text-xs text-slate-400">양식을 불러오는 중…</p>
      ) : templates.length === 0 ? (
        <p className="py-6 text-center text-xs text-slate-400">저장된 양식이 없습니다. 왼쪽에서 현재 속성 구성을 양식으로 저장해 보세요.</p>
      ) : (
        <ul className="space-y-2.5">
          {templates.map((t) => (
            <li key={t.templateId} className="p-3 rounded-xl bg-slate-50 dark:bg-slate-850 border border-slate-200/70 dark:border-slate-800 space-y-2">
              <div className="min-w-0">
                <p className="text-sm font-semibold truncate" title={t.templateName}>
                  {t.templateName}
                </p>
                <p className="text-[11px] text-slate-400">
                  항목 {t.fieldCount}개 · 수정 {t.updatedAt.slice(0, 10)}
                </p>
                {t.description && <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 line-clamp-2">{t.description}</p>}
              </div>
              <div className="flex flex-wrap gap-1.5">
                <button
                  onClick={() => apply(t)}
                  disabled={busyId === t.templateId}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
                >
                  <Wand2 className="w-3.5 h-3.5" /> 이 작품에 적용
                </button>
                <button onClick={() => setEditing(t.templateId)} className="p-1.5 rounded-lg hover:bg-slate-200/70 dark:hover:bg-slate-800" title="편집" aria-label="편집">
                  <Pencil className="w-3.5 h-3.5" />
                </button>
                <button onClick={() => copy(t)} disabled={busyId === t.templateId} className="p-1.5 rounded-lg hover:bg-slate-200/70 dark:hover:bg-slate-800" title="복제" aria-label="복제">
                  <Copy className="w-3.5 h-3.5" />
                </button>
                <button onClick={() => remove(t)} disabled={busyId === t.templateId} className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/50" title="삭제" aria-label="삭제">
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      {editing !== undefined && (
        <TemplateEditorModal
          templateId={editing}
          onClose={() => setEditing(undefined)}
          onSaved={(saved) => {
            setEditing(undefined);
            setNotice(`'${saved.templateName}' 양식을 저장했습니다.`);
            reloadTemplates().catch(() => undefined);
          }}
        />
      )}
    </div>
  );
}
