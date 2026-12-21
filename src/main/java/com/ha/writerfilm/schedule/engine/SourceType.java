package com.ha.writerfilm.schedule.engine;

/** 날짜 판정 근거의 종류 */
public enum SourceType {
    /** 특정 날짜 예외 (WRITING_DAY_EXCEPTION) */
    DATE_EXCEPTION,
    /** 요일 반복 규칙 (WRITING_DAY_RULE) */
    WEEKLY_RULE,
    /** 회원 설정의 주말 제외 옵션 (MEMBER.EXCLUDE_WEEKENDS) */
    WEEKEND_OPTION,
    /** 아무 설정도 없음 → 기본 집필일 */
    DEFAULT
}
