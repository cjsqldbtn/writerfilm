import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { getHTMLFromFragment, type Editor } from '@tiptap/react';
import { Loader2, RefreshCw, RotateCcw, Save, SlidersHorizontal, Smartphone, Star, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import {
  presetApi, PRESET_NAME_MAX_BYTES, toPresetInput, validatePresetInput, type PresetInput, type PreviewPreset,
} from '../../api/presets';
import PresetFields from './PresetFields';
import { collapseEmptyParagraphs, previewStyle, samePresetValues } from './previewUtil';

interface Props {
  editor: Editor;
  onClose: () => void;
}

/** 입력을 멈춘 뒤 미리보기를 갱신하는 간격 */
const REFRESH_DELAY_MS = 300;

/**
 * 모바일 미리보기 (설계서 5.13): 현재 원고를 선택한 플랫폼 프리셋의 폭·글꼴·간격·테마로 보여준다.
 * 값은 임시로 바꿔 볼 수 있고, 현재 프리셋에 덮어쓰거나 새 프리셋으로 저장할 수 있다.
 * 실제 앱의 내장 글꼴·렌더링과 다를 수 있는 근사 화면이다.
 */
export default function MobilePreviewPanel({ editor, onClose }: Props) {
  const [presets, setPresets] = useState<PreviewPreset[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadToken, setLoadToken] = useState(0);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [draft, setDraft] = useState<PresetInput | null>(null);
  const [showControls, setShowControls] = useState(false);
  const [collapseEmpty, setCollapseEmpty] = useState(false);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState<{ kind: 'ok' | 'error'; text: string } | null>(null);

  // ---- 원고 HTML (입력을 멈추면 갱신) ----
  const readHtml = useCallback(
    () => (editor.isDestroyed ? '' : getHTMLFromFragment(editor.state.doc.content, editor.schema)),
    [editor],
  );
  const [html, setHtml] = useState(readHtml);
  useEffect(() => {
    let timer: number | undefined;
    const onUpdate = () => {
      window.clearTimeout(timer);
      timer = window.setTimeout(() => setHtml(readHtml()), REFRESH_DELAY_MS);
    };
    editor.on('update', onUpdate);
    return () => {
      editor.off('update', onUpdate);
      window.clearTimeout(timer);
    };
  }, [editor, readHtml]);

  const shownHtml = useMemo(() => (collapseEmpty ? collapseEmptyParagraphs(html) : html), [html, collapseEmpty]);

  // ---- 프리셋 ----
  useEffect(() => {
    let cancelled = false;
    setLoadError(null);
    presetApi
      .list()
      .then((list) => {
        if (cancelled) return;
        setPresets(list);
        const initial = list.find((p) => p.defaultPreset) ?? list[0] ?? null;
        setSelectedId((cur) => (cur != null && list.some((p) => p.presetId === cur) ? cur : (initial?.presetId ?? null)));
      })
      .catch((err) => !cancelled && setLoadError(errorMessage(err, '미리보기 프리셋을 불러오지 못했습니다.')));
    return () => {
      cancelled = true;
    };
  }, [loadToken]);

  const selected = presets?.find((p) => p.presetId === selectedId) ?? null;

  // 프리셋을 바꾸면 임시 값도 그 프리셋 값으로
  useEffect(() => {
    setDraft(selected ? toPresetInput(selected) : null);
    // selected 객체가 저장 후 새로 바뀐 경우에도 서버 값으로 맞춘다
  }, [selected]);

  const dirty = selected != null && draft != null && !samePresetValues(toPresetInput(selected), draft);

  const choose = (presetId: number) => {
    if (presetId === selectedId) return;
    if (dirty && !window.confirm('임시로 바꾼 값을 버리고 다른 프리셋으로 전환할까요?')) return;
    setMsg(null);
    setSelectedId(presetId);
  };

  const run = async (task: () => Promise<string>) => {
    setBusy(true);
    setMsg(null);
    try {
      setMsg({ kind: 'ok', text: await task() });
    } catch (err) {
      setMsg({ kind: 'error', text: errorMessage(err, '프리셋을 저장하지 못했습니다.') });
    } finally {
      setBusy(false);
    }
  };

  const saveCurrent = () => {
    if (!selected || !draft) return;
    const invalid = validatePresetInput(draft);
    if (invalid) return setMsg({ kind: 'error', text: invalid });
    if (!window.confirm(`'${selected.platformName}' 프리셋을 지금 값으로 덮어쓸까요?`)) return;
    void run(async () => {
      const saved = await presetApi.update(selected.presetId, draft);
      setPresets((prev) => prev && prev.map((p) => (p.presetId === saved.presetId ? saved : p)));
      return `'${saved.platformName}' 프리셋을 저장했습니다.`;
    });
  };

  const saveAsNew = () => {
    if (!draft) return;
    const name = window.prompt('새 프리셋 이름을 입력해 주세요.', `${draft.platformName} (사용자)`);
    if (name == null) return;
    const body = { ...draft, platformName: name.trim() };
    const invalid = validatePresetInput(body);
    if (invalid) return setMsg({ kind: 'error', text: invalid });
    void run(async () => {
      const created = await presetApi.create(body);
      // 원래 프리셋은 그대로 두고 새 프리셋을 선택한다
      setPresets((prev) => (prev ? [...prev, created] : [created]));
      setSelectedId(created.presetId);
      return `'${created.platformName}' 프리셋을 만들었습니다.`;
    });
  };

  // ---- 미리보기 폭 맞춤 (패널보다 넓으면 축소해서 보여준다) ----
  const stageRef = useRef<HTMLDivElement>(null);
  const [stageWidth, setStageWidth] = useState(0);
  useEffect(() => {
    const el = stageRef.current;
    if (!el) return;
    const ro = new ResizeObserver(() => setStageWidth(el.clientWidth));
    ro.observe(el);
    setStageWidth(el.clientWidth);
    return () => ro.disconnect();
  }, [presets]);

  const frameWidth = draft && Number.isFinite(draft.viewportWidthPx) ? draft.viewportWidthPx : 375;
  const zoom = stageWidth > 0 ? Math.min(1, (stageWidth - 24) / (frameWidth + 16)) : 1;
  const validDraft = draft != null && validatePresetInput({ ...draft, platformName: draft.platformName || 'x' }) == null;

  return (
    <div className="h-full flex flex-col bg-white dark:bg-slate-900">
      <div className="px-3 py-2.5 border-b border-slate-200 dark:border-slate-800 flex items-center gap-2 shrink-0">
        <Smartphone className="w-4 h-4 text-indigo-600" />
        <h2 className="text-sm font-bold flex-1 truncate">모바일 미리보기</h2>
        <button
          onClick={() => setShowControls((v) => !v)}
          aria-pressed={showControls}
          className={`p-1.5 rounded-lg ${showControls ? 'bg-indigo-50 text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300' : 'hover:bg-slate-100 dark:hover:bg-slate-800'}`}
          title="뷰어 설정 조정"
          aria-label="뷰어 설정 조정"
        >
          <SlidersHorizontal className="w-3.5 h-3.5" />
        </button>
        <button onClick={onClose} className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800" aria-label="닫기">
          <X className="w-4 h-4" />
        </button>
      </div>

      {presets == null ? (
        <div className="flex-1 flex flex-col items-center justify-center gap-2 p-6 text-center">
          {loadError ? (
            <>
              <p className="text-xs text-red-600 dark:text-red-400">{loadError}</p>
              <button
                onClick={() => setLoadToken((t) => t + 1)}
                className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:underline"
              >
                <RefreshCw className="w-3.5 h-3.5" /> 다시 시도
              </button>
            </>
          ) : (
            <p className="text-xs text-slate-400 flex items-center gap-1.5">
              <Loader2 className="w-4 h-4 animate-spin" /> 프리셋을 불러오는 중…
            </p>
          )}
        </div>
      ) : (
        <>
          {/* 플랫폼 전환 탭 */}
          <div className="px-3 py-2 border-b border-slate-200 dark:border-slate-800 flex gap-1.5 overflow-x-auto shrink-0" role="tablist" aria-label="플랫폼 프리셋">
            {presets.map((p) => (
              <button
                key={p.presetId}
                role="tab"
                aria-selected={p.presetId === selectedId}
                onClick={() => choose(p.presetId)}
                className={`shrink-0 inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold border whitespace-nowrap ${
                  p.presetId === selectedId
                    ? 'bg-indigo-600 border-indigo-600 text-white'
                    : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                }`}
                title={p.defaultPreset ? '기본 프리셋' : undefined}
              >
                {p.defaultPreset && <Star className="w-3 h-3" />}
                {p.platformName}
              </button>
            ))}
          </div>

          <div className="px-3 py-2 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center gap-x-3 gap-y-1.5 text-[11px] shrink-0">
            <label className="inline-flex items-center gap-1.5 cursor-pointer select-none">
              <input
                type="checkbox"
                checked={collapseEmpty}
                onChange={(e) => setCollapseEmpty(e.target.checked)}
                className="accent-indigo-600"
              />
              연속 빈 줄을 한 줄로 보기 (임시)
            </label>
            {dirty && <span className="font-semibold text-amber-600 dark:text-amber-400">임시 변경 중</span>}
          </div>

          {showControls && draft && (
            <div className="px-3 py-3 border-b border-slate-200 dark:border-slate-800 space-y-3 shrink-0 max-h-[45%] overflow-y-auto">
              <PresetFields value={draft} onChange={setDraft} disabled={busy} />
              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  onClick={() => selected && setDraft(toPresetInput(selected))}
                  disabled={busy || !dirty}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 dark:border-slate-700 text-[11px] font-semibold hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-40"
                >
                  <RotateCcw className="w-3 h-3" /> 되돌리기
                </button>
                <button
                  onClick={saveCurrent}
                  disabled={busy || !dirty || !selected}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white text-[11px] font-semibold disabled:opacity-40"
                >
                  {busy ? <Loader2 className="w-3 h-3 animate-spin" /> : <Save className="w-3 h-3" />} 현재 프리셋에 저장
                </button>
                <button
                  onClick={saveAsNew}
                  disabled={busy}
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-indigo-200 dark:border-indigo-900 text-indigo-700 dark:text-indigo-300 text-[11px] font-semibold hover:bg-indigo-50 dark:hover:bg-indigo-950/40 disabled:opacity-40"
                  title={`이름은 최대 ${PRESET_NAME_MAX_BYTES}바이트`}
                >
                  새 프리셋으로 저장
                </button>
              </div>
            </div>
          )}

          {msg && (
            <p
              className={`px-3 py-1.5 border-b text-[11px] shrink-0 ${
                msg.kind === 'ok'
                  ? 'bg-emerald-50 dark:bg-emerald-950/40 border-emerald-200 dark:border-emerald-900 text-emerald-700 dark:text-emerald-300'
                  : 'bg-red-50 dark:bg-red-950/40 border-red-200 dark:border-red-900 text-red-700 dark:text-red-300'
              }`}
            >
              {msg.text}
            </p>
          )}

          {/* 휴대폰 화면 */}
          <div ref={stageRef} className="flex-1 overflow-auto bg-slate-100 dark:bg-slate-950 p-3">
            {draft && validDraft ? (
              <div className="mx-auto w-fit" style={{ zoom }}>
                <div className="rounded-[28px] border-[8px] border-slate-800 dark:border-slate-700 shadow-xl overflow-hidden">
                  <div
                    className="mobile-preview min-h-[560px] py-6"
                    style={previewStyle(draft)}
                    // 에디터 스키마로 직렬화한 본인 원고 HTML (허용된 노드·속성만 포함)
                    dangerouslySetInnerHTML={{ __html: shownHtml || '<p></p>' }}
                  />
                </div>
                <p className="mt-2 text-center text-[10px] text-slate-400">
                  {frameWidth}px{zoom < 1 ? ` · ${Math.round(zoom * 100)}% 축소 표시` : ''} · 실제 앱과 다를 수 있는 근사 화면
                </p>
              </div>
            ) : (
              <p className="py-10 text-center text-xs text-slate-400">
                {draft ? '설정 값이 허용 범위를 벗어났습니다.' : '프리셋을 선택해 주세요.'}
              </p>
            )}
          </div>
        </>
      )}
    </div>
  );
}
