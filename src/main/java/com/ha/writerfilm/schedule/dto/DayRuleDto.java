package com.ha.writerfilm.schedule.dto;

import com.ha.writerfilm.schedule.domain.DayType;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_RULE 행 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DayRuleDto {
    private Long ruleId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    /** 월=1 ~ 일=7 */
    private Integer dayOfWeek;
    private DayType dayType;
    private String memo;
    private Integer isActive;
}
