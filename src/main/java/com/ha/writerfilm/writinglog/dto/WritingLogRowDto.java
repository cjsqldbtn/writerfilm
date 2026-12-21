package com.ha.writerfilm.writinglog.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 전체 작업 확인 페이지(설계서 5.4) 날짜별·작품별 집필 기록 한 행 */
@Getter
@Setter
@NoArgsConstructor
public class WritingLogRowDto {
    private LocalDate date;
    private Long novelId;
    private String novelTitle;
    private Long addedCount;
    private Long deletedCount;
    /** 순증가 = 추가 - 삭제 */
    private Long netCount;
    /** 소프트 삭제된 작품의 기록이면 true [N4] (삭제된 작품의 기록도 통계에 포함된다) */
    private boolean novelDeleted;
}
