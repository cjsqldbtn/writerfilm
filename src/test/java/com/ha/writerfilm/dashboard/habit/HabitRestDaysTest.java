package com.ha.writerfilm.dashboard.habit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class HabitRestDaysTest {
    private static final LocalDate D1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate D2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate D3 = LocalDate.of(2026, 12, 3);

    @Test
    void 작품이_없으면_전체_공통_휴식일() {
        assertEquals(Set.of(D1), HabitRestDays.combine(Set.of(D1), List.of()));
    }

    @Test
    void 작품이_하나면_작품_전용_휴식일도_반영() {
        assertEquals(Set.of(D1, D2), HabitRestDays.combine(Set.of(), List.of(Set.of(D1, D2))));
    }

    @Test
    void 여러_작품이면_모든_작품이_휴식인_날만() {
        assertEquals(Set.of(D2), HabitRestDays.combine(Set.of(), List.of(Set.of(D1, D2), Set.of(D2, D3))));
    }
}
