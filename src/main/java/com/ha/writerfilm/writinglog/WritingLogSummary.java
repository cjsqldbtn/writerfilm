package com.ha.writerfilm.writinglog;

import com.ha.writerfilm.member.settings.DailyMinimum;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.writinglog.dto.WritingLogDailyTotal;
import com.ha.writerfilm.writinglog.dto.WritingLogSummaryDto;

/**
 * 월/연 단위 집필 집계 [B4] - 기간 검증, 기간 키, 집계 (DB·Spring 비의존 순수 로직).
 * <ul>
 * <li>MONTH: 기간 키 'YYYY-MM', 최대 {@link #MONTH_MAX_YEARS}년</li>
 * <li>YEAR: 기간 키 'YYYY', 최대 {@link #YEAR_MAX_YEARS}년</li>
 * <li>from~to 범위에 속한 모든 기간을 순서대로 반환하며 기록이 없는 기간은 0으로 채운다.</li>
 * </ul>
 */
public final class WritingLogSummary {
    public static final int MONTH_MAX_YEARS = 5;
    public static final int YEAR_MAX_YEARS = 10;

    public enum Unit {
        MONTH, YEAR
    }

    private WritingLogSummary() {
    }

    /** "MONTH" / "YEAR" (대소문자 무시). 그 외 400 */
    public static Unit parseUnit(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("집계 단위(unit)가 필요합니다. (MONTH 또는 YEAR)");
        }
        try {
            return Unit.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("집계 단위(unit)는 MONTH 또는 YEAR여야 합니다.");
        }
    }

    /** from ≤ to, 기간 길이(양 끝 포함) ≤ MONTH 5년 / YEAR 10년 */
    public static void validateRange(Unit unit, LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw ApiException.badRequest("조회 시작일(from)과 종료일(to)이 필요합니다.");
        }
        if (from.isAfter(to)) {
            throw ApiException.badRequest("조회 시작일은 종료일보다 늦을 수 없습니다.");
        }
        int maxYears = unit == Unit.MONTH ? MONTH_MAX_YEARS : YEAR_MAX_YEARS;
        if (!to.isBefore(from.plusYears(maxYears))) {
            String label = unit == Unit.MONTH ? "월별" : "연도별";
            throw ApiException.badRequest(label + " 집계 기간은 최대 " + maxYears + "년까지 가능합니다.");
        }
    }

    /** 날짜의 기간 키: MONTH 'YYYY-MM', YEAR 'YYYY' */
    public static String periodKey(Unit unit, LocalDate date) {
        return unit == Unit.MONTH ? YearMonth.from(date).toString() : String.format("%04d", date.getYear());
    }

    /** from~to에 걸친 기간 키 목록 (오름차순) */
    public static List<String> periodKeys(Unit unit, LocalDate from, LocalDate to) {
        List<String> keys = new ArrayList<>();
        if (unit == Unit.MONTH) {
            for (YearMonth ym = YearMonth.from(from); !ym.isAfter(YearMonth.from(to)); ym = ym.plusMonths(1)) {
                keys.add(ym.toString());
            }
        } else {
            for (int y = from.getYear(); y <= to.getYear(); y++) {
                keys.add(String.format("%04d", y));
            }
        }
        return keys;
    }

    /**
     * 하루 합계 목록을 기간별로 집계한다. 하루 추가 글자 수가 minDailyCount 이상이면 집필일로 센다.
     * from~to 밖의 날짜는 무시한다.
     */
    public static List<WritingLogSummaryDto> aggregate(Unit unit, LocalDate from, LocalDate to,
            List<WritingLogDailyTotal> dailyTotals, int minDailyCount) {
        return aggregate(unit, from, to, dailyTotals, DailyMinimum.constant(minDailyCount));
    }

    /** 날짜별 기준량(지난 날짜는 설정 변경 직전에 고정한 스냅샷 값, v4.3)으로 집필일을 센다 */
    public static List<WritingLogSummaryDto> aggregate(Unit unit, LocalDate from, LocalDate to,
            List<WritingLogDailyTotal> dailyTotals, DailyMinimum minDailyCount) {
        Map<String, long[]> acc = new LinkedHashMap<>(); // [added, deleted, writingDays]
        for (String key : periodKeys(unit, from, to)) {
            acc.put(key, new long[3]);
        }
        for (WritingLogDailyTotal day : dailyTotals) {
            if (day == null || day.getDate() == null || day.getDate().isBefore(from) || day.getDate().isAfter(to)) {
                continue;
            }
            long added = day.getAddedCount() == null ? 0L : day.getAddedCount();
            long deleted = day.getDeletedCount() == null ? 0L : day.getDeletedCount();
            long[] a = acc.get(periodKey(unit, day.getDate()));
            a[0] += added;
            a[1] += deleted;
            if (added > 0 && added >= minDailyCount.on(day.getDate())) { // StreakCalculator.isWritingDay와 같은 기준
                a[2]++;
            }
        }
        List<WritingLogSummaryDto> result = new ArrayList<>(acc.size());
        acc.forEach((key, a) -> result.add(new WritingLogSummaryDto(key, a[0], a[1], a[0] - a[1], (int) a[2])));
        return result;
    }
}
