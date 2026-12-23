package com.ha.writerfilm.publisher;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/** PUBLISHER_CONTRACT.CONTRACT_STATUS (CK_CONT_STATUS) */
public enum ContractStatus {
    NEGOTIATING("협의 중"), ACTIVE("계약 중"), ENDED("계약 종료"), CANCELLED("계약 취소");

    private final String label;

    ContractStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 협의중·유효 = "계약 진행/유효" (설계서 5.10 계약 상태 필터) */
    public boolean ongoing() {
        return this == NEGOTIATING || this == ACTIVE;
    }

    /** 대소문자 무시. 비어 있거나 알 수 없는 값이면 400 */
    public static ContractStatus parse(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("계약 상태를 선택해 주세요.");
        }
        try {
            return valueOf(value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("계약 상태는 NEGOTIATING, ACTIVE, ENDED, CANCELLED 중 하나여야 합니다.");
        }
    }

    /** DB 값 → enum (알 수 없는 값은 null) */
    static ContractStatus fromDb(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
