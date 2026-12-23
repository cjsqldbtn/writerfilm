package com.ha.writerfilm.publisher;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 계약 상태 필터 (설계서 5.10): 전체, 계약 진행/유효, 계약 종료, 미계약.
 * <ul>
 * <li>ACTIVE: 협의중(NEGOTIATING) 또는 유효(ACTIVE) 계약이 하나 이상 있음</li>
 * <li>ENDED: 계약은 있지만 모두 종료(ENDED)·취소(CANCELLED)</li>
 * <li>NONE: 계약 없음</li>
 * </ul>
 * 출판사 목록과 메일 정리함이 같은 기준을 쓴다. 메일 정리함의 SQL 조건(mailMapper.xml)도 이 정의를 따른다.
 */
public enum ContractFilter {
    ALL, ACTIVE, ENDED, NONE;

    /** 비어 있으면 ALL. 알 수 없는 값이면 400 */
    public static ContractFilter parse(String value) {
        if (value == null || value.isBlank()) {
            return ALL;
        }
        try {
            return valueOf(value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("계약 상태 필터는 ALL, ACTIVE, ENDED, NONE 중 하나여야 합니다.");
        }
    }

    /** state는 {@link ContractState#of}의 결과 (ACTIVE / ENDED / NONE) */
    public boolean matches(ContractFilter state) {
        return this == ALL || this == state;
    }
}
