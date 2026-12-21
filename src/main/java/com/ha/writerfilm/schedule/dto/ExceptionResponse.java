package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;

/**
 * @param rangeGroupId 기간 휴식 묶음 ID (단건 등록은 null)
 * @param rangeStart   묶음의 활성 날짜 중 가장 이른 날짜 (묶음이 없으면 null)
 * @param rangeEnd     묶음의 활성 날짜 중 가장 늦은 날짜 (묶음이 없으면 null)
 */
public record ExceptionResponse(Long exceptionId, Long novelId, Scope scope, LocalDate targetDate, int dayOfWeek,
        DayType dayType, String reason, String memo, Long rangeGroupId, LocalDate rangeStart, LocalDate rangeEnd) {

    public static ExceptionResponse from(DayExceptionDto e) {
        return new ExceptionResponse(e.getExceptionId(), e.getNovelId(), Scope.of(e.getNovelId()), e.getTargetDate(),
                e.getTargetDate().getDayOfWeek().getValue(), e.getDayType(), e.getReason(), e.getMemo(),
                e.getRangeGroupId(), e.getRangeGroupId() == null ? null : e.getRangeStart(),
                e.getRangeGroupId() == null ? null : e.getRangeEnd());
    }
}
