package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_MEMO 행 (DDL 기준 컬럼: MEMO_DATE, CONTENT) */
@Getter
@Setter
@NoArgsConstructor
public class DayMemoDto {
    private Long memoId;
    /** 소유 회원 (v4.2 N7) */
    private Long memberId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    private LocalDate memoDate;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** 작품 제목 (NOVEL 조인 결과, 전체 공통 메모는 NULL) */
    private String novelTitle;

    public DayMemoDto(Long memoId, Long novelId, LocalDate memoDate, String content, LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.memoId = memoId;
        this.novelId = novelId;
        this.memoDate = memoDate;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
