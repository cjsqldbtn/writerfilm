package com.ha.writerfilm.schedule.domain;

/**
 * 일정 적용 범위. NOVEL_ID가 NULL이면 GLOBAL(전체 작품 공통), 값이 있으면 NOVEL(현재 작품 전용).
 */
public enum Scope {
    GLOBAL, NOVEL;

    public static Scope of(Long novelId) {
        return novelId == null ? GLOBAL : NOVEL;
    }
}
