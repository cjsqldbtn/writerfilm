package com.ha.writerfilm.schedule.support;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;

class ScheduleRulesTest {

    @Test
    void 포함_일수() {
        LocalDate d = LocalDate.of(2026, 1, 1);
        assertEquals(1, ScheduleRules.inclusiveDays(d, d));
        assertEquals(31, ScheduleRules.inclusiveDays(d, LocalDate.of(2026, 1, 31)));
        assertEquals(0, ScheduleRules.inclusiveDays(d.plusDays(1), d));
    }

    @Test
    void 기간_확장() {
        List<LocalDate> dates = ScheduleRules.expandRange(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2));
        assertEquals(List.of(LocalDate.of(2026, 12, 30), LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 1, 2)), dates);
    }

    @Test
    void 기간_최대_366일() {
        LocalDate start = LocalDate.of(2027, 1, 1);
        assertEquals(366, ScheduleRules.expandRange(start, start.plusDays(365)).size());
        ApiException e = assertThrows(ApiException.class, () -> ScheduleRules.expandRange(start, start.plusDays(366)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void 시작일이_종료일보다_늦으면_400() {
        ApiException e = assertThrows(ApiException.class,
                () -> ScheduleRules.expandRange(LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 1)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertThrows(ApiException.class, () -> ScheduleRules.validatePeriod(null, LocalDate.now()));
    }

    @Test
    void 충돌_메시지는_정렬_중복제거() {
        String msg = ScheduleRules.conflictMessage(
                List.of(LocalDate.of(2026, 1, 3), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3)));
        assertTrue(msg.endsWith("2026-01-01, 2026-01-03"), msg);
    }

    @Test
    void 충돌_메시지는_10개까지만_나열() {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < 13; i++) {
            dates.add(LocalDate.of(2026, 1, 1).plusDays(i));
        }
        String msg = ScheduleRules.conflictMessage(dates);
        assertTrue(msg.contains("2026-01-10"), msg);
        assertTrue(!msg.contains("2026-01-11"), msg);
        assertTrue(msg.endsWith(" 외 3일"), msg);
    }

    @Test
    void 바이트_길이_검증() {
        assertEquals(6, ScheduleRules.utf8Length("휴식"));
        assertEquals(0, ScheduleRules.utf8Length(null));
        assertDoesNotThrow(() -> ScheduleRules.checkByteLength("가".repeat(33), 100, "사유"));
        assertThrows(ApiException.class, () -> ScheduleRules.checkByteLength("가".repeat(34), 100, "사유"));
        assertDoesNotThrow(() -> ScheduleRules.checkByteLength("a".repeat(100), 100, "사유"));
        assertDoesNotThrow(() -> ScheduleRules.checkByteLength(null, 100, "사유"));
    }

    @Test
    void 공백_정리() {
        assertNull(ScheduleRules.trimToNull(null));
        assertNull(ScheduleRules.trimToNull("   "));
        assertEquals("a b", ScheduleRules.trimToNull(" a b "));
    }
}
