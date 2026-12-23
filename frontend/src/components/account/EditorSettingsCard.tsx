import { useEffect, useState, type FormEvent } from 'react';
import { Loader2, RotateCcw, Save, Type } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  DEFAULT_EDITOR_SETTINGS, EDITOR_LIMITS, FONT_LABEL, FONT_STACK, validateEditorSettings,
  type EditorFontFamily, type EditorSettings,
} from '../../api/editorSettings';
import { editorTextStyle, loadEditorSettings, saveEditorSettings, useEditorSettings } from '../../lib/editorSettings';
import { FormAlert } from '../auth/Field';
import AccountCard, { CardLoadError, CardLoading, primaryBtn, type Msg } from './AccountCard';

type Draft = Pick<EditorSettings, 'fontFamily' | 'fontSize' | 'lineHeight' | 'editorWidth'>;

const FONTS: EditorFontFamily[] = ['SANS', 'SERIF', 'MONO'];

const SAMPLE =
  '비가 그친 골목에는 아직 물비린내가 남아 있었다. 그는 우산을 접으며 오래전 약속을 떠올렸다. "늦었네." 그녀가 웃었다. 1234567890 ABC abc';

const pick = (s: EditorSettings): Draft => ({
  fontFamily: s.fontFamily, fontSize: s.fontSize, lineHeight: s.lineHeight, editorWidth: s.editorWidth,
});

const same = (a: Draft, b: Draft) =>
  a.fontFamily === b.fontFamily && a.fontSize === b.fontSize && a.lineHeight === b.lineHeight && a.editorWidth === b.editorWidth;

function Slider({
  id, label, value, unit, min, max, step, disabled, onChange, format,
}: {
  id: string; label: string; value: number; unit: string; min: number; max: number; step: number;
  disabled?: boolean; onChange: (v: number) => void; format?: (v: number) => string;
}) {
  return (
    <div>
      <div className="flex items-center justify-between mb-1">
        <label htmlFor={id} className="text-xs font-semibold text-slate-700 dark:text-slate-300">{label}</label>
        <span className="text-xs tabular-nums text-slate-500 dark:text-slate-400">
          {format ? format(value) : value}{unit}
        </span>
      </div>
      <input
        id={id} type="range" className="w-full accent-indigo-600"
        min={min} max={max} step={step} value={value} disabled={disabled}
        onChange={(e) => onChange(Number(e.target.value))}
      />
      <div className="flex justify-between text-[10px] text-slate-400">
        <span>{format ? format(min) : min}{unit}</span>
        <span>{format ? format(max) : max}{unit}</span>
      </div>
    </div>
  );
}

/** 에디터 설정: 글꼴·글자 크기·줄 간격·본문 폭 (GET/PUT /api/members/me/editor-settings) */
export default function EditorSettingsCard() {
  const { settings, status, error } = useEditorSettings();
  const [draft, setDraft] = useState<Draft>(() => pick(settings));
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<Msg>(null);
  const saved = pick(settings);

  // 서버 값이 들어오거나 바뀌면 (다른 카드·복원) 편집 중이 아닐 때 맞춘다
  useEffect(() => {
    setDraft(pick(settings));
  }, [settings]);

  const changed = !same(draft, saved);
  const set = <K extends keyof Draft>(k: K, v: Draft[K]) => {
    setDraft((d) => ({ ...d, [k]: v }));
    setMsg(null);
  };

  const save = async (e: FormEvent) => {
    e.preventDefault();
    // 자동 저장 대기 시간은 지금 저장된 값을 그대로 보낸다
    const next: EditorSettings = { ...settings, ...draft };
    const invalid = validateEditorSettings(next);
    if (invalid) return setMsg({ kind: 'error', text: invalid });
    setBusy(true);
    setMsg(null);
    try {
      await saveEditorSettings(next);
      setMsg({ kind: 'success', text: '에디터 설정을 저장했습니다. 열려 있는 원고에도 바로 적용됩니다.' });
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '에디터 설정을 저장하지 못했습니다.') });
    } finally {
      setBusy(false);
    }
  };

  const L = EDITOR_LIMITS;
  const isDefault = same(draft, pick(DEFAULT_EDITOR_SETTINGS));

  return (
    <AccountCard icon={Type} title="에디터 설정" desc="원고 작성 화면의 글꼴과 본문 모양입니다. 미리보기·내보내기 모양에는 영향을 주지 않습니다.">
      {status === 'idle' || status === 'loading' ? (
        <CardLoading />
      ) : status === 'error' ? (
        <CardLoadError text={error ?? '에디터 설정을 불러오지 못했습니다.'} onRetry={() => void loadEditorSettings(true)} />
      ) : (
        <form onSubmit={save} className="space-y-4" noValidate>
          {msg && <FormAlert kind={msg.kind}>{msg.text}</FormAlert>}

          <fieldset>
            <legend className="text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">글꼴</legend>
            <div className="grid grid-cols-3 gap-2" role="radiogroup">
              {FONTS.map((f) => (
                <label
                  key={f}
                  className={`flex flex-col items-center gap-0.5 px-3 py-2 rounded-xl border cursor-pointer transition-colors ${
                    draft.fontFamily === f
                      ? 'border-indigo-500 bg-indigo-50 dark:bg-indigo-950/50 text-indigo-700 dark:text-indigo-300'
                      : 'border-slate-200 dark:border-slate-800 hover:bg-slate-50 dark:hover:bg-slate-800/50'
                  }`}
                >
                  <input
                    type="radio" name="editor-font" value={f} className="sr-only"
                    checked={draft.fontFamily === f} disabled={busy} onChange={() => set('fontFamily', f)}
                  />
                  <span className="text-base" style={{ fontFamily: FONT_STACK[f] }}>가나다 Aa</span>
                  <span className="text-[11px] font-semibold">{FONT_LABEL[f]}</span>
                </label>
              ))}
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">
              기기에 설치된 글꼴을 씁니다. 없으면 비슷한 기본 글꼴로 표시됩니다.
            </p>
          </fieldset>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Slider
              id="editor-font-size" label="글자 크기" unit="px" value={draft.fontSize} disabled={busy}
              min={L.fontSize.min} max={L.fontSize.max} step={L.fontSize.step} onChange={(v) => set('fontSize', v)}
            />
            <Slider
              id="editor-line-height" label="줄 간격" unit="" value={draft.lineHeight} disabled={busy}
              min={L.lineHeight.min} max={L.lineHeight.max} step={L.lineHeight.step}
              format={(v) => v.toFixed(2)}
              onChange={(v) => set('lineHeight', Math.round(v * 100) / 100)}
            />
            <Slider
              id="editor-width" label="본문 폭" unit="px" value={draft.editorWidth} disabled={busy}
              min={L.editorWidth.min} max={L.editorWidth.max} step={L.editorWidth.step} onChange={(v) => set('editorWidth', v)}
            />
          </div>

          <div>
            <p className="text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">미리보기</p>
            <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-950/40 p-4 overflow-hidden">
              <div className="writer-editor mx-auto" style={{ maxWidth: `${draft.editorWidth}px` }}>
                <div className="tiptap" style={editorTextStyle({ ...settings, ...draft })}>
                  <p>{SAMPLE}</p>
                  <p>두 번째 문단입니다. 줄 간격과 글자 크기가 원고 작성 화면에 이렇게 적용됩니다.</p>
                </div>
              </div>
            </div>
            <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-1">
              본문 폭은 화면이 충분히 넓을 때의 최대 폭입니다.
            </p>
          </div>

          <div className="flex flex-wrap justify-end gap-2">
            <button
              type="button"
              className="inline-flex items-center gap-1 px-3 py-2 text-xs font-semibold text-slate-500 hover:text-slate-700 dark:hover:text-slate-300 disabled:opacity-50"
              disabled={busy || isDefault}
              onClick={() => { setDraft(pick(DEFAULT_EDITOR_SETTINGS)); setMsg(null); }}
            >
              <RotateCcw className="w-3.5 h-3.5" /> 기본값
            </button>
            <button type="submit" className={primaryBtn} disabled={busy || !changed}>
              {busy ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
              설정 저장
            </button>
          </div>
        </form>
      )}
    </AccountCard>
  );
}
