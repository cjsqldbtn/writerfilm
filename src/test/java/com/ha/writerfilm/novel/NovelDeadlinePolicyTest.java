package com.ha.writerfilm.novel;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class NovelDeadlinePolicyTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Test
    void 마감일_없음_과거_10년_이내는_허용() {
        assertDoesNotThrow(() -> NovelDeadlinePolicy.validate(null, TODAY));
        assertDoesNotThrow(() -> NovelDeadlinePolicy.validate(TODAY.minusYears(3), TODAY));
        assertDoesNotThrow(() -> NovelDeadlinePolicy.validate(TODAY.plusYears(10), TODAY));
    }

    @Test
    void 너무_먼_마감일과_범위_밖_연도는_거부() {
        assertThrows(ApiException.class, () -> NovelDeadlinePolicy.validate(TODAY.plusYears(10).plusDays(1), TODAY));
        assertThrows(ApiException.class, () -> NovelDeadlinePolicy.validate(LocalDate.of(9999, 12, 31), TODAY));
        assertThrows(ApiException.class, () -> NovelDeadlinePolicy.validate(LocalDate.of(10000, 1, 1), TODAY));
        assertThrows(ApiException.class, () -> NovelDeadlinePolicy.validate(LocalDate.of(1899, 12, 31), TODAY));
    }
}
