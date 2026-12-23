import axios from 'axios';
import { api } from './client';
import type { ContractState } from './publishers';

export type MailType = 'SUBMISSION' | 'REPLY' | 'CONTRACT' | 'REVISION' | 'SETTLEMENT' | 'ETC';
export type MailDirection = 'IN' | 'OUT';
export type ProcessStatus = 'UNREAD' | 'CONFIRMED' | 'FOLLOW_UP';

export const MAIL_TYPES: MailType[] = ['SUBMISSION', 'REPLY', 'CONTRACT', 'REVISION', 'SETTLEMENT', 'ETC'];
export const MAIL_TYPE_LABEL: Record<MailType, string> = {
  SUBMISSION: '투고',
  REPLY: '회신',
  CONTRACT: '계약',
  REVISION: '수정 요청',
  SETTLEMENT: '정산',
  ETC: '기타',
};

export const DIRECTIONS: MailDirection[] = ['IN', 'OUT'];
export const DIRECTION_LABEL: Record<MailDirection, string> = { IN: '수신', OUT: '발신' };

export const PROCESS_STATUSES: ProcessStatus[] = ['UNREAD', 'CONFIRMED', 'FOLLOW_UP'];
export const PROCESS_STATUS_LABEL: Record<ProcessStatus, string> = {
  UNREAD: '확인 전',
  CONFIRMED: '확인 완료',
  FOLLOW_UP: '후속 조치 필요',
};

/** 백엔드 MailFileDto */
export interface MailFile {
  mailFileId: number;
  mailId: number;
  originalFileName: string;
  contentType: string | null;
  fileSize: number;
  uploadedAt: string;
}

/** 백엔드 MailDto (files는 상세 조회에서만) */
export interface Mail {
  mailId: number;
  publisherId: number;
  publisherName: string;
  publisherContracted: boolean;
  novelId: number | null;
  novelTitle: string | null;
  novelDeleted: boolean;
  contactName: string | null;
  emailAddress: string | null;
  mailType: MailType;
  direction: MailDirection | null;
  subject: string;
  /** 'YYYY-MM-DDTHH:mm:ss' */
  mailAt: string | null;
  processStatus: ProcessStatus;
  memo: string | null;
  createdAt: string;
  fileCount: number;
  files: MailFile[] | null;
}

export interface MailInput {
  publisherId: number;
  novelId: number | null;
  contactName: string | null;
  emailAddress: string | null;
  mailType: MailType;
  direction: MailDirection | null;
  subject: string;
  mailAt: string | null;
  processStatus: ProcessStatus;
  memo: string | null;
}

/** 목록 필터. novelId: 숫자 문자열 또는 'none'(작품 공통), 빈 값이면 전체 */
export interface MailFilters {
  publisherId: string;
  novelId: string;
  mailType: string;
  processStatus: string;
  direction: string;
  from: string;
  to: string;
  q: string;
  contractStatus: '' | ContractState;
}

export const EMPTY_FILTERS: MailFilters = {
  publisherId: '',
  novelId: '',
  mailType: '',
  processStatus: '',
  direction: '',
  from: '',
  to: '',
  q: '',
  contractStatus: '',
};

export interface MailPage {
  items: Mail[];
  total: number;
  page: number;
  size: number;
}

export interface MailUploadResult {
  uploaded: MailFile[];
  files: MailFile[];
}

/** 서버 설정(app.file.*)과 같은 업로드 제한 - 화면에서 먼저 검사하고 서버가 다시 검사한다 */
export const FILE_RULES = {
  extensions: ['eml', 'pdf', 'docx', 'xlsx', 'hwp', 'txt', 'jpg', 'png', 'zip'],
  maxSizeBytes: 20 * 1024 * 1024,
  maxPerUpload: 10,
  maxPerMail: 50,
};

/** 입력 길이 제한 (VARCHAR2 바이트 기준) */
export const MAIL_LIMITS = { subject: 300, memo: 2000, contactName: 100, emailAddress: 200 };

/** 업로드 전 검사. 문제가 있으면 메시지 목록 */
export function precheckFiles(files: File[], existingCount: number): string[] {
  const errors: string[] = [];
  if (files.length > FILE_RULES.maxPerUpload) errors.push(`한 번에 ${FILE_RULES.maxPerUpload}개까지 올릴 수 있습니다.`);
  if (existingCount + files.length > FILE_RULES.maxPerMail)
    errors.push(`메일 기록 하나에 첨부 파일은 ${FILE_RULES.maxPerMail}개까지 둘 수 있습니다. (현재 ${existingCount}개)`);
  for (const f of files) {
    const dot = f.name.lastIndexOf('.');
    const ext = dot > 0 ? f.name.slice(dot + 1).toLowerCase() : '';
    if (!FILE_RULES.extensions.includes(ext)) errors.push(`${f.name}: 허용되지 않는 형식입니다.`);
    else if (f.size === 0) errors.push(`${f.name}: 빈 파일입니다.`);
    else if (f.size > FILE_RULES.maxSizeBytes) errors.push(`${f.name}: 20MB를 넘습니다.`);
  }
  return errors;
}

export function fileSizeText(bytes: number): string {
  if (bytes >= 1024 * 1024) return `${(bytes / 1024 / 1024).toFixed(1)}MB`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)}KB`;
  return `${bytes}B`;
}

/** 필터 → 요청 파라미터 (빈 값 제외) */
function toParams(f: MailFilters, page: number, size: number) {
  const p: Record<string, string | number> = { page, size };
  (Object.keys(f) as (keyof MailFilters)[]).forEach((k) => {
    const v = f[k].trim();
    if (v) p[k] = v;
  });
  return p;
}

/** blob 응답의 오류 본문 {message}를 꺼낸다 */
async function blobErrorMessage(error: unknown, fallback: string): Promise<string> {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data;
    if (data instanceof Blob) {
      try {
        const body = JSON.parse(await data.text());
        if (body?.message) return String(body.message);
      } catch {
        /* JSON이 아니면 기본 메시지 */
      }
    }
    if (!error.response) return '서버에 연결할 수 없습니다.';
  }
  return fallback;
}

export const mailApi = {
  list: (filters: MailFilters, page: number, size: number) =>
    api.get<MailPage>('/mails', { params: toParams(filters, page, size) }).then((r) => r.data),
  get: (mailId: number) => api.get<Mail>(`/mails/${mailId}`).then((r) => r.data),
  create: (body: MailInput) => api.post<Mail>('/mails', body).then((r) => r.data),
  update: (mailId: number, body: MailInput) => api.put<Mail>(`/mails/${mailId}`, body).then((r) => r.data),
  setStatus: (mailId: number, processStatus: ProcessStatus) =>
    api.patch<Mail>(`/mails/${mailId}/status`, { processStatus }).then((r) => r.data),
  remove: (mailId: number) => api.delete<void>(`/mails/${mailId}`),

  upload: (mailId: number, files: File[], onProgress?: (percent: number) => void) => {
    const form = new FormData();
    files.forEach((f) => form.append('files', f, f.name));
    return api
      .post<MailUploadResult>(`/mails/${mailId}/files`, form, {
        onUploadProgress: (e) => {
          if (onProgress && e.total) onProgress(Math.round((e.loaded / e.total) * 100));
        },
      })
      .then((r) => r.data);
  },
  removeFile: (mailFileId: number) => api.delete<void>(`/mail-files/${mailFileId}`),

  /** 인증 헤더가 필요하므로 axios로 blob을 받아 임시 URL로 내려받는다 */
  download: async (file: Pick<MailFile, 'mailFileId' | 'originalFileName'>) => {
    try {
      const res = await api.get<Blob>(`/mail-files/${file.mailFileId}`, { responseType: 'blob' });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = file.originalFileName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (err) {
      throw new Error(await blobErrorMessage(err, '파일을 내려받지 못했습니다.'));
    }
  },
};
