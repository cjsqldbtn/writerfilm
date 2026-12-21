package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_MEMO 행 (DDL 기준 컬럼: MEMO_DATE, CONTENT) */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DayMemoDto {
    private Long memoId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    private LocalDate memoDate;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
