import axios from 'axios';
import { api, type ApiErrorBody } from './client';

/** 결과 요약 키 (백엔드 BackupKeys) */
export type BackupKey =
  | 'previewPresets'
  | 'characterTemplates'
  | 'characterTemplateFields'
  | 'novels'
  | 'chapters'
  | 'storyboardChapters'
  | 'storyboardItems'
  | 'storyboardLinks'
  | 'storyboardRelations'
  | 'characterFields'
  | 'characters'
  | 'characterValues'
  | 'worldSettings'
  | 'worldRelations'
  | 'publishers'
  | 'contracts'
  | 'settlements'
  | 'mails'
  | 'mailAttachments'
  | 'settings';

export const BACKUP_KEY_LABEL: Record<BackupKey, string> = {
  previewPresets: '미리보기 프리셋',
  characterTemplates: '캐릭터 속성 양식',
  characterTemplateFields: '양식 항목',
  novels: '작품',
  chapters: '회차(원고)',
  storyboardChapters: '스토리보드 챕터',
  storyboardItems: '스토리보드 항목',
  storyboardLinks: '항목-회차 연결',
  storyboardRelations: '항목 간 관계',
  characterFields: '캐릭터 속성',
  characters: '캐릭터',
  characterValues: '캐릭터 속성 값',
  worldSettings: '세계관 설정',
  worldRelations: '세계관 관계',
  publishers: '출판사',
  contracts: '계약',
  settlements: '정산',
  mails: '메일 기록',
  mailAttachments: '메일 첨부 정보(파일 제외)',
  settings: '설정',
};

export type BackupCounts = Partial<Record<BackupKey, number>>;

/** 백엔드 BackupPreviewResult (POST /api/backup/preview, DB에 쓰지 않음) */
export interface BackupPreview {
  formatVersion: number;
  exportedAt: string | null;
  settingsIncluded: boolean;
  /** 복원 대상 수 (파일 안 중복·끊긴 참조는 제외) */
  counts: BackupCounts;
  /** 파일 안 문제로 건너뛸 수 */
  skipped: BackupCounts;
  presetConflicts: string[];
  templateConflicts: string[];
  publisherMerges: string[];
  presetOverflow: number;
  warnings: string[];
  notIncluded: string[];
}

/** 백엔드 BackupRestoreResult (POST /api/backup/restore) */
export interface BackupRestoreResult {
  created: BackupCounts;
  skipped: BackupCounts;
  mergedPublishers: number;
  settingsRestored: boolean;
  novelIds: number[];
  warnings: string[];
}

/** BackupFormat.MAX_REQUEST_BYTES */
export const BACKUP_MAX_BYTES = 100 * 1024 * 1024;

/** Content-Disposition에서 파일명 (filename* 우선) */
function fileNameFrom(header: string | undefined | null, fallback: string): string {
  if (!header) return fallback;
  const star = /filename\*\s*=\s*[^']*'[^']*'([^;]+)/i.exec(header);
  if (star) {
    try {
      return decodeURIComponent(star[1].trim().replace(/^"|"$/g, ''));
    } catch {
      /* filename으로 */
    }
  }
  const plain = /filename\s*=\s*"?([^";]+)"?/i.exec(header);
  return plain ? plain[1].trim() : fallback;
}

/** blob 응답의 오류 본문(JSON)을 일반 오류 형태로 바꾼다 (errorMessage가 읽을 수 있도록) */
async function unwrapBlobError(error: unknown): Promise<never> {
  if (axios.isAxiosError(error) && error.response?.data instanceof Blob) {
    try {
      error.response.data = JSON.parse(await error.response.data.text()) as ApiErrorBody;
    } catch {
      error.response.data = undefined;
    }
  }
  throw error;
}

function stamp(d = new Date()): string {
  const p = (x: number) => String(x).padStart(2, '0');
  return `${d.getFullYear()}${p(d.getMonth() + 1)}${p(d.getDate())}-${p(d.getHours())}${p(d.getMinutes())}`;
}

/** 파일 본문을 JSON 그대로 보낸다 (브라우저에서 파싱하지 않음) */
const jsonFile = (file: File) => ({ headers: { 'Content-Type': 'application/json' }, data: file });

export const backupApi = {
  /** 전체 백업 내려받기. 저장한 파일명을 돌려준다 */
  download: async (): Promise<string> => {
    try {
      const res = await api.get<Blob>('/backup', { responseType: 'blob' });
      const name = fileNameFrom(res.headers['content-disposition'] as string | undefined, `writerfilm-backup-${stamp()}.json`);
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = name;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      return name;
    } catch (err) {
      return unwrapBlobError(err);
    }
  },
  preview: (file: File) => {
    const { headers, data } = jsonFile(file);
    return api.post<BackupPreview>('/backup/preview', data, { headers }).then((r) => r.data);
  },
  restore: (file: File, restoreSettings: boolean) => {
    const { headers, data } = jsonFile(file);
    return api
      .post<BackupRestoreResult>('/backup/restore', data, { headers, params: { restoreSettings } })
      .then((r) => r.data);
  },
};

/** 요약을 정해진 순서의 [라벨, 수] 목록으로 */
export function countEntries(counts: BackupCounts): [string, number][] {
  return (Object.keys(BACKUP_KEY_LABEL) as BackupKey[])
    .filter((k) => (counts[k] ?? 0) > 0)
    .map((k) => [BACKUP_KEY_LABEL[k], counts[k] as number]);
}
