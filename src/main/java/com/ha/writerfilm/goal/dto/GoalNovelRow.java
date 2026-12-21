package com.ha.writerfilm.goal.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 목표 계산용 작품 집계 행 (현재 글자 수 + 오늘 집필 로그 합계) */
@Getter
@Setter
@NoArgsConstructor
public class GoalNovelRow {
    private Long novelId;
    private String title;
    private String status;
    private Long targetWordCount;
    private LocalDate deadline;
    /** SUM(CHAPTER.WORD_COUNT) */
    private Long currentWordCount;
    /** 오늘 SUM(WRITING_LOG.ADDED_COUNT) */
    private Long todayAdded;
    /** 오늘 SUM(WRITING_LOG.DELETED_COUNT) */
    private Long todayDeleted;
}
