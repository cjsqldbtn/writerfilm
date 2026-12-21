package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_EXCEPTION 행 (+ 기간 휴식 묶음의 시작/종료일 계산 값) */
@Getter
@Setter
@NoArgsConstructor
public class DayExceptionDto {
    private Long exceptionId;
    /** 소유 회원 (v4.2 N7) */
    private Long memberId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    private LocalDate targetDate;
    private DayType dayType;
    private String reason;
    private String memo;
    private Integer isActive;
    /** 기간 휴식 묶음 ID (단건 등록은 NULL, v4.2 B6) */
    private Long rangeGroupId;
    /** 묶음의 활성 행 중 가장 이른 날짜 (조회 시 계산, 묶음이 없으면 NULL) */
    private LocalDate rangeStart;
    /** 묶음의 활성 행 중 가장 늦은 날짜 (조회 시 계산, 묶음이 없으면 NULL) */
    private LocalDate rangeEnd;

    public DayExceptionDto(Long exceptionId, Long novelId, LocalDate targetDate, DayType dayType, String reason,
            String memo, Integer isActive) {
        this.exceptionId = exceptionId;
        this.novelId = novelId;
        this.targetDate = targetDate;
        this.dayType = dayType;
        this.reason = reason;
        this.memo = memo;
        this.isActive = isActive;
    }
}
