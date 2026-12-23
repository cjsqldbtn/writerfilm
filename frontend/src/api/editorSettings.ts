import { api } from './client';

/** 에디터 글꼴 (MEMBER.EDITOR_FONT_FAMILY) */
export type EditorFontFamily = 'SANS' | 'SERIF' | 'MONO';

/** 백엔드 EditorSettings - GET/PUT /api/members/me/editor-settings (DB변경_v4.6 Q7) */
export interface EditorSettings {
  fontFamily: EditorFontFamily;
  /** 글자 크기 px (12~28) */
  fontSize: number;
  /** 줄 간격 배수 (1.2~3.0) */
  lineHeight: number;
  /** 본문 최대 폭 px (560~1200) */
  editorWidth: number;
  /** 입력이 멈춘 뒤 자동 저장까지 대기 시간 ms (500~10000) */
  autosaveDelayMs: number;
}

/** EditorSettingsPolicy / MEMBER CHECK 제약과 같은 범위 */
export const EDITOR_LIMITS = {
  fontSize: { min: 12, max: 28, step: 1 },
  lineHeight: { min: 1.2, max: 3, step: 0.05 },
  editorWidth: { min: 560, max: 1200, step: 10 },
  autosaveDelayMs: { min: 500, max: 10000, step: 500 },
} as const;

/** DDL 기본값 = 기존 에디터 모습 (명조, 16px, 줄 간격 1.9, 폭 740px, 1.5초) */
export const DEFAULT_EDITOR_SETTINGS: EditorSettings = {
  fontFamily: 'SERIF',
  fontSize: 16,
  lineHeight: 1.9,
  editorWidth: 740,
  autosaveDelayMs: 1500,
};

export const FONT_LABEL: Record<EditorFontFamily, string> = {
  SANS: '고딕',
  SERIF: '명조',
  MONO: '고정폭',
};

/** 한글 글꼴을 먼저 두는 CSS font-family 목록 (설치되지 않은 글꼴은 다음 후보로 넘어간다) */
export const FONT_STACK: Record<EditorFontFamily, string> = {
  SANS: "'Pretendard', 'Noto Sans KR', 'Apple SD Gothic Neo', 'Malgun Gothic', '맑은 고딕', sans-serif",
  SERIF: "'Noto Serif KR', 'Nanum Myeongjo', '나눔명조', 'AppleMyungjo', 'Batang', '바탕', serif",
  MONO: "'D2Coding', 'Nanum Gothic Coding', '나눔고딕코딩', 'Consolas', 'Menlo', monospace",
};

/** 화면에서 먼저 검사 (서버도 같은 규칙으로 다시 검사한다). 문제가 없으면 null */
export function validateEditorSettings(s: EditorSettings): string | null {
  if (!(s.fontFamily in FONT_LABEL)) return '글꼴을 선택해 주세요.';
  const checks: [keyof typeof EDITOR_LIMITS, string, string][] = [
    ['fontSize', '글자 크기', 'px'],
    ['lineHeight', '줄 간격', '배'],
    ['editorWidth', '본문 폭', 'px'],
    ['autosaveDelayMs', '자동 저장 대기 시간', 'ms'],
  ];
  for (const [key, label, unit] of checks) {
    const v = s[key];
    const { min, max } = EDITOR_LIMITS[key];
    if (!Number.isFinite(v) || v < min || v > max) return `${label}은(는) ${min} ~ ${max}${unit} 사이여야 합니다.`;
  }
  if (!Number.isInteger(s.fontSize) || !Number.isInteger(s.editorWidth) || !Number.isInteger(s.autosaveDelayMs)) {
    return '글자 크기·본문 폭·대기 시간은 정수로 입력해 주세요.';
  }
  return null;
}

export const editorSettingsApi = {
  get: () => api.get<EditorSettings>('/members/me/editor-settings').then((r) => r.data),
  update: (body: EditorSettings) => api.put<EditorSettings>('/members/me/editor-settings', body).then((r) => r.data),
};
