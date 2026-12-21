package com.ha.writerfilm.writinglog.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 하루 단위 집필량 합계 (기간 집계 B4의 입력) */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WritingLogDailyTotal {
    private LocalDate date;
    private Long addedCount;
    private Long deletedCount;
}
