import { useEffect, useState, type FormEvent } from 'react';
import { Loader2, Save, Timer } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { EDITOR_LIMITS, validateEditorSettings } from '../../api/editorSettings';
import { loadEditorSettings, saveEditorSettings, useEditorSettings } from '../../lib/editorSettings';
import { FormAlert } from '../auth/Field';
import AccountCard, { CardLoadError, CardLoading, primaryBtn, type Msg } from './AccountCard';

const seconds = (ms: number) => `${(ms / 1000).toFixed(1)}초`;

/** 자동 저장 설정: 입력이 멈춘 뒤 저장까지 기다리는 시간 */
export default function AutosaveSettingsCard() {
  const { settings, status, error } = useEditorSettings();
  const [delay, setDelay] = useState(settings.autosaveDelayMs);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<Msg>(null);
  const L = EDITOR_LIMITS.autosaveDelayMs;

  useEffect(() => {
    setDelay(settings.autosaveDelayMs);
  }, [settings.autosaveDelayMs]);

  const changed = delay !== settings.autosaveDelayMs;

  const save = async (e: FormEvent) => {
    e.preventDefault();
    const next = { ...settings, autosaveDelayMs: delay };
    const invalid = validateEditorSettings(next);
    if (invalid) return setMsg({ kind: 'error', text: invalid });
    setBusy(true);
    setMsg(null);
    try {
      await saveEditorSettings(next);
      setMsg({ kind: 'success', text: '자동 저장 설정을 저장했습니다. 다음 입력부터 적용됩니다.' });
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '자동 저장 설정을 저장하지 못했습니다.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <AccountCard icon={Timer} title="자동 저장 설정" desc="원고 입력을 멈춘 뒤 서버에 저장하기까지 기다리는 시간입니다.">
      {status === 'idle' || status === 'loading' ? (
        <CardLoading />
      ) : status === 'error' ? (
        <CardLoadError text={error ?? '자동 저장 설정을 불러오지 못했습니다.'} onRetry={() => void loadEditorSettings(true)} />
      ) : (
        <form onSubmit={save} className="space-y-4" noValidate>
          {msg && <FormAlert kind={msg.kind}>{msg.text}</FormAlert>}
          <div>
            <div className="flex items-center justify-between mb-1">
              <label htmlFor="autosave-delay" className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                저장 대기 시간
              </label>
              <span className="text-xs tabular-nums font-semibold text-indigo-600 dark:text-indigo-400">{seconds(delay)}</span>
            </div>
            <input
              id="autosave-delay" type="range" className="w-full accent-indigo-600"
              min={L.min} max={L.max} step={L.step} value={delay} disabled={busy}
              onChange={(e) => { setDelay(Number(e.target.value)); setMsg(null); }}
            />
            <div className="flex justify-between text-[10px] text-slate-400">
              <span>{seconds(L.min)}</span>
              <span>{seconds(L.max)}</span>
            </div>
          </div>
          <ul className="text-[11px] text-slate-500 dark:text-slate-400 space-y-1 list-disc pl-4">
            <li>짧을수록 입력 내용이 빨리 저장되지만 서버 요청이 많아집니다. 길수록 요청은 줄지만 저장이 늦어집니다.</li>
            <li>
              저장에 실패해도 입력 내용은 이 브라우저에 임시 저장되고, 네트워크·서버 오류는 자동으로 다시 시도합니다.
              이 보호 기능은 설정과 관계없이 항상 켜져 있습니다.
            </li>
          </ul>
          <div className="flex justify-end">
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
