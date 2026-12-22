package com.ha.writerfilm.writinglog;

import com.ha.writerfilm.member.settings.DailyMinimum;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.writinglog.WritingLogSummary.Unit;
import com.ha.writerfilm.writinglog.dto.WritingLogDailyTotal;
import com.ha.writerfilm.writinglog.dto.WritingLogSummaryDto;

class WritingLogSummaryTest {

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    private static WritingLogDailyTotal day(String date, long added, long deleted) {
        return new WritingLogDailyTotal(d(date), added, deleted);
    }

    @Test
    void parseUnit() {
        assertEquals(Unit.MONTH, WritingLogSummary.parseUnit("MONTH"));
        assertEquals(Unit.YEAR, WritingLogSummary.parseUnit(" year "));
        ApiException e = assertThrows(ApiException.class, () -> WritingLogSummary.parseUnit("WEEK"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertThrows(ApiException.class, () -> WritingLogSummary.parseUnit(null));
        assertThrows(ApiException.class, () -> WritingLogSummary.parseUnit(""));
    }

    @Test
    void rangeLimits() {
        // MONTH: 최대 5년 (양 끝 포함)
        assertDoesNotThrow(() -> WritingLogSummary.validateRange(Unit.MONTH, d("2021-01-01"), d("2025-12-31")));
        assertThrows(ApiException.class,
                () -> WritingLogSummary.validateRange(Unit.MONTH, d("2021-01-01"), d("2026-01-01")));
        // YEAR: 최대 10년
        assertDoesNotThrow(() -> WritingLogSummary.validateRange(Unit.YEAR, d("2017-01-01"), d("2026-12-31")));
        assertThrows(ApiException.class,
                () -> WritingLogSummary.validateRange(Unit.YEAR, d("2017-01-01"), d("2027-01-01")));
        // 같은 날 허용, 역순/누락 거부
        assertDoesNotThrow(() -> WritingLogSummary.validateRange(Unit.MONTH, d("2026-02-01"), d("2026-02-01")));
        assertThrows(ApiException.class,
                () -> WritingLogSummary.validateRange(Unit.MONTH, d("2026-02-02"), d("2026-02-01")));
        assertThrows(ApiException.class, () -> WritingLogSummary.validateRange(Unit.YEAR, null, d("2026-02-01")));
    }

    @Test
    void periodKeys() {
        assertEquals("2026-03", WritingLogSummary.periodKey(Unit.MONTH, d("2026-03-31")));
        assertEquals("2026", WritingLogSummary.periodKey(Unit.YEAR, d("2026-03-31")));
        assertEquals(List.of("2025-11", "2025-12", "2026-01"),
                WritingLogSummary.periodKeys(Unit.MONTH, d("2025-11-20"), d("2026-01-05")));
        assertEquals(List.of("2024", "2025", "2026"),
                WritingLogSummary.periodKeys(Unit.YEAR, d("2024-12-31"), d("2026-01-01")));
    }

    @Test
    void aggregateByMonthFillsEmptyPeriodsAndCountsWritingDays() {
        List<WritingLogSummaryDto> r = WritingLogSummary.aggregate(Unit.MONTH, d("2026-01-01"), d("2026-03-31"),
                List.of(day("2026-01-02", 150, 20), day("2026-01-03", 99, 0), day("2026-01-04", 100, 5),
                        day("2026-03-01", 30, 50)),
                100);
        assertEquals(3, r.size());
        assertEquals(new WritingLogSummaryDto("2026-01", 349, 25, 324, 2), r.get(0));
        assertEquals(new WritingLogSummaryDto("2026-02", 0, 0, 0, 0), r.get(1));
        assertEquals(new WritingLogSummaryDto("2026-03", 30, 50, -20, 0), r.get(2));
    }

    @Test
    void aggregateByYearAndIgnoresOutOfRangeDays() {
        List<WritingLogSummaryDto> r = WritingLogSummary.aggregate(Unit.YEAR, d("2025-06-01"), d("2026-06-30"),
                List.of(day("2025-05-31", 1000, 0), day("2025-06-01", 10, 0), day("2026-01-01", 500, 100),
                        day("2026-07-01", 1000, 0)),
                0);
        assertEquals(List.of(new WritingLogSummaryDto("2025", 10, 0, 10, 1),
                new WritingLogSummaryDto("2026", 500, 100, 400, 1)), r);
    }

    @Test
    void minDailyZeroStillNeedsAddedCharacters() {
        // 스트릭과 같은 기준: 추가 글자 수가 0인 날(삭제만 한 날)은 최소 기준이 0이어도 집필일이 아니다
        List<WritingLogSummaryDto> r = WritingLogSummary.aggregate(Unit.MONTH, d("2026-01-01"), d("2026-01-31"),
                List.of(day("2026-01-02", 0, 10), day("2026-01-03", 1, 0)), 0);
        assertEquals(1, r.get(0).writingDays());
    }

    @Test
    void 집필일은_날짜별_기준량으로_센다() {
        DailyMinimum min = new DailyMinimum(200, java.util.Map.of(d("2026-01-02"), 50));
        List<WritingLogSummaryDto> r = WritingLogSummary.aggregate(Unit.MONTH, d("2026-01-01"), d("2026-01-31"),
                List.of(day("2026-01-02", 80, 0), day("2026-01-03", 80, 0)), min);
        assertEquals(1, r.get(0).writingDays());
    }
}
