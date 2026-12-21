package com.ha.writerfilm.dashboard.habit.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 날짜별 집필 로그 합계 (회원의 모든 작품) */
@Getter
@Setter
@NoArgsConstructor
public class DailyTotalRow {
    private LocalDate date;
    private Long addedCount;
    private Long deletedCount;
}
