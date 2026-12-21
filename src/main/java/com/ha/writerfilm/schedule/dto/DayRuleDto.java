package com.ha.writerfilm.schedule.dto;

import com.ha.writerfilm.schedule.domain.DayType;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WRITING_DAY_RULE 행 */
@Getter
@Setter
@NoArgsConstructor
public class DayRuleDto {
    private Long ruleId;
    /** 소유 회원 (v4.2 N7) */
    private Long memberId;
    /** NULL이면 전체 공통 */
    private Long novelId;
    /** 월=1 ~ 일=7 */
    private Integer dayOfWeek;
    private DayType dayType;
    private String memo;
    private Integer isActive;

    public DayRuleDto(Long ruleId, Long novelId, Integer dayOfWeek, DayType dayType, String memo, Integer isActive) {
        this.ruleId = ruleId;
        this.novelId = novelId;
        this.dayOfWeek = dayOfWeek;
        this.dayType = dayType;
        this.memo = memo;
        this.isActive = isActive;
    }
}
