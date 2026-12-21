package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_EXCEPTION 행 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DayExceptionDto {
    private Long exceptionId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    private LocalDate targetDate;
    private DayType dayType;
    private String reason;
    private String memo;
    private Integer isActive;
}
