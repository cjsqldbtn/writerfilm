package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * WRITING_DAY_SNAPSHOT 행 (v4.2 N3). 지난 날짜에 적용되던 '규칙 계층'(요일 규칙 + 주말 제외 옵션) 판정 결과.
 * 날짜 예외는 저장하지 않는다(항상 현재 데이터로 반영, 설계서 5.7).
 */
@Getter
@Setter
@NoArgsConstructor
public class DaySnapshotDto {
    private Long snapshotId;
    private Long memberId;
    /** NULL이면 전체 공통 일정 기준 스냅샷 */
    private Long novelId;
    private LocalDate targetDate;
    /** 당시 적용된 요일 규칙 결과 (NULL = 규칙 없음) */
    private DayType ruleDayType;
    /** 당시 적용된 규칙 범위 (규칙이 없으면 NULL) */
    private Scope ruleScope;
    private String ruleMemo;
    /** 당시 주말 제외 옵션이 적용된 주말이면 1 */
    private Integer weekendExcluded;
    /** 당시 하루 최소 집필량 설정 (전체 공통 스냅샷에만 저장, v4.3). NULL이면 현재 설정을 쓴다. */
    private Integer minDailyCount;

    public DaySnapshotDto(Long memberId, Long novelId, LocalDate targetDate, DayType ruleDayType, Scope ruleScope,
            String ruleMemo, boolean weekendExcluded) {
        this.memberId = memberId;
        this.novelId = novelId;
        this.targetDate = targetDate;
        this.ruleDayType = ruleDayType;
        this.ruleScope = ruleScope;
        this.ruleMemo = ruleMemo;
        this.weekendExcluded = weekendExcluded ? 1 : 0;
    }

    public boolean isWeekendApplied() {
        return weekendExcluded != null && weekendExcluded == 1;
    }
}
