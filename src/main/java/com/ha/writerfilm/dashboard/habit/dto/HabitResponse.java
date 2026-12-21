package com.ha.writerfilm.dashboard.habit.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * 집필 습관(잔디) + 통계 응답 (설계서 5.7).
 *
 * @param minDailyCount 스트릭 기준 하루 최소 집필량
 * @param writingRate   집필 가능 일수 대비 실제 집필일 비율(%)
 */
public record HabitResponse(LocalDate from, LocalDate to, int minDailyCount, List<HabitDayResponse> days,
        int currentStreak, int longestStreak, long totalAdded, long totalDeleted, long net, long avgPerWritingDay,
        long maxPerDay, int writingDays, int restDays, int writableDays, int missedDays, int restWritingDays,
        int restIdleDays, Double writingRate) {
}
