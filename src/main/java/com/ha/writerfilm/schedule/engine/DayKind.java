package com.ha.writerfilm.schedule.engine;

/**
 * 날짜별 최종 일정 유형 (설계서 5.1 대시보드 캘린더: 집필일/정기 휴식/일회성 휴식/예외 집필일/주말 제외).
 */
public enum DayKind {
    /** 기본 집필일 또는 WORK 요일 규칙 */
    WRITING_DAY("집필일", true),
    /** REST 요일 규칙 (정기 휴식) */
    REGULAR_REST("정기 휴식", false),
    /** REST 날짜 예외 (일회성/기간 휴식) */
    ONE_TIME_REST("일회성 휴식", false),
    /** WORK 날짜 예외 (예외 집필일) */
    EXCEPTION_WORK("예외 집필일", true),
    /** 회원 설정의 주말(토·일) 제외 옵션 (설계서 5.3 우선순위 6, v4.2) */
    WEEKEND_REST("주말 제외", false);

    private final String label;
    private final boolean writable;

    DayKind(String label, boolean writable) {
        this.label = label;
        this.writable = writable;
    }

    public String getLabel() {
        return label;
    }

    public boolean isWritable() {
        return writable;
    }
}
