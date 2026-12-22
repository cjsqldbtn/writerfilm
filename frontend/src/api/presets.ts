import { api } from './client';

/** 미리보기 배경/글자 테마 (MOBILE_PREVIEW_PRESET.THEME_MODE) */
export type PreviewTheme = 'LIGHT' | 'SEPIA' | 'DARK';

/** 백엔드 PresetRequest - 기본 프리셋 지정은 setDefault로 따로 한다 */
export interface PresetInput {
  platformName: string;
  viewportWidthPx: number;
  fontFamily: string;
  fontSizePx: number;
  lineHeight: number;
  paragraphGapPx: number;
  indentPx: number;
  paddingXPx: number;
  themeMode: PreviewTheme;
}

/** 백엔드 PresetDto (설계서 5.13) */
export interface PreviewPreset extends PresetInput {
  presetId: number;
  /** 미리보기를 열 때 처음 선택되는 프리셋 */
  defaultPreset: boolean;
  createdAt: string;
  updatedAt: string;
}

/** PresetRules와 같은 범위 */
export const PRESET_LIMITS = {
  viewportWidthPx: { min: 280, max: 800, step: 1 },
  fontSizePx: { min: 10, max: 30, step: 0.5 },
  lineHeight: { min: 1, max: 3, step: 0.05 },
  paragraphGapPx: { min: 0, max: 100, step: 1 },
  indentPx: { min: 0, max: 100, step: 1 },
  paddingXPx: { min: 0, max: 100, step: 1 },
} as const;

export type PresetNumberKey = keyof typeof PRESET_LIMITS;

export const PRESET_NAME_MAX_BYTES = 100;
export const PRESET_FONT_MAX_BYTES = 100;

export const PRESET_NUMBER_FIELDS: { key: PresetNumberKey; label: string; unit: string }[] = [
  { key: 'viewportWidthPx', label: '화면 가로 폭', unit: 'px' },
  { key: 'fontSizePx', label: '글자 크기', unit: 'px' },
  { key: 'lineHeight', label: '줄 간격', unit: '배' },
  { key: 'paragraphGapPx', label: '문단 간격', unit: 'px' },
  { key: 'indentPx', label: '들여쓰기', unit: 'px' },
  { key: 'paddingXPx', label: '좌우 여백', unit: 'px' },
];

export const THEME_LABEL: Record<PreviewTheme, string> = {
  LIGHT: '라이트',
  SEPIA: '세피아',
  DARK: '다크',
};

/** 글꼴 입력 제안 (설치되지 않은 글꼴은 브라우저 기본 글꼴로 표시된다) */
export const FONT_SUGGESTIONS = [
  'Pretendard',
  'Noto Sans KR',
  'Noto Serif KR',
  'Nanum Gothic',
  'Nanum Myeongjo',
  'RIDIBatang',
  'Malgun Gothic',
  'sans-serif',
  'serif',
];

export function toPresetInput(p: PresetInput): PresetInput {
  return {
    platformName: p.platformName,
    viewportWidthPx: p.viewportWidthPx,
    fontFamily: p.fontFamily,
    fontSizePx: p.fontSizePx,
    lineHeight: p.lineHeight,
    paragraphGapPx: p.paragraphGapPx,
    indentPx: p.indentPx,
    paddingXPx: p.paddingXPx,
    themeMode: p.themeMode,
  };
}

/** 화면에서 먼저 검사 (서버도 같은 규칙으로 다시 검사한다). 문제가 없으면 null */
export function validatePresetInput(p: PresetInput): string | null {
  const name = p.platformName.trim();
  if (!name) return '플랫폼명을 입력해 주세요.';
  if (new TextEncoder().encode(name).length > PRESET_NAME_MAX_BYTES) return '플랫폼명이 너무 깁니다. (한글 약 33자)';
  if (/[;{}<>\\]/.test(p.fontFamily)) return '글꼴 이름에 사용할 수 없는 문자가 있습니다.';
  if (new TextEncoder().encode(p.fontFamily.trim()).length > PRESET_FONT_MAX_BYTES) return '글꼴 이름이 너무 깁니다.';
  for (const f of PRESET_NUMBER_FIELDS) {
    const v = p[f.key];
    const { min, max } = PRESET_LIMITS[f.key];
    if (!Number.isFinite(v) || v < min || v > max) return `${f.label}은(는) ${min} ~ ${max}${f.unit} 사이여야 합니다.`;
  }
  return null;
}

export const presetApi = {
  list: () => api.get<PreviewPreset[]>('/preview-presets').then((r) => r.data),
  create: (body: PresetInput) => api.post<PreviewPreset>('/preview-presets', body).then((r) => r.data),
  update: (presetId: number, body: PresetInput) =>
    api.put<PreviewPreset>(`/preview-presets/${presetId}`, body).then((r) => r.data),
  remove: (presetId: number) => api.delete<void>(`/preview-presets/${presetId}`),
  /** 기본 프리셋 지정. 바뀐 전체 목록을 돌려준다 */
  setDefault: (presetId: number) =>
    api.put<PreviewPreset[]>(`/preview-presets/${presetId}/default`).then((r) => r.data),
};
