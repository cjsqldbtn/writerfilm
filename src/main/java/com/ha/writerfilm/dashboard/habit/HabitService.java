package com.ha.writerfilm.dashboard.habit;

import java.time.LocalDate;

import com.ha.writerfilm.dashboard.habit.dto.HabitResponse;

/** 집필 습관 관리(Git 잔디) 및 휴식일 통계 (설계서 5.7) */
public interface HabitService {

    /**
     * @param from null이면 to - 364일
     * @param to   null이면 오늘
     */
    HabitResponse getHabit(Long memberId, LocalDate from, LocalDate to);
}
