package com.ha.writerfilm.character;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/** 캐릭터 모듈 문자열 입력 공통 검증 (VARCHAR2는 BYTE 기준이므로 UTF-8 바이트로 검사한다) */
final class CharacterText {
    private CharacterText() {
    }

    /** 앞뒤 공백 제거 후 필수·바이트 길이 검증 */
    static String required(String value, int maxBytes, String label) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(label + "을(를) 입력해 주세요.");
        }
        String v = value.strip();
        if (!ByteLength.fits(v, maxBytes)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 " + maxBytes + "바이트, 한글 약 "
                    + (maxBytes / 3) + "자)");
        }
        return v;
    }

    /** 앞뒤 공백 제거 후 바이트 길이 검증. 비어 있으면 null */
    static String optional(String value, int maxBytes, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return required(value, maxBytes, label);
    }

    /** 같은 이름 판정 키 (앞뒤 공백 제거, 대소문자 무시) */
    static String nameKey(String name) {
        return name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }
}
