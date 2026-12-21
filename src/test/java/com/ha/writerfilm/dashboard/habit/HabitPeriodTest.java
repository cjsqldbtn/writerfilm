package com.ha.writerfilm.dashboard.habit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class HabitPeriodTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Test
    void 기본값은_오늘로_끝나는_365일() {
        assertArrayEquals(new LocalDate[] { TODAY.minusDays(364), TODAY }, HabitPeriod.resolve(null, null, TODAY));
    }

    @Test
    void to만_주면_to로_끝나는_365일() {
        LocalDate to = LocalDate.of(2025, 6, 30);
        assertArrayEquals(new LocalDate[] { to.minusDays(364), to }, HabitPeriod.resolve(null, to, TODAY));
    }

    @Test
    void 최대_366일() {
        LocalDate from = LocalDate.of(2024, 1, 1);
        HabitPeriod.resolve(from, LocalDate.of(2024, 12, 31), TODAY);
        assertThrows(ApiException.class, () -> HabitPeriod.resolve(from, LocalDate.of(2025, 1, 1), TODAY));
    }

    @Test
    void 시작일이_종료일보다_늦으면_오류() {
        assertThrows(ApiException.class, () -> HabitPeriod.resolve(TODAY, TODAY.minusDays(1), TODAY));
    }
}
