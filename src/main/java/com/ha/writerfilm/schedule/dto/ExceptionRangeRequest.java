package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 기간 휴식일 등록: 시작일~종료일을 날짜별 행으로 생성(설계서 7.2) */
@Getter
@Setter
public class ExceptionRangeRequest {
    /** null이면 전체 작품 공통 */
    private Long novelId;

    @NotNull(message = "시작일은 필수입니다.")
    private LocalDate startDate;

    @NotNull(message = "종료일은 필수입니다.")
    private LocalDate endDate;

    /** 생략 시 REST */
    private DayType dayType;

    @Size(max = 100, message = "사유는 100자 이하여야 합니다.")
    private String reason;

    @Size(max = 500, message = "메모는 500자 이하여야 합니다.")
    private String memo;
}
