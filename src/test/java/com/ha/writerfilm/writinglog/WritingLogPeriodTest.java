package com.ha.writerfilm.writinglog;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class WritingLogPeriodTest {

    @Test
    void sameDay() {
        LocalDate d = LocalDate.of(2026, 12, 21);
        assertDoesNotThrow(() -> WritingLogPeriod.validate(d, d));
    }

    @Test
    void maxRangeInclusive() {
        LocalDate from = LocalDate.of(2024, 1, 1);
        assertDoesNotThrow(() -> WritingLogPeriod.validate(from, from.plusDays(365))); // 366일
        assertThrows(ApiException.class, () -> WritingLogPeriod.validate(from, from.plusDays(366))); // 367일
    }

    @Test
    void reversed() {
        assertThrows(ApiException.class,
                () -> WritingLogPeriod.validate(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)));
    }

    @Test
    void missing() {
        assertThrows(ApiException.class, () -> WritingLogPeriod.validate(null, LocalDate.of(2026, 12, 1)));
    }
}
