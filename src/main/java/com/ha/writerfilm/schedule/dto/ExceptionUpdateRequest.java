package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 예외 일정 수정 (적용 범위는 변경하지 않는다) */
@Getter
@Setter
public class ExceptionUpdateRequest {
    @NotNull(message = "대상 날짜는 필수입니다.")
    private LocalDate targetDate;

    @NotNull(message = "유형(REST/WORK)은 필수입니다.")
    private DayType dayType;

    @Size(max = 100, message = "사유는 100자 이하여야 합니다.")
    private String reason;

    @Size(max = 500, message = "메모는 500자 이하여야 합니다.")
    private String memo;
}
