package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 일회성 휴식일(REST) 또는 예외 집필일(WORK) 등록 */
@Getter
@Setter
public class ExceptionCreateRequest {
    /** null이면 전체 작품 공통 */
    private Long novelId;

    @NotNull(message = "대상 날짜는 필수입니다.")
    private LocalDate targetDate;

    @NotNull(message = "유형(REST/WORK)은 필수입니다.")
    private DayType dayType;

    @Size(max = 100, message = "사유는 100자 이하여야 합니다.")
    private String reason;

    @Size(max = 500, message = "메모는 500자 이하여야 합니다.")
    private String memo;
}
