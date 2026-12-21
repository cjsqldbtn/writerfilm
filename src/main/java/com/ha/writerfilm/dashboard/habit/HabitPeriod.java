package com.ha.writerfilm.dashboard.habit;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.ha.writerfilm.common.exception.ApiException;

/** 집필 습관 조회 기간 결정/검증 */
public final class HabitPeriod {
    /** 기본 조회 일수 (오늘로 끝나는 최근 365일) */
    public static final int DEFAULT_DAYS = 365;
    /** 최대 조회 일수 (양 끝 포함) */
    public static final int MAX_DAYS = 366;

    private HabitPeriod() {
    }

    /** from/to 기본값을 채우고 검증한다. to 기본값 = 오늘, from 기본값 = to - 364일 */
    public static LocalDate[] resolve(LocalDate from, LocalDate to, LocalDate today) {
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        if (start.isAfter(end)) {
            throw ApiException.badRequest("조회 시작일은 종료일보다 늦을 수 없습니다.");
        }
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_DAYS) {
            throw ApiException.badRequest("조회 기간은 최대 " + MAX_DAYS + "일까지 가능합니다.");
        }
        return new LocalDate[] { start, end };
    }
}
