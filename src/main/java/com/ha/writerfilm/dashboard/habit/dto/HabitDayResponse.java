package com.ha.writerfilm.dashboard.habit.dto;

import java.time.LocalDate;

/**
 * 잔디 하루 셀.
 *
 * @param level      잔디 단계 0~5 (GrassLevel)
 * @param restDay    전체 공통 일정상 등록된 휴식일(정기/일회성) 여부 - 단계와 별도로 표시
 * @param writingDay 총 추가 글자 수가 하루 최소 집필량 이상인지
 */
public record HabitDayResponse(LocalDate date, long addedCount, long deletedCount, int level, boolean restDay,
        boolean writingDay) {
}
