package com.ha.writerfilm.character;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 캐릭터 사용자 정의 속성의 입력 타입 (설계서 5.8 탭 2: 텍스트, 여러 줄 텍스트, 숫자, 날짜, 선택형, 체크형).
 * CHARACTER_FIELD.FIELD_TYPE / CHARACTER_SHEET_TEMPLATE_FIELD.FIELD_TYPE (VARCHAR2(30))에 이름 그대로 저장한다.
 */
public enum CharacterFieldType {
    TEXT, TEXTAREA, NUMBER, DATE, SELECT, CHECK;

    /** 요청 값 파싱. 비어 있거나 지원하지 않는 값이면 400 */
    public static CharacterFieldType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.badRequest("입력 타입을 선택해 주세요.");
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("지원하지 않는 입력 타입입니다: " + raw.trim());
        }
    }

    /** DB에 저장된 값 해석. 알 수 없는 값(이전 데이터 등)은 TEXT로 취급한다 */
    public static CharacterFieldType fromStored(String raw) {
        if (raw == null) {
            return TEXT;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return TEXT;
        }
    }
}
