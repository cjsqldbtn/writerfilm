import { useCallback, useEffect, useState } from 'react';
import { Loader2, Pencil, Plus, RefreshCw, Save, Smartphone, Star, Trash2, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  presetApi, THEME_LABEL, toPresetInput, validatePresetInput, type PresetInput, type PreviewPreset,
} from '../../api/presets';
import { FormAlert } from '../auth/Field';
import PresetFields from './PresetFields';
import { previewStyle } from './previewUtil';

type Msg = { kind: 'error' | 'success'; text: string } | null;

const NEW_PRESET: PresetInput = {
  platformName: '',
  viewportWidthPx: 375,
  fontFamily: 'Pretendard',
  fontSizePx: 16,
  lineHeight: 1.8,
  paragraphGapPx: 16,
  indentPx: 16,
  paddingXPx: 20,
  themeMode: 'LIGHT',
};

const SAMPLE_HTML =
  '<p>낡은 반지가 손끝에서 희미하게 빛났다.</p><p>"이건… 어디서 난 거야?"</p><p>대답 대신, 그는 창밖을 바라보았다.</p>';

/** 계정 설정: 모바일 미리보기 플랫폼 프리셋 관리 (설계서 5.13, GET/POST/PUT/DELETE /api/preview-presets) */
export default function PresetSettingsCard() {
  const [presets, setPresets] = useState<PreviewPreset[] | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  /** 편집 중: presetId 또는 'new' */
  const [editing, setEditing] = useState<number | 'new' | null>(null);
  const [form, setForm] = useState<PresetInput>(NEW_PRESET);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<Msg>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      setPresets(await presetApi.list());
    } catch (err) {
      setLoadError(errorMessage(err, '미리보기 프리셋을 불러오지 못했습니다.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const run = async (task: () => Promise<string>, fallback: string) => {
    setBusy(true);
    setMsg(null);
    try {
      setMsg({ kind: 'success', text: await task() });
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, fallback) });
    } finally {
      setBusy(false);
    }
  };

  const startEdit = (p: PreviewPreset) => {
    setMsg(null);
    setEditing(p.presetId);
    setForm(toPresetInput(p));
  };

  const startNew = () => {
    setMsg(null);
    setEditing('new');
    setForm(NEW_PRESET);
  };

  const save = () => {
    const body = { ...form, platformName: form.platformName.trim(), fontFamily: form.fontFamily.trim() };
    const invalid = validatePresetInput(body);
    if (invalid) return setMsg({ kind: 'error', text: invalid });
    const target = editing;
    void run(async () => {
      if (target === 'new') {
        const created = await presetApi.create(body);
        setPresets((prev) => (prev ? [...prev, created] : [created]));
        setEditing(null);
        return `'${created.platformName}' 프리셋을 만들었습니다.`;
      }
      if (target == null) return '';
      const saved = await presetApi.update(target, body);
      setPresets((prev) => prev && prev.map((p) => (p.presetId === saved.presetId ? saved : p)));
      setEditing(null);
      return `'${saved.platformName}' 프리셋을 저장했습니다.`;
    }, '프리셋을 저장하지 못했습니다.');
  };

  const makeDefault = (p: PreviewPreset) =>
    run(async () => {
      setPresets(await presetApi.setDefault(p.presetId));
      return `'${p.platformName}'을(를) 기본 프리셋으로 지정했습니다.`;
    }, '기본 프리셋을 지정하지 못했습니다.');

  const remove = (p: PreviewPreset) => {
    if (!window.confirm(`'${p.platformName}' 프리셋을 삭제할까요?`)) return;
    void run(async () => {
      await presetApi.remove(p.presetId);
      if (editing === p.presetId) setEditing(null);
      // 기본 프리셋을 지운 경우 서버가 다른 프리셋을 기본으로 바꾸므로 목록을 다시 받는다
      setPresets(await presetApi.list());
      return `'${p.platformName}' 프리셋을 삭제했습니다.`;
    }, '프리셋을 삭제하지 못했습니다.');
  };

  const editor = (
    <div className="mt-3 p-3 rounded-xl border border-indigo-200 dark:border-indigo-900 bg-indigo-50/40 dark:bg-indigo-950/20 space-y-3">
      <div className="grid grid-cols-1 sm:grid-cols-[1fr_auto] gap-4 items-start">
        <PresetFields value={form} onChange={setForm} disabled={busy} showName />
        {validatePresetInput({ ...form, platformName: form.platformName || 'x' }) == null && (
          <div className="hidden sm:block w-[200px] overflow-hidden rounded-xl border-4 border-slate-800 dark:border-slate-700">
            <div style={{ zoom: 200 / form.viewportWidthPx }}>
              <div className="mobile-preview py-4" style={previewStyle(form)} dangerouslySetInnerHTML={{ __html: SAMPLE_HTML }} />
            </div>
          </div>
        )}
      </div>
      <div className="flex justify-end gap-2">
        <button
          type="button"
          onClick={() => setEditing(null)}
          disabled={busy}
          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
        >
          <X className="w-3.5 h-3.5" /> 취소
        </button>
        <button
          type="button"
          onClick={save}
          disabled={busy}
          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold disabled:opacity-60"
        >
          {busy ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
          {editing === 'new' ? '프리셋 추가' : '저장'}
        </button>
      </div>
    </div>
  );

  return (
    <section className="bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 rounded-2xl shadow-sm p-5 sm:p-6">
      <div className="flex items-start gap-3 mb-5">
        <div className="w-9 h-9 rounded-lg bg-indigo-50 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400 flex items-center justify-center shrink-0">
          <Smartphone className="w-4 h-4" />
        </div>
        <div className="flex-1 min-w-0">
          <h2 className="text-sm font-bold">모바일 미리보기 프리셋</h2>
          <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-0.5">
            에디터의 모바일 미리보기에서 쓰는 플랫폼별 뷰어 설정입니다. 기본 제공 값은 실제 앱과 다를 수 있는 근사값입니다.
          </p>
        </div>
        {presets && editing !== 'new' && (
          <button
            type="button"
            onClick={startNew}
            disabled={busy}
            className="shrink-0 inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
          >
            <Plus className="w-3.5 h-3.5" /> 새 프리셋
          </button>
        )}
      </div>

      {msg && (
        <div className="mb-3">
          <FormAlert kind={msg.kind}>{msg.text}</FormAlert>
        </div>
      )}

      {loading && !presets ? (
        <div className="py-6 flex justify-center text-slate-400">
          <Loader2 className="w-5 h-5 animate-spin" />
        </div>
      ) : loadError && !presets ? (
        <div className="py-4 text-center space-y-2">
          <p className="text-xs text-rose-600 dark:text-rose-400">{loadError}</p>
          <button
            type="button"
            onClick={load}
            className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
          </button>
        </div>
      ) : (
        <>
          {editing === 'new' && editor}
          <ul className="divide-y divide-slate-100 dark:divide-slate-800">
            {presets?.map((p) => (
              <li key={p.presetId} className="py-2.5">
                <div className="flex items-center gap-2">
                  <div className="flex-1 min-w-0">
                    <p className="text-xs font-semibold flex items-center gap-1.5">
                      <span className="truncate">{p.platformName}</span>
                      {p.defaultPreset && (
                        <span className="shrink-0 inline-flex items-center gap-0.5 text-[10px] font-bold px-1.5 py-0.5 rounded bg-amber-50 text-amber-700 dark:bg-amber-950 dark:text-amber-300">
                          <Star className="w-2.5 h-2.5" /> 기본
                        </span>
                      )}
                    </p>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                      {p.viewportWidthPx}px · {p.fontFamily} {p.fontSizePx}px · 줄 간격 {p.lineHeight} · 문단 {p.paragraphGapPx}px ·
                      들여쓰기 {p.indentPx}px · 여백 {p.paddingXPx}px · {THEME_LABEL[p.themeMode] ?? p.themeMode}
                    </p>
                  </div>
                  {!p.defaultPreset && (
                    <button
                      type="button"
                      onClick={() => void makeDefault(p)}
                      disabled={busy}
                      className="shrink-0 px-2 py-1 rounded-md text-[11px] font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                      title="미리보기를 열 때 처음 선택"
                    >
                      기본으로
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => startEdit(p)}
                    disabled={busy}
                    className="shrink-0 p-1.5 rounded-md text-slate-400 hover:text-slate-700 hover:bg-slate-100 dark:hover:text-slate-200 dark:hover:bg-slate-800 disabled:opacity-40"
                    aria-label={`${p.platformName} 편집`}
                  >
                    <Pencil className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => remove(p)}
                    disabled={busy || (presets?.length ?? 0) <= 1}
                    className="shrink-0 p-1.5 rounded-md text-slate-400 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 disabled:opacity-30"
                    aria-label={`${p.platformName} 삭제`}
                    title={(presets?.length ?? 0) <= 1 ? '프리셋은 최소 1개 이상 있어야 합니다.' : undefined}
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
                {editing === p.presetId && editor}
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  );
}
