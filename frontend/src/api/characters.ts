import { api } from './client';

/** 사용자 정의 속성 입력 타입 (백엔드 CharacterFieldType) */
export type FieldType = 'TEXT' | 'TEXTAREA' | 'NUMBER' | 'DATE' | 'SELECT' | 'CHECK';

export const FIELD_TYPE_LABEL: Record<FieldType, string> = {
  TEXT: '텍스트',
  TEXTAREA: '여러 줄 텍스트',
  NUMBER: '숫자',
  DATE: '날짜',
  SELECT: '선택형',
  CHECK: '체크형',
};

export const FIELD_TYPES = Object.keys(FIELD_TYPE_LABEL) as FieldType[];

/** 백엔드 VARCHAR2(BYTE) 제한 */
export const CHARACTER_LIMITS = {
  name: 100,
  fieldName: 100,
  templateName: 100,
  description: 500,
  helpText: 500,
  ageMax: 99999,
  bodyMax: 9999.9,
  maxOptions: 50,
} as const;

/** CharacterSummaryDto */
export interface CharacterSummary {
  characterId: number;
  novelId: number;
  name: string;
  age: number | null;
  height: number | null;
  weight: number | null;
}

export interface CharacterValue {
  fieldId: number;
  value: string | null;
}

export interface CharacterDetail extends CharacterSummary {
  values: CharacterValue[];
}

export interface CharacterSaveBody {
  name: string;
  age: number | null;
  height: number | null;
  weight: number | null;
  /** 생략하면 사용자 정의 값은 그대로 둔다. 포함된 속성만 갱신(빈 값은 삭제) */
  values?: CharacterValue[];
}

/** 작품 속성 정의 (CHARACTER_FIELD) */
export interface CharacterField {
  fieldId: number;
  novelId: number;
  fieldName: string;
  fieldType: FieldType;
  displayOrder: number;
  /** 필수 입력 여부 (v4.4) */
  required: boolean;
  /** 입력 도움말 */
  helpText: string | null;
  /** 선택형 선택지 (선택형이 아니면 빈 목록) */
  options: string[];
  /** 이 속성을 만든 양식 (양식이 삭제되면 null) */
  sourceTemplateId: number | null;
  /** 값이 입력된 캐릭터 수 */
  valueCount: number;
}

export interface CharacterFieldBody {
  fieldName: string;
  fieldType: FieldType;
  required?: boolean;
  helpText?: string | null;
  /** 선택형일 때 1~50개 */
  options?: string[];
  /** 값이 있는 속성의 타입·선택지 변경 확인 (없으면 409) */
  confirm?: boolean;
}

export interface ApplyTemplateResult {
  addedCount: number;
  skippedFieldNames: string[];
  fields: CharacterField[];
}

export interface TemplateSummary {
  templateId: number;
  templateName: string;
  description: string | null;
  fieldCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface TemplateField {
  templateFieldId: number;
  fieldName: string;
  fieldType: FieldType;
  required: boolean;
  displayOrder: number;
  helpText: string | null;
  options: string[];
}

export interface TemplateDetail extends TemplateSummary {
  fields: TemplateField[];
}

export interface TemplateFieldBody {
  fieldName: string;
  fieldType: FieldType;
  required: boolean;
  helpText: string | null;
  options: string[];
}

export interface TemplateSaveBody {
  templateName: string;
  description: string | null;
  /** 수정 시 생략하면 항목은 그대로 두고 이름·설명만 바뀐다 */
  fields?: TemplateFieldBody[];
}

export const characterApi = {
  list: (novelId: number) => api.get<CharacterSummary[]>(`/novels/${novelId}/characters`).then((r) => r.data),
  /** v4.5: 캐릭터 목록 순서 변경 (작품의 전체 캐릭터 ID를 원하는 순서로) */
  reorderCharacters: (novelId: number, characterIds: number[]) =>
    api.put<CharacterSummary[]>(`/novels/${novelId}/characters/order`, { characterIds }).then((r) => r.data),
  get: (characterId: number) => api.get<CharacterDetail>(`/characters/${characterId}`).then((r) => r.data),
  create: (novelId: number, body: CharacterSaveBody) =>
    api.post<CharacterDetail>(`/novels/${novelId}/characters`, body).then((r) => r.data),
  update: (characterId: number, body: CharacterSaveBody) =>
    api.put<CharacterDetail>(`/characters/${characterId}`, body).then((r) => r.data),
  remove: (characterId: number) => api.delete<void>(`/characters/${characterId}`),

  fields: (novelId: number) => api.get<CharacterField[]>(`/novels/${novelId}/character-fields`).then((r) => r.data),
  createField: (novelId: number, body: CharacterFieldBody) =>
    api.post<CharacterField>(`/novels/${novelId}/character-fields`, body).then((r) => r.data),
  updateField: (fieldId: number, body: CharacterFieldBody) =>
    api.put<CharacterField>(`/character-fields/${fieldId}`, body).then((r) => r.data),
  removeField: (fieldId: number) => api.delete<void>(`/character-fields/${fieldId}`),
  reorderFields: (novelId: number, fieldIds: number[]) =>
    api.put<CharacterField[]>(`/novels/${novelId}/character-fields/order`, { fieldIds }).then((r) => r.data),
  applyTemplate: (novelId: number, templateId: number) =>
    api
      .post<ApplyTemplateResult>(`/novels/${novelId}/character-fields/apply-template`, { templateId })
      .then((r) => r.data),
};

export const templateApi = {
  list: () => api.get<TemplateSummary[]>('/character-templates').then((r) => r.data),
  get: (templateId: number) => api.get<TemplateDetail>(`/character-templates/${templateId}`).then((r) => r.data),
  create: (body: TemplateSaveBody) => api.post<TemplateDetail>('/character-templates', body).then((r) => r.data),
  update: (templateId: number, body: TemplateSaveBody) =>
    api.put<TemplateDetail>(`/character-templates/${templateId}`, body).then((r) => r.data),
  copy: (templateId: number) =>
    api.post<TemplateDetail>(`/character-templates/${templateId}/copy`).then((r) => r.data),
  remove: (templateId: number) => api.delete<void>(`/character-templates/${templateId}`),
  /** 작품의 현재 속성 구성을 양식으로 저장 */
  saveLayout: (novelId: number, body: { templateName: string; description: string | null }) =>
    api.post<TemplateDetail>(`/novels/${novelId}/character-templates`, body).then((r) => r.data),
};
