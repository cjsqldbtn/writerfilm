package com.ha.writerfilm.schedule.support;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 일정 모듈의 순수 검증/계산 유틸 (DB 비의존, 단위 테스트 대상).
 */
public final class ScheduleRules {
    /** 기간 휴식 최대 일수 */
    public static final int MAX_RANGE_DAYS = 366;
    /** 충돌 메시지에 나열할 최대 날짜 수 */
    static final int MAX_LISTED_DATES = 10;

    private ScheduleRules() {
    }

    /** from~to 포함 일수. from > to 이면 0. */
    public static long inclusiveDays(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /** 조회 기간 검증: 둘 다 필수, from <= to */
    public static void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw ApiException.badRequest("조회 시작일과 종료일은 필수입니다.");
        }
        if (from.isAfter(to)) {
            throw ApiException.badRequest("시작일은 종료일보다 늦을 수 없습니다.");
        }
    }

    /** 기간 휴식 범위를 날짜 목록으로 확장. 시작일 > 종료일 또는 366일 초과 시 400. */
    public static List<LocalDate> expandRange(LocalDate start, LocalDate end) {
        validatePeriod(start, end);
        long days = inclusiveDays(start, end);
        if (days > MAX_RANGE_DAYS) {
            throw ApiException.badRequest("기간 휴식은 최대 " + MAX_RANGE_DAYS + "일까지 등록할 수 있습니다.");
        }
        List<LocalDate> dates = new ArrayList<>((int) days);
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            dates.add(d);
        }
        return dates;
    }

    /** 같은 범위·날짜에 활성 예외가 이미 있을 때의 409 메시지 */
    public static String conflictMessage(Collection<LocalDate> conflictDates) {
        List<LocalDate> sorted = conflictDates.stream().distinct().sorted().toList();
        String listed = sorted.stream().limit(MAX_LISTED_DATES).map(LocalDate::toString)
                .collect(Collectors.joining(", "));
        String more = sorted.size() > MAX_LISTED_DATES ? " 외 " + (sorted.size() - MAX_LISTED_DATES) + "일" : "";
        return "같은 범위에 이미 예외 일정이 등록된 날짜가 있습니다: " + listed + more;
    }

    /**
     * VARCHAR2(n) 컬럼은 BYTE 기준일 수 있으므로 UTF-8 바이트 길이로도 검증한다(ORA-12899 방지).
     * 한글은 UTF-8에서 3바이트이다.
     */
    public static void checkByteLength(String value, int maxBytes, String fieldLabel) {
        if (value != null && utf8Length(value) > maxBytes) {
            throw ApiException.badRequest(fieldLabel + "이(가) 너무 깁니다. (최대 " + maxBytes + "바이트, 한글 약 "
                    + (maxBytes / 3) + "자)");
        }
    }

    public static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }

    /** 빈 문자열은 NULL로 저장 */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
