package com.ha.writerfilm.writinglog;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.ha.writerfilm.common.exception.ApiException;

/** 집필 로그 조회 기간 검증 */
public final class WritingLogPeriod {
    /** 조회 가능한 최대 일수 (양 끝 포함) */
    public static final int MAX_DAYS = 366;

    private WritingLogPeriod() {
    }

    public static void validate(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw ApiException.badRequest("조회 시작일(from)과 종료일(to)이 필요합니다.");
        }
        if (from.isAfter(to)) {
            throw ApiException.badRequest("조회 시작일은 종료일보다 늦을 수 없습니다.");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) {
            throw ApiException.badRequest("조회 기간은 최대 " + MAX_DAYS + "일까지 가능합니다.");
        }
    }
}
