package com.ha.writerfilm.publisher;

import java.util.regex.Pattern;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/** 이메일 주소 입력 검증 (출판사 대표 이메일, 메일 기록의 발신자/수신자 주소 공통) */
public final class EmailRules {
    /** HTML 표준 이메일 형식 + 도메인에 점이 하나 이상 */
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");

    private EmailRules() {
    }

    /** 선택 입력: 비어 있으면 null, 값이 있으면 앞뒤 공백 제거 후 형식·바이트 길이 검사 */
    public static String optional(String value, int maxBytes, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.strip();
        if (!ByteLength.fits(v, maxBytes)) {
            throw ApiException.badRequest(label + "이(가) 너무 깁니다. (최대 " + maxBytes + "자)");
        }
        if (!EMAIL.matcher(v).matches()) {
            throw ApiException.badRequest(label + " 형식이 올바르지 않습니다: " + v);
        }
        return v;
    }

    public static boolean isValid(String value) {
        return value != null && EMAIL.matcher(value).matches();
    }
}
