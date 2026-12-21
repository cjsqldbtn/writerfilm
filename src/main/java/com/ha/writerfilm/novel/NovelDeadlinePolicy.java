package com.ha.writerfilm.novel;

import java.time.LocalDate;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 작품 마감일 입력 범위 검증 (DB·Spring 비의존 순수 로직).
 * <ul>
 * <li>Oracle DATE 범위를 벗어나는 값(예: +10000년)은 저장 시 ORA-01841(500)이 나므로 400으로 거부</li>
 * <li>목표/대시보드 계산은 오늘~마감일의 날짜를 하루씩 판정하므로, 지나치게 먼 마감일(예: 9999-12-31)은
 * 요청마다 수백만 건 계산이 발생한다. 오늘로부터 최대 {@link #MAX_YEARS_AHEAD}년 이내만 허용</li>
 * <li>지난 마감일은 허용 (지연 작품 기록 유지)</li>
 * </ul>
 */
public final class NovelDeadlinePolicy {
    public static final int MIN_YEAR = 1900;
    public static final int MAX_YEARS_AHEAD = 10;

    private NovelDeadlinePolicy() {
    }

    /** null(마감일 없음)은 그대로 허용 */
    public static void validate(LocalDate deadline, LocalDate today) {
        if (deadline == null) {
            return;
        }
        if (deadline.getYear() < MIN_YEAR) {
            throw ApiException.badRequest("마감일이 올바르지 않습니다.");
        }
        if (deadline.isAfter(today.plusYears(MAX_YEARS_AHEAD))) {
            throw ApiException.badRequest("마감일은 오늘로부터 " + MAX_YEARS_AHEAD + "년 이내로 설정해 주세요.");
        }
    }
}
