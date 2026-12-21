package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;

public record ExceptionResponse(Long exceptionId, Long novelId, Scope scope, LocalDate targetDate, int dayOfWeek,
        DayType dayType, String reason, String memo) {

    public static ExceptionResponse from(DayExceptionDto e) {
        return new ExceptionResponse(e.getExceptionId(), e.getNovelId(), Scope.of(e.getNovelId()), e.getTargetDate(),
                e.getTargetDate().getDayOfWeek().getValue(), e.getDayType(), e.getReason(), e.getMemo());
    }
}
