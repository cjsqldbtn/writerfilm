package com.ha.writerfilm.settlement.dto;

import lombok.Getter;

/** 월별 합계 (month: 1~12, 정산 월 기준) */
@Getter
public class MonthTotals extends AmountTotals {
    private final int month;

    public MonthTotals(int month) {
        this.month = month;
    }
}
