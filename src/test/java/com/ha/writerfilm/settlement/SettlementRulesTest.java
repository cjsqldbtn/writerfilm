package com.ha.writerfilm.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.settlement.dto.SettlementRequest;

class SettlementRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    static SettlementRequest request() {
        SettlementRequest r = new SettlementRequest();
        r.setContractId(10L);
        r.setSettlementMonth("2026-11");
        r.setGrossAmount(new BigDecimal("1000000"));
        r.setDeductionAmount(new BigDecimal("300000"));
        return r;
    }

    private static void assertBadRequest(Runnable r) {
        ApiException e = assertThrows(ApiException.class, r::run);
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void netDefaultsToGrossMinusDeductionAndStatusToPending() {
        SettlementRow row = SettlementRules.validate(request(), TODAY);
        assertEquals(new BigDecimal("700000.00"), row.getNetAmount());
        assertEquals("PENDING", row.getPaymentStatus());
        assertNull(row.getPaidDate());
        assertEquals("2026-11", row.getSettlementMonth());
    }

    @Test
    void userEnteredNetIsKept() {
        SettlementRequest r = request();
        r.setNetAmount(new BigDecimal("210000"));
        assertEquals(new BigDecimal("210000.00"), SettlementRules.validate(r, TODAY).getNetAmount());
    }

    @Test
    void negativeNetAllowedWhenDeductionExceedsGross() {
        SettlementRequest r = request();
        r.setDeductionAmount(new BigDecimal("1200000"));
        assertEquals(new BigDecimal("-200000.00"), SettlementRules.validate(r, TODAY).getNetAmount());
    }

    @Test
    void deductionDefaultsToZero() {
        SettlementRequest r = request();
        r.setDeductionAmount(null);
        SettlementRow row = SettlementRules.validate(r, TODAY);
        assertEquals(new BigDecimal("0.00"), row.getDeductionAmount());
        assertEquals(new BigDecimal("1000000.00"), row.getNetAmount());
    }

    @Test
    void amountsAreRoundedToTwoDecimals() {
        SettlementRequest r = request();
        r.setGrossAmount(new BigDecimal("100.005"));
        r.setDeductionAmount(new BigDecimal("0.004"));
        SettlementRow row = SettlementRules.validate(r, TODAY);
        assertEquals(new BigDecimal("100.01"), row.getGrossAmount());
        assertEquals(new BigDecimal("0.00"), row.getDeductionAmount());
    }

    @ParameterizedTest
    @ValueSource(strings = { "2026-13", "2026-00", "2026-1", "26-11", "2026/11", "2026-11-01", "abcd-ef", "1980-01",
            "2101-01" })
    void invalidMonthsRejected(String month) {
        SettlementRequest r = request();
        r.setSettlementMonth(month);
        assertBadRequest(() -> SettlementRules.validate(r, TODAY));
    }

    @Test
    void monthIsTrimmed() {
        assertEquals("2026-01", SettlementRules.month(" 2026-01 "));
    }

    @Test
    void requiredAndRangeChecks() {
        SettlementRequest noContract = request();
        noContract.setContractId(null);
        assertBadRequest(() -> SettlementRules.validate(noContract, TODAY));

        SettlementRequest noGross = request();
        noGross.setGrossAmount(null);
        assertBadRequest(() -> SettlementRules.validate(noGross, TODAY));

        SettlementRequest negGross = request();
        negGross.setGrossAmount(new BigDecimal("-1"));
        assertBadRequest(() -> SettlementRules.validate(negGross, TODAY));

        SettlementRequest negDeduction = request();
        negDeduction.setDeductionAmount(new BigDecimal("-0.01"));
        assertBadRequest(() -> SettlementRules.validate(negDeduction, TODAY));

        SettlementRequest huge = request();
        huge.setGrossAmount(new BigDecimal("10000000000000"));
        assertBadRequest(() -> SettlementRules.validate(huge, TODAY));

        SettlementRequest max = request();
        max.setGrossAmount(SettlementRules.AMOUNT_MAX);
        max.setDeductionAmount(BigDecimal.ZERO);
        assertEquals(SettlementRules.AMOUNT_MAX, SettlementRules.validate(max, TODAY).getNetAmount());

        SettlementRequest hugeNet = request();
        hugeNet.setNetAmount(new BigDecimal("-10000000000000"));
        assertBadRequest(() -> SettlementRules.validate(hugeNet, TODAY));

        assertBadRequest(() -> SettlementRules.validate(null, TODAY));
    }

    @Test
    void paidWithoutDateUsesToday() {
        SettlementRequest r = request();
        r.setPaymentStatus("paid");
        SettlementRow row = SettlementRules.validate(r, TODAY);
        assertEquals("PAID", row.getPaymentStatus());
        assertEquals(TODAY, row.getPaidDate());
    }

    @Test
    void paidKeepsGivenDate() {
        SettlementRequest r = request();
        r.setPaymentStatus("PAID");
        r.setPaidDate(LocalDate.of(2026, 12, 10));
        assertEquals(LocalDate.of(2026, 12, 10), SettlementRules.validate(r, TODAY).getPaidDate());
    }

    @Test
    void pendingClearsPaidDate() {
        SettlementRequest r = request();
        r.setPaymentStatus("PENDING");
        r.setPaidDate(LocalDate.of(2026, 12, 10));
        r.setPaymentDueDate(LocalDate.of(2027, 1, 10));
        SettlementRow row = SettlementRules.validate(r, TODAY);
        assertNull(row.getPaidDate());
        assertEquals(LocalDate.of(2027, 1, 10), row.getPaymentDueDate());
    }

    @Test
    void unknownStatusRejected() {
        SettlementRequest r = request();
        r.setPaymentStatus("DONE");
        assertBadRequest(() -> SettlementRules.validate(r, TODAY));
    }

    @Test
    void memoTrimmedBlankToNullAndByteLimited() {
        assertNull(SettlementRules.memo("   "));
        assertEquals("메모", SettlementRules.memo("  메모 \n"));
        assertEquals(666, SettlementRules.memo("가".repeat(666)).length());
        assertBadRequest(() -> SettlementRules.memo("가".repeat(667)));
        assertEquals(2000, SettlementRules.memo("a".repeat(2000)).length());
        assertBadRequest(() -> SettlementRules.memo("a".repeat(2001)));
    }

    @Test
    void filterValidation() {
        assertBadRequest(() -> SettlementFilter.of(null, 3, null, null, null));
        assertBadRequest(() -> SettlementFilter.of(2026, 13, null, null, null));
        assertBadRequest(() -> SettlementFilter.of(2026, null, null, null, "X"));
        assertBadRequest(() -> SettlementFilter.of(1500, null, null, null, null));

        SettlementFilter month = SettlementFilter.of(2026, 3, null, null, "paid");
        assertEquals("2026-03", month.getMonthKey());
        assertNull(month.getYearPrefix());
        assertEquals("PAID", month.getStatus());

        SettlementFilter year = SettlementFilter.of(2026, null, null, null, " ");
        assertNull(year.getMonthKey());
        assertEquals("2026-", year.getYearPrefix());
        assertNull(year.getStatus());

        SettlementFilter none = SettlementFilter.of(null, null, null, null, null);
        assertNull(none.getMonthKey());
        assertNull(none.getYearPrefix());
    }
}
