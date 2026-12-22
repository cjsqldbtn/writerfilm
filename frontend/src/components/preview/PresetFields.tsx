import { useId } from 'react';
import {
  FONT_SUGGESTIONS, PRESET_LIMITS, PRESET_NUMBER_FIELDS, THEME_LABEL, type PresetInput, type PreviewTheme,
} from '../../api/presets';

interface Props {
  value: PresetInput;
  onChange: (next: PresetInput) => void;
  disabled?: boolean;
  /** 플랫폼명 입력칸 표시 (계정 설정 화면) */
  showName?: boolean;
}

const inputCls =
  'px-2 py-1 rounded-md text-xs bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500 disabled:opacity-60';

const THEMES: PreviewTheme[] = ['LIGHT', 'SEPIA', 'DARK'];

/** 프리셋 값 입력 (슬라이더 + 숫자 입력). 미리보기 패널과 계정 설정 화면이 함께 쓴다 */
export default function PresetFields({ value, onChange, disabled = false, showName = false }: Props) {
  const id = useId();
  const set = <K extends keyof PresetInput>(key: K, v: PresetInput[K]) => onChange({ ...value, [key]: v });

  return (
    <div className="space-y-2.5">
      {showName && (
        <label className="block">
          <span className="block text-[11px] font-semibold text-slate-600 dark:text-slate-300 mb-1">플랫폼명</span>
          <input
            value={value.platformName}
            onChange={(e) => set('platformName', e.target.value)}
            disabled={disabled}
            maxLength={100}
            placeholder="예: 카카오페이지"
            className={`${inputCls} w-full`}
          />
        </label>
      )}

      {PRESET_NUMBER_FIELDS.map((f) => {
        const { min, max, step } = PRESET_LIMITS[f.key];
        const v = value[f.key];
        return (
          <div key={f.key} className="grid grid-cols-[5.5rem_1fr_4.5rem] items-center gap-2">
            <label htmlFor={`${id}-${f.key}`} className="text-[11px] font-semibold text-slate-600 dark:text-slate-300">
              {f.label}
            </label>
            <input
              type="range"
              min={min}
              max={max}
              step={step}
              value={Number.isFinite(v) ? v : min}
              disabled={disabled}
              onChange={(e) => set(f.key, Number(e.target.value))}
              aria-label={`${f.label} 슬라이더`}
              className="w-full accent-indigo-600"
            />
            <div className="flex items-center gap-1">
              <input
                id={`${id}-${f.key}`}
                type="number"
                min={min}
                max={max}
                step={step}
                value={Number.isFinite(v) ? v : ''}
                disabled={disabled}
                onChange={(e) => set(f.key, e.target.value === '' ? Number.NaN : Number(e.target.value))}
                className={`${inputCls} w-full text-right`}
              />
              <span className="text-[10px] text-slate-400 w-4">{f.unit}</span>
            </div>
          </div>
        );
      })}

      <div className="grid grid-cols-[5.5rem_1fr] items-center gap-2">
        <label htmlFor={`${id}-font`} className="text-[11px] font-semibold text-slate-600 dark:text-slate-300">
          글꼴
        </label>
        <input
          id={`${id}-font`}
          value={value.fontFamily}
          onChange={(e) => set('fontFamily', e.target.value)}
          disabled={disabled}
          maxLength={100}
          list={`${id}-fonts`}
          placeholder="Pretendard"
          className={`${inputCls} w-full`}
        />
        <datalist id={`${id}-fonts`}>
          {FONT_SUGGESTIONS.map((f) => (
            <option key={f} value={f} />
          ))}
        </datalist>
      </div>

      <div className="grid grid-cols-[5.5rem_1fr] items-center gap-2">
        <span className="text-[11px] font-semibold text-slate-600 dark:text-slate-300">테마</span>
        <div className="flex gap-1" role="radiogroup" aria-label="테마">
          {THEMES.map((t) => (
            <button
              key={t}
              type="button"
              role="radio"
              aria-checked={value.themeMode === t}
              disabled={disabled}
              onClick={() => set('themeMode', t)}
              className={`flex-1 px-2 py-1 rounded-md text-[11px] font-semibold border disabled:opacity-60 ${
                value.themeMode === t
                  ? 'bg-indigo-600 border-indigo-600 text-white'
                  : 'border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800'
              }`}
            >
              {THEME_LABEL[t]}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
