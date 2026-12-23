package com.ha.writerfilm.settlement;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

import lombok.Getter;

/**
 * 정산 목록·엑셀 조회 조건 (모두 선택). 월은 연도와 함께만 쓸 수 있다.
 * MyBatis에서는 monthKey(YYYY-MM) 또는 yearPrefix(YYYY-)로 SETTLEMENT_MONTH를 비교한다.
 */
@Getter
public final class SettlementFilter {
    private final Integer year;
    private final Integer month;
    private final Long publisherId;
    private final Long novelId;
    /** PENDING / PAID / null */
    private final String status;

    private SettlementFilter(Integer year, Integer month, Long publisherId, Long novelId, String status) {
        this.year = year;
        this.month = month;
        this.publisherId = publisherId;
        this.novelId = novelId;
        this.status = status;
    }

    public static SettlementFilter of(Integer year, Integer month, Long publisherId, Long novelId, String status) {
        if (year != null) {
            SettlementRules.checkYear(year);
        }
        if (month != null) {
            if (year == null) {
                throw ApiException.badRequest("월로 조회하려면 연도를 함께 지정해 주세요.");
            }
            if (month < 1 || month > 12) {
                throw ApiException.badRequest("월은 1 ~ 12 사이여야 합니다.");
            }
        }
        String s = null;
        if (status != null && !status.isBlank()) {
            s = status.strip().toUpperCase(Locale.ROOT);
            if (!SettlementRules.STATUSES.contains(s)) {
                throw ApiException.badRequest("지급 상태는 PENDING, PAID 중 하나여야 합니다.");
            }
        }
        return new SettlementFilter(year, month, publisherId, novelId, s);
    }

    public static SettlementFilter ofYear(int year) {
        return of(year, null, null, null, null);
    }

    /** 'YYYY-MM' (연·월 모두 있을 때, 아니면 null) */
    public String getMonthKey() {
        return year != null && month != null ? String.format("%04d-%02d", year, month) : null;
    }

    /** 'YYYY-' (연도만 있을 때 LIKE 접두어, 아니면 null) */
    public String getYearPrefix() {
        return year != null && month == null ? String.format("%04d-", year) : null;
    }
}
