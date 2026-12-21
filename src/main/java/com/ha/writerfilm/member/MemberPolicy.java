package com.ha.writerfilm.member;

import java.nio.charset.StandardCharsets;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

/**
 * 계정 입력값 규칙 (DB 없이 검증 가능한 순수 로직).
 * - PENNAME VARCHAR2(20), LOGIN_ID VARCHAR2(50): 기본 BYTE 길이 기준이므로 UTF-8 바이트 수도 검증한다 (ORA-12899 방지)
 * - BCrypt는 72바이트까지만 사용하므로 그 이상은 거부한다.
 */
public final class MemberPolicy {
    public static final int PASSWORD_MIN_LENGTH = 8;
    public static final int PASSWORD_MAX_BYTES = 72;
    public static final int PEN_NAME_MAX_LENGTH = 20;
    public static final int LOGIN_ID_MAX_LENGTH = 50;
    public static final String DEFAULT_ROLE = "ROLE_USER";

    private MemberPolicy() {
    }

    /** 앞뒤 공백 제거 후 1~20자, UTF-8 20바이트 이하 확인 */
    public static String normalizePenName(String penName) {
        String value = penName == null ? "" : penName.trim();
        if (value.isEmpty()) {
            throw ApiException.badRequest("필명을 입력해 주세요.");
        }
        if (value.length() > PEN_NAME_MAX_LENGTH) {
            throw ApiException.badRequest("필명은 20자 이하여야 합니다.");
        }
        if (!ByteLength.fits(value, PEN_NAME_MAX_LENGTH)) {
            throw ApiException.badRequest("필명이 너무 깁니다. (최대 20바이트, 한글 약 6자)");
        }
        return value;
    }

    /** 앞뒤 공백 제거 후 1~50자, UTF-8 50바이트 이하 확인 */
    public static String normalizeLoginId(String loginId) {
        String value = loginId == null ? "" : loginId.trim();
        if (value.isEmpty()) {
            throw ApiException.badRequest("아이디를 입력해 주세요.");
        }
        if (value.length() > LOGIN_ID_MAX_LENGTH) {
            throw ApiException.badRequest("아이디는 50자 이하여야 합니다.");
        }
        if (!ByteLength.fits(value, LOGIN_ID_MAX_LENGTH)) {
            throw ApiException.badRequest("아이디가 너무 깁니다. (최대 50바이트, 한글 약 16자)");
        }
        return value;
    }

    /** 비밀번호는 공백 제거 없이 그대로 검증: 8자 이상, UTF-8 72바이트 이하 */
    public static void validatePassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN_LENGTH) {
            throw ApiException.badRequest("비밀번호는 최소 8자 이상이어야 합니다.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw ApiException.badRequest("비밀번호가 너무 깁니다. (최대 72바이트)");
        }
    }
}
