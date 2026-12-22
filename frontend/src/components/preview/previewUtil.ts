import type { CSSProperties } from 'react';
import type { PresetInput, PreviewTheme } from '../../api/presets';

export const THEME_COLORS: Record<PreviewTheme, { bg: string; fg: string }> = {
  LIGHT: { bg: '#ffffff', fg: '#1f2328' },
  SEPIA: { bg: '#f4ecd8', fg: '#4a3b2a' },
  DARK: { bg: '#141414', fg: '#d6d6d6' },
};

function isEmptyParagraph(el: Element): boolean {
  if (el.tagName !== 'P') return false;
  if ((el.textContent ?? '').replace(/\u00a0/g, ' ').trim() !== '') return false;
  // <br>만 있는 문단도 빈 줄로 본다. 이미지 등 다른 요소가 있으면 빈 줄이 아니다
  return Array.from(el.children).every((c) => c.tagName === 'BR');
}

/** 연속된 빈 문단을 하나로 줄인다 (미리보기 임시 옵션, 원고는 바꾸지 않음) */
export function collapseEmptyParagraphs(html: string): string {
  if (!html) return html;
  const doc = new DOMParser().parseFromString(`<div>${html}</div>`, 'text/html');
  const root = doc.body.firstElementChild;
  if (!root) return html;
  let prevEmpty = false;
  for (const el of Array.from(root.children)) {
    const empty = isEmptyParagraph(el);
    if (empty && prevEmpty) el.remove();
    else prevEmpty = empty;
  }
  return root.innerHTML;
}

/** 프리셋 값을 미리보기 본문 스타일로 (본문 클래스 .mobile-preview는 index.css) */
export function previewStyle(p: PresetInput): CSSProperties {
  const colors = THEME_COLORS[p.themeMode] ?? THEME_COLORS.LIGHT;
  const font = p.fontFamily.trim();
  return {
    width: p.viewportWidthPx,
    background: colors.bg,
    color: colors.fg,
    fontFamily: font ? `${font}, sans-serif` : 'Pretendard, sans-serif',
    fontSize: p.fontSizePx,
    lineHeight: p.lineHeight,
    paddingLeft: p.paddingXPx,
    paddingRight: p.paddingXPx,
    ['--mp-gap' as string]: `${p.paragraphGapPx}px`,
    ['--mp-indent' as string]: `${p.indentPx}px`,
  };
}

export function samePresetValues(a: PresetInput, b: PresetInput): boolean {
  return (
    a.platformName === b.platformName &&
    a.viewportWidthPx === b.viewportWidthPx &&
    a.fontFamily === b.fontFamily &&
    a.fontSizePx === b.fontSizePx &&
    a.lineHeight === b.lineHeight &&
    a.paragraphGapPx === b.paragraphGapPx &&
    a.indentPx === b.indentPx &&
    a.paddingXPx === b.paddingXPx &&
    a.themeMode === b.themeMode
  );
}
