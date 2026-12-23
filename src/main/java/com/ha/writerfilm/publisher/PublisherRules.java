package com.ha.writerfilm.publisher;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.publisher.dto.PublisherRequest;

/**
 * 출판사 입력 검증 (설계서 5.10, PUBLISHER). DB 없이 동작하는 순수 로직.
 * VARCHAR2는 BYTE 기준이므로 UTF-8 바이트로 검사한다.
 */
public final class PublisherRules {
    /** PUBLISHER_NAME VARCHAR2(150) */
    public static final int NAME_MAX_BYTES = 150;
    /** EMAIL VARCHAR2(200) */
    public static final int EMAIL_MAX_BYTES = 200;

    private PublisherRules() {
    }

    /** 요청을 검증하고 저장할 값으로 정규화한 행 (publisherId, memberId는 채우지 않음) */
    public static PublisherRow validate(PublisherRequest request) {
        if (request == null) {
            throw ApiException.badRequest("출판사 정보가 필요합니다.");
        }
        PublisherRow row = new PublisherRow();
        row.setPublisherName(name(request.getPublisherName()));
        row.setEmail(EmailRules.optional(request.getEmail(), EMAIL_MAX_BYTES, "이메일"));
        return row;
    }

    /** 출판사명: 앞뒤 공백 제거, 필수, 한 줄, 제어 문자 불가, 150바이트 이하 */
    public static String name(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("출판사명을 입력해 주세요.");
        }
        String v = value.strip();
        for (int i = 0; i < v.length(); i++) {
            if (Character.isISOControl(v.charAt(i))) {
                throw ApiException.badRequest("출판사명은 한 줄로 입력해 주세요.");
            }
        }
        if (!ByteLength.fits(v, NAME_MAX_BYTES)) {
            throw ApiException.badRequest("출판사명이 너무 깁니다. (최대 " + NAME_MAX_BYTES + "바이트, 한글 약 "
                    + (NAME_MAX_BYTES / 3) + "자)");
        }
        return v;
    }

    /** 중복 판정 키: UX_PUBLISHER_NAME (MEMBER_ID, UPPER(TRIM(PUBLISHER_NAME)))과 같은 기준 */
    public static String nameKey(String name) {
        return name == null ? "" : name.strip().toUpperCase(Locale.ROOT);
    }
}
