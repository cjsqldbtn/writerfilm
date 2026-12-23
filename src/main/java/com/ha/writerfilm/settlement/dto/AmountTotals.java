package com.ha.writerfilm.settlement.dto;

import java.math.BigDecimal;

import lombok.Getter;

/** 금액 합계 (총매출·공제·실수령, 실수령 중 지급 완료·지급 예정, 건수) */
@Getter
public class AmountTotals {
    private BigDecimal gross = BigDecimal.ZERO;
    private BigDecimal deduction = BigDecimal.ZERO;
    private BigDecimal net = BigDecimal.ZERO;
    private BigDecimal paidNet = BigDecimal.ZERO;
    private BigDecimal pendingNet = BigDecimal.ZERO;
    private int count;

    public void add(BigDecimal grossAmount, BigDecimal deductionAmount, BigDecimal netAmount, boolean paid) {
        BigDecimal n = nz(netAmount);
        gross = gross.add(nz(grossAmount));
        deduction = deduction.add(nz(deductionAmount));
        net = net.add(n);
        if (paid) {
            paidNet = paidNet.add(n);
        } else {
            pendingNet = pendingNet.add(n);
        }
        count++;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
