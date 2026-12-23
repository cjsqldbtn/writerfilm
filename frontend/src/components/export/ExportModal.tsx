import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Download, X } from 'lucide-react';
import { errorMessage } from '../../api/client';
import { chapterApi, type ChapterSummary } from '../../api/chapters';
import {
  DEFAULT_SINGLE_PATTERN,
  DEFAULT_SPLIT_PATTERN,
  TYPOGRAPHY_LIMITS,
  exportApi,
  type ExportFontFamily,
  type ExportFormat,
  type ExportHistoryItem,
} from '../../api/export';
import ExportHistoryList from './ExportHistoryList';
import ExportTypographyFields from './ExportTypographyFields';

interface Props {
  novelId: number;
  novelTitle: string;
  onClose: () => void;
  /** 처음에 선택해 둘 회차 (없으면 전체 선택) */
  initialChapterIds?: number[];
}

const FORMATS: { value: ExportFormat; label: string; hint: string }[] = [
  { value: 'TXT', label: 'TXT', hint: '텍스트' },
  { value: 'DOCX', label: 'DOCX', hint: 'Word' },
  { value: 'PDF', label: 'PDF', hint: '보관용' },
];

const { fontSize: FONT_SIZE, lineSpacing: LINE_SPACING, margin: MARGIN } = TYPOGRAPHY_LIMITS;

/** 숫자 입력 검증: 비었거나 범위 밖이면 null */
function parseInRange(value: string, min: number, max: number): number | null {
  if (value.trim() === '') return null;
  const n = Number(value);
  return Number.isFinite(n) && n >= min && n <= max ? n : null;
}

const PATTERN_MAX = 200;
const NAME_MAX = 100;

const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500';

/** 서버 ExportFileNames와 같은 규칙의 미리보기용 구현 */
function applyPattern(pattern: string, novel: string, no: number | null, title: string | null): string {
  const pad = (w: number) => (no == null ? '' : String(no).padStart(w, '0'));
  return pattern.replace(/\{(novel|title|no|no2|no3|no4)\}/g, (_, token: string) => {
    switch (token) {
      case 'novel':
        return novel;
      case 'title':
        return no == null ? '' : (title ?? '');
      case 'no':
        return no == null ? '' : String(no);
      case 'no2':
        return pad(2);
      case 'no3':
        return pad(3);
      default:
        return pad(4);
    }
  });
}

function sanitize(name: string): string {
  let s = name
    .replace(/[\t\r\n]/g, ' ')
    .replace(/[\u0000-\u001f\u007f-\u009f\\/:*?"<>|]/g, '')
    .replace(/\s/g, ' ')
    .replace(/ {2,}/g, ' ')
    .replace(/^[ .]+|[ .]+$/g, '');
  const chars = Array.from(s);
  if (chars.length > NAME_MAX) s = chars.slice(0, NAME_MAX).join('').replace(/[ .]+$/, '');
  if (!s || /^(CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])$/i.test(s)) return 'untitled';
  return s;
}

const hasChapterToken = (p: string) => /\{(no|no2|no3|no4|title)\}/.test(p);

export default function ExportModal({ novelId, novelTitle, onClose, initialChapterIds }: Props) {
  // 처음 열릴 때의 선택만 쓴다 (부모가 매번 새 배열을 넘겨도 목록을 다시 불러오지 않도록)
  const [initialIds] = useState(initialChapterIds);
  const [chapters, setChapters] = useState<ChapterSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [selected, setSelected] = useState<Set<number>>(new Set());

  const [format, setFormat] = useState<ExportFormat>('TXT');
  const [splitFiles, setSplitFiles] = useState(false);
  const [includeTitles, setIncludeTitles] = useState(true);
  const [bom, setBom] = useState(true);
  const [pattern, setPattern] = useState(DEFAULT_SINGLE_PATTERN);
  // DOCX/PDF 조판 옵션 (입력 중 값을 그대로 두기 위해 문자열로 보관)
  const [fontFamily, setFontFamily] = useState<ExportFontFamily>('SANS');
  const [fontSize, setFontSize] = useState(String(FONT_SIZE.default));
  const [lineSpacing, setLineSpacing] = useState(String(LINE_SPACING.default));
  const [margin, setMargin] = useState(String(MARGIN.default));

  const [history, setHistory] = useState<ExportHistoryItem[] | null>(null);
  const [historyError, setHistoryError] = useState(false);

  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    chapterApi
      .list(novelId)
      .then((list) => {
        if (cancelled) return;
        setChapters(list);
        const ids = list.map((c) => c.chapterId);
        const initial = initialIds?.length ? ids.filter((id) => initialIds.includes(id)) : ids;
        setSelected(new Set(initial));
      })
      .catch((err) => {
        if (!cancelled) setLoadError(errorMessage(err, '회차 목록을 불러오지 못했습니다.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [novelId, initialIds]);

  const loadHistory = useCallback(() => {
    exportApi
      .history(novelId)
      .then((list) => {
        setHistory(list);
        setHistoryError(false);
      })
      .catch(() => setHistoryError(true));
  }, [novelId]);

  useEffect(() => {
    loadHistory();
  }, [loadHistory]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !exporting) onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose, exporting]);

  const allSelected = chapters.length > 0 && selected.size === chapters.length;
  const someSelected = selected.size > 0 && !allSelected;

  const toggleAll = () => {
    setSelected(allSelected ? new Set() : new Set(chapters.map((c) => c.chapterId)));
  };

  const toggle = (id: number) => {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const changeSplit = (value: boolean) => {
    setSplitFiles(value);
    // 사용자가 바꾸지 않은 기본 규칙이면 모드에 맞는 기본값으로 바꿔 준다
    const trimmed = pattern.trim();
    if (value && (trimmed === '' || trimmed === DEFAULT_SINGLE_PATTERN)) setPattern(DEFAULT_SPLIT_PATTERN);
    if (!value && (trimmed === '' || trimmed === DEFAULT_SPLIT_PATTERN)) setPattern(DEFAULT_SINGLE_PATTERN);
  };

  const effectivePattern = pattern.trim() || (splitFiles ? DEFAULT_SPLIT_PATTERN : DEFAULT_SINGLE_PATTERN);
  const patternError =
    pattern.length > PATTERN_MAX
      ? `파일명 규칙은 ${PATTERN_MAX}자 이하여야 합니다.`
      : splitFiles && !hasChapterToken(effectivePattern)
        ? '회차별 파일 분리 시 {no}, {no3} 또는 {title} 토큰이 필요합니다.'
        : null;

  const typographic = format !== 'TXT';
  const parsedFontSize = parseInRange(fontSize, FONT_SIZE.min, FONT_SIZE.max);
  const parsedLineSpacing = parseInRange(lineSpacing, LINE_SPACING.min, LINE_SPACING.max);
  const parsedMargin = parseInRange(margin, MARGIN.min, MARGIN.max);
  const parsedMarginInt = parsedMargin != null && Number.isInteger(parsedMargin) ? parsedMargin : null;
  const typographyError = !typographic
    ? null
    : parsedFontSize == null
      ? `글자 크기는 ${FONT_SIZE.min}~${FONT_SIZE.max}pt 사이로 입력해 주세요.`
      : parsedLineSpacing == null
        ? `줄 간격은 ${LINE_SPACING.min.toFixed(1)}~${LINE_SPACING.max.toFixed(1)} 사이로 입력해 주세요.`
        : parsedMarginInt == null
          ? `여백은 ${MARGIN.min}~${MARGIN.max}mm 사이의 정수로 입력해 주세요.`
          : null;

  const preview = useMemo(() => {
    const ext = format.toLowerCase();
    if (!splitFiles) return [`${sanitize(applyPattern(effectivePattern, novelTitle, null, null))}.${ext}`];
    const picked = chapters.filter((c) => selected.has(c.chapterId)).slice(0, 3);
    const dir = `${sanitize(novelTitle)}.zip › ${sanitize(novelTitle)}/Chapters/`;
    return picked.map(
      (c) => `${dir}${sanitize(applyPattern(effectivePattern, novelTitle, c.chapterNo, c.title))}.${ext}`,
    );
  }, [format, splitFiles, effectivePattern, novelTitle, chapters, selected]);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (selected.size === 0) return setError('내보낼 회차를 하나 이상 선택해 주세요.');
    if (patternError) return setError(patternError);
    if (typographyError) return setError(typographyError);
    setExporting(true);
    setError(null);
    setDone(null);
    try {
      const fileName = await exportApi.download(novelId, {
        format,
        // 전체 선택이면 생략해 서버가 전체 회차를 내보내게 한다
        chapterIds: allSelected ? undefined : chapters.filter((c) => selected.has(c.chapterId)).map((c) => c.chapterId),
        splitFiles,
        includeTitles,
        fileNamePattern: pattern.trim() || undefined,
        ...(typographic
          ? {
              // PDF는 Noto Sans KR만 임베드하므로 고딕으로 보낸다
              fontFamily: format === 'PDF' ? 'SANS' : fontFamily,
              fontSize: parsedFontSize ?? undefined,
              lineSpacing: parsedLineSpacing ?? undefined,
              margin: parsedMarginInt ?? undefined,
            }
          : { bom }),
      });
      setDone(`${fileName} 파일을 내려받았습니다.`);
      loadHistory();
    } catch (err) {
      setError(errorMessage(err, '원고를 내보내지 못했습니다.'));
    } finally {
      setExporting(false);
    }
  };

  const checkCls = 'accent-indigo-600 w-4 h-4 shrink-0';
  const labelCls = 'block text-xs font-semibold text-slate-600 dark:text-slate-300 mb-1.5';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/40 p-0 sm:p-4"
      onClick={() => !exporting && onClose()}
    >
      <form
        onSubmit={submit}
        onClick={(e) => e.stopPropagation()}
        className="w-full sm:max-w-lg max-h-[92vh] flex flex-col bg-white dark:bg-slate-900 rounded-t-2xl sm:rounded-2xl border border-slate-200/80 dark:border-slate-800 shadow-xl"
      >
        <div className="px-5 py-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <div className="min-w-0">
            <h3 className="font-bold text-sm">원고 내보내기</h3>
            <p className="text-[11px] text-slate-400 truncate">{novelTitle}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            disabled={exporting}
            className="p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
            aria-label="닫기"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-5 overflow-y-auto">
          <div>
            <span className={labelCls}>형식</span>
            <div className="flex gap-2" role="radiogroup" aria-label="내보내기 형식">
              {FORMATS.map((f) => (
                <button
                  key={f.value}
                  type="button"
                  role="radio"
                  aria-checked={format === f.value}
                  onClick={() => setFormat(f.value)}
                  className={`flex-1 px-3 py-2 rounded-lg text-xs font-semibold border ${
                    format === f.value
                      ? 'border-indigo-500 bg-indigo-50 text-indigo-700 dark:bg-indigo-950/40 dark:text-indigo-300'
                      : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                  } disabled:opacity-50 disabled:cursor-not-allowed`}
                >
                  {f.label}
                  <span className="ml-1 font-normal text-[10px] text-slate-400">{f.hint}</span>
                </button>
              ))}
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <span className="text-xs font-semibold text-slate-600 dark:text-slate-300">
                회차 선택 <span className="font-normal text-slate-400">({selected.size}/{chapters.length})</span>
              </span>
              {chapters.length > 0 && (
                <label className="flex items-center gap-1.5 text-xs text-slate-600 dark:text-slate-300 cursor-pointer">
                  <input
                    type="checkbox"
                    className={checkCls}
                    checked={allSelected}
                    ref={(el) => {
                      if (el) el.indeterminate = someSelected;
                    }}
                    onChange={toggleAll}
                  />
                  전체 선택
                </label>
              )}
            </div>
            <div className="max-h-52 overflow-y-auto rounded-lg border border-slate-200 dark:border-slate-700 divide-y divide-slate-100 dark:divide-slate-800">
              {loading ? (
                <p className="px-3 py-4 text-xs text-slate-400 text-center">회차 목록을 불러오는 중…</p>
              ) : loadError ? (
                <p className="px-3 py-4 text-xs text-red-600 dark:text-red-400 text-center">{loadError}</p>
              ) : chapters.length === 0 ? (
                <p className="px-3 py-4 text-xs text-slate-400 text-center">내보낼 회차가 없습니다.</p>
              ) : (
                chapters.map((c) => (
                  <label
                    key={c.chapterId}
                    className="flex items-center gap-2.5 px-3 py-2 text-sm cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800/60"
                  >
                    <input
                      type="checkbox"
                      className={checkCls}
                      checked={selected.has(c.chapterId)}
                      onChange={() => toggle(c.chapterId)}
                    />
                    <span className="text-xs text-slate-400 tabular-nums w-10 shrink-0">{c.chapterNo}화</span>
                    <span className="flex-1 min-w-0 truncate">{c.title || '(제목 없음)'}</span>
                    <span className="text-[11px] text-slate-400 tabular-nums shrink-0">
                      {c.wordCount.toLocaleString()}자
                    </span>
                  </label>
                ))
              )}
            </div>
          </div>

          <div className="space-y-2.5">
            <span className={labelCls}>옵션</span>
            <label className="flex items-start gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                className={`${checkCls} mt-0.5`}
                checked={splitFiles}
                onChange={(e) => changeSplit(e.target.checked)}
              />
              <span>
                회차별 파일로 나누기
                <span className="block text-[11px] text-slate-400">회차마다 파일을 만들어 ZIP으로 묶어 내려받습니다.</span>
              </span>
            </label>
            <label className="flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                className={checkCls}
                checked={includeTitles}
                onChange={(e) => setIncludeTitles(e.target.checked)}
              />
              회차 제목 포함
            </label>
            {format === 'TXT' && (
              <label className="flex items-start gap-2 text-sm cursor-pointer">
                <input type="checkbox" className={`${checkCls} mt-0.5`} checked={bom} onChange={(e) => setBom(e.target.checked)} />
                <span>
                  UTF-8 BOM 추가
                  <span className="block text-[11px] text-slate-400">
                    Windows 메모장 등에서 한글이 깨지지 않도록 파일 앞에 표식을 넣습니다.
                  </span>
                </span>
              </label>
            )}
          </div>

          {typographic && (
            <ExportTypographyFields
              format={format}
              fontFamily={fontFamily}
              onFontFamily={setFontFamily}
              fontSize={fontSize}
              onFontSize={setFontSize}
              lineSpacing={lineSpacing}
              onLineSpacing={setLineSpacing}
              margin={margin}
              onMargin={setMargin}
              error={typographyError}
            />
          )}

          <label className="block">
            <span className={labelCls}>파일명 규칙</span>
            <input
              value={pattern}
              maxLength={PATTERN_MAX}
              onChange={(e) => setPattern(e.target.value)}
              className={inputCls}
              placeholder={splitFiles ? DEFAULT_SPLIT_PATTERN : DEFAULT_SINGLE_PATTERN}
            />
            <span className="block mt-1 text-[11px] text-slate-400">
              {'{novel}'} 작품명 · {'{title}'} 회차 제목 · {'{no}'} 회차 번호 · {'{no3}'} 001 형식
              {!splitFiles && ' (한 파일로 내보낼 때는 회차 토큰이 비어 있습니다)'}
            </span>
            {patternError ? (
              <span className="block mt-1 text-[11px] text-red-600 dark:text-red-400">{patternError}</span>
            ) : (
              preview.length > 0 && (
                <div className="mt-2 rounded-lg bg-slate-50 dark:bg-slate-850 px-3 py-2 text-[11px] text-slate-500 dark:text-slate-400 space-y-0.5">
                  <span className="font-semibold">미리보기</span>
                  {preview.map((p, i) => (
                    <p key={i} className="truncate font-mono" title={p}>
                      {p}
                    </p>
                  ))}
                  {splitFiles && selected.size > preview.length && <p>… 외 {selected.size - preview.length}개</p>}
                </div>
              )
            )}
          </label>

          {error && (
            <p className="text-xs text-red-600 dark:text-red-400 bg-red-50 dark:bg-red-950/40 rounded-lg px-3 py-2">{error}</p>
          )}
          {done && (
            <p className="text-xs text-emerald-700 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/40 rounded-lg px-3 py-2">
              {done}
            </p>
          )}

          <ExportHistoryList history={history} failed={historyError} />
        </div>

        <div className="px-5 py-4 flex justify-end gap-2 border-t border-slate-100 dark:border-slate-800">
          <button
            type="button"
            onClick={onClose}
            disabled={exporting}
            className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-50"
          >
            닫기
          </button>
          <button
            type="submit"
            disabled={
              exporting || loading || !!loadError || selected.size === 0 || !!patternError || !!typographyError
            }
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
          >
            <Download className="w-3.5 h-3.5" />
            {exporting ? (typographic ? '문서를 만드는 중…' : '내보내는 중…') : '내보내기'}
          </button>
        </div>
      </form>
    </div>
  );
}
