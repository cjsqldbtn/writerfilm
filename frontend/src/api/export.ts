import axios from 'axios';
import { api, type ApiErrorBody } from './client';

export type ExportFormat = 'TXT' | 'DOCX' | 'PDF';

/** SANS: DOCX 맑은 고딕 / PDF Noto Sans KR. SERIF: DOCX 바탕 (PDF는 임베드 가능한 글꼴이 Noto Sans KR뿐이라 고딕으로 만든다) */
export type ExportFontFamily = 'SANS' | 'SERIF';

/** 백엔드 ExportRequest (POST /api/novels/{novelId}/export). 생략한 값은 서버 기본값을 쓴다. */
export interface ExportOptions {
  format: ExportFormat;
  /** 비우면 전체 회차. 서버는 회차 번호 순으로 내보낸다 */
  chapterIds?: number[];
  /** true면 회차별 파일을 ZIP으로 */
  splitFiles?: boolean;
  /** 회차 제목 줄 포함 (기본 true) */
  includeTitles?: boolean;
  /** {novel} {title} {no} {no2} {no3} {no4} */
  fileNamePattern?: string;
  /** UTF-8 BOM (기본 true, Windows 메모장 호환). TXT 전용 */
  bom?: boolean;
  // ---- DOCX/PDF 조판 옵션 (TXT는 서버가 무시). 범위를 벗어나면 400 ----
  fontFamily?: ExportFontFamily;
  /** pt, 8~20 (기본 11, 0.5pt 단위) */
  fontSize?: number;
  /** 배수, 1.0~3.0 (기본 1.6) */
  lineSpacing?: number;
  /** 네 방향 공통 여백 mm, 5~50 (기본 20) */
  margin?: number;
  marginTop?: number;
  marginBottom?: number;
  marginLeft?: number;
  marginRight?: number;
}

/** 서버 ExportTypography와 같은 범위/기본값 */
export const TYPOGRAPHY_LIMITS = {
  fontSize: { min: 8, max: 20, step: 0.5, default: 11 },
  lineSpacing: { min: 1, max: 3, step: 0.1, default: 1.6 },
  margin: { min: 5, max: 50, step: 1, default: 20 },
} as const;

/** GET /api/novels/{novelId}/exports 한 건 */
export interface ExportHistoryItem {
  exportId: number;
  fileType: ExportFormat;
  /** ISO 일시 */
  createdAt: string;
}

export const DEFAULT_SPLIT_PATTERN = '{no3}_{title}';
export const DEFAULT_SINGLE_PATTERN = '{novel}_전체원고';

/** Content-Disposition에서 파일명 추출 (filename* 우선) */
export function fileNameFromDisposition(header: string | undefined | null): string | null {
  if (!header) return null;
  const star = /filename\*\s*=\s*([^']*)'[^']*'([^;]+)/i.exec(header);
  if (star) {
    try {
      return decodeURIComponent(star[2].trim().replace(/^"|"$/g, ''));
    } catch {
      /* 잘못된 인코딩이면 filename으로 */
    }
  }
  const plain = /filename\s*=\s*"((?:[^"\\]|\\.)*)"|filename\s*=\s*([^;]+)/i.exec(header);
  if (plain) return (plain[1] ?? plain[2]).trim();
  return null;
}

/** responseType 'blob'으로 받은 오류 응답 본문(JSON)을 일반 오류 형태로 바꾼다 (errorMessage가 읽을 수 있도록) */
async function unwrapBlobError(error: unknown): Promise<never> {
  if (axios.isAxiosError(error) && error.response?.data instanceof Blob) {
    try {
      const text = await error.response.data.text();
      error.response.data = JSON.parse(text) as ApiErrorBody;
    } catch {
      error.response.data = undefined;
    }
  }
  throw error;
}

function triggerDownload(blob: Blob, fileName: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  a.style.display = 'none';
  document.body.appendChild(a);
  a.click();
  a.remove();
  // 일부 브라우저는 click 직후 해제하면 다운로드가 취소되므로 잠시 뒤에 해제
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export const exportApi = {
  /** 원고를 내려받는다. 반환값은 저장한 파일명 */
  download: async (novelId: number, options: ExportOptions): Promise<string> => {
    try {
      const res = await api.post<Blob>(`/novels/${novelId}/export`, options, { responseType: 'blob' });
      const fallback = options.splitFiles ? 'manuscript.zip' : `manuscript.${options.format.toLowerCase()}`;
      const fileName = fileNameFromDisposition(res.headers['content-disposition'] as string | undefined) ?? fallback;
      triggerDownload(res.data, fileName);
      return fileName;
    } catch (error) {
      return unwrapBlobError(error);
    }
  },
  /** 최근 내보내기 이력 (최신순 최대 20건) */
  history: (novelId: number) => api.get<ExportHistoryItem[]>(`/novels/${novelId}/exports`).then((r) => r.data),
};
