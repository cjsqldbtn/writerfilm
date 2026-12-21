package com.ha.writerfilm.schedule.dto;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;

public record RuleResponse(Long ruleId, Long novelId, Scope scope, int dayOfWeek, DayType dayType, String memo) {

    public static RuleResponse from(DayRuleDto r) {
        return new RuleResponse(r.getRuleId(), r.getNovelId(), Scope.of(r.getNovelId()), r.getDayOfWeek(),
                r.getDayType(), r.getMemo());
    }
}
