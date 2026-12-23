import { TYPOGRAPHY_LIMITS, type ExportFontFamily, type ExportFormat } from '../../api/export';

interface Props {
  format: ExportFormat;
  fontFamily: ExportFontFamily;
  onFontFamily: (v: ExportFontFamily) => void;
  fontSize: string;
  onFontSize: (v: string) => void;
  lineSpacing: string;
  onLineSpacing: (v: string) => void;
  margin: string;
  onMargin: (v: string) => void;
  error: string | null;
}

const FONT_OPTIONS: { value: ExportFontFamily; label: string }[] = [
  { value: 'SANS', label: '고딕 (맑은 고딕)' },
  { value: 'SERIF', label: '명조 (바탕)' },
];

const { fontSize: FONT_SIZE, lineSpacing: LINE_SPACING, margin: MARGIN } = TYPOGRAPHY_LIMITS;

const inputCls =
  'w-full px-3 py-2 rounded-lg text-sm bg-white dark:bg-slate-850 border border-slate-200 dark:border-slate-700 focus:outline-none focus:ring-2 focus:ring-indigo-500/40 focus:border-indigo-500 disabled:opacity-60';
const labelCls = 'block text-[11px] font-semibold text-slate-500 dark:text-slate-400 mb-1';

/** DOCX/PDF 조판 옵션 (글꼴, 글자 크기, 줄 간격, 여백). 용지는 A4 고정 */
export default function ExportTypographyFields(props: Props) {
  const { format, error } = props;
  const isPdf = format === 'PDF';
  return (
    <div className="space-y-2.5">
      <span className="block text-xs font-semibold text-slate-600 dark:text-slate-300">
        서식 <span className="font-normal text-slate-400">(A4)</span>
      </span>
      <div className="grid grid-cols-2 gap-3">
        <label className="block col-span-2 sm:col-span-1">
          <span className={labelCls}>글꼴</span>
          {isPdf ? (
            <select className={inputCls} value="SANS" disabled aria-describedby="export-font-hint">
              <option value="SANS">고딕 (Noto Sans KR)</option>
            </select>
          ) : (
            <select
              className={inputCls}
              value={props.fontFamily}
              onChange={(e) => props.onFontFamily(e.target.value as ExportFontFamily)}
              aria-describedby="export-font-hint"
            >
              {FONT_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          )}
        </label>
        <label className="block">
          <span className={labelCls}>
            글자 크기 <span className="font-normal">(pt)</span>
          </span>
          <input
            type="number"
            inputMode="decimal"
            className={inputCls}
            min={FONT_SIZE.min}
            max={FONT_SIZE.max}
            step={FONT_SIZE.step}
            value={props.fontSize}
            onChange={(e) => props.onFontSize(e.target.value)}
          />
        </label>
        <label className="block">
          <span className={labelCls}>
            줄 간격 <span className="font-normal">(배)</span>
          </span>
          <input
            type="number"
            inputMode="decimal"
            className={inputCls}
            min={LINE_SPACING.min}
            max={LINE_SPACING.max}
            step={LINE_SPACING.step}
            value={props.lineSpacing}
            onChange={(e) => props.onLineSpacing(e.target.value)}
          />
        </label>
        <label className="block">
          <span className={labelCls}>
            여백 <span className="font-normal">(mm, 상하좌우)</span>
          </span>
          <input
            type="number"
            inputMode="numeric"
            className={inputCls}
            min={MARGIN.min}
            max={MARGIN.max}
            step={MARGIN.step}
            value={props.margin}
            onChange={(e) => props.onMargin(e.target.value)}
          />
        </label>
      </div>
      <p id="export-font-hint" className="text-[11px] text-slate-400">
        {isPdf
          ? 'PDF에는 Noto Sans KR(고딕) 글꼴을 넣어 만듭니다. 명조 글꼴은 PDF에서 지원하지 않습니다. 한 번에 본문 약 100만 자(6천 자 회차 기준 160화 정도)까지 만들 수 있고, 분량이 많으면 수십 초 걸릴 수 있습니다.'
          : 'DOCX에는 글꼴을 넣지 않고 이름만 지정합니다. 글꼴이 없는 컴퓨터에서는 다른 글꼴로 보일 수 있습니다.'}
      </p>
      {error && <p className="text-[11px] text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}
