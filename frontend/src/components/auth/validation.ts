/**
 * 백엔드 MemberPolicy와 같은 규칙.
 * DB 컬럼이 VARCHAR2 BYTE 단위라 글자 수와 함께 UTF-8 바이트 수도 확인한다(한글 1자 = 3바이트).
 */
export const PASSWORD_MIN_LENGTH = 8;
export const PASSWORD_MAX_BYTES = 72;
export const PEN_NAME_MAX = 20;
export const LOGIN_ID_MAX = 50;

const encoder = new TextEncoder();
export const utf8Bytes = (s: string) => encoder.encode(s).length;

export function validateLoginId(raw: string): string | null {
  const v = raw.trim();
  if (!v) return '아이디를 입력해 주세요.';
  if (v.length > LOGIN_ID_MAX) return '아이디는 50자 이하여야 합니다.';
  if (utf8Bytes(v) > LOGIN_ID_MAX) return '아이디가 너무 깁니다. (최대 50바이트, 한글 약 16자)';
  return null;
}

export function validatePenName(raw: string): string | null {
  const v = raw.trim();
  if (!v) return '필명을 입력해 주세요.';
  if (v.length > PEN_NAME_MAX) return '필명은 20자 이하여야 합니다.';
  if (utf8Bytes(v) > PEN_NAME_MAX) return '필명이 너무 깁니다. (최대 20바이트, 한글 약 6자)';
  return null;
}

/** 비밀번호는 공백을 제거하지 않고 그대로 검증한다 */
export function validatePassword(pw: string, confirm: string): string | null {
  if (pw.length < PASSWORD_MIN_LENGTH) return '비밀번호는 최소 8자 이상이어야 합니다.';
  if (utf8Bytes(pw) > PASSWORD_MAX_BYTES) return '비밀번호가 너무 깁니다. (최대 72바이트)';
  if (pw !== confirm) return '비밀번호 확인이 일치하지 않습니다.';
  return null;
}
