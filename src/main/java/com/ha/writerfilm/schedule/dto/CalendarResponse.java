package com.ha.writerfilm.schedule.dto;

import java.util.List;

/** 월간 캘린더 읽기 모델 (대시보드 읽기 전용 달력 + 집필 일정 달력 탭 공용) */
public record CalendarResponse(int year, int month, Long novelId, int writableDays, int restDays,
        List<CalendarDayResponse> days) {
}
