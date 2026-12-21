package com.ha.writerfilm.schedule.dto;

import com.ha.writerfilm.schedule.domain.DayType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 정기 휴식일 패널 토글: (범위, 요일)당 활성 규칙 1건을 등록/수정 */
@Getter
@Setter
public class RuleUpsertRequest {
    /** null이면 전체 작품 공통 */
    private Long novelId;

    @NotNull(message = "요일은 필수입니다.")
    @Min(value = 1, message = "요일은 1(월)~7(일)이어야 합니다.")
    @Max(value = 7, message = "요일은 1(월)~7(일)이어야 합니다.")
    private Integer dayOfWeek;

    @NotNull(message = "유형(REST/WORK)은 필수입니다.")
    private DayType dayType;

    @Size(max = 200, message = "메모는 200자 이하여야 합니다.")
    private String memo;
}
