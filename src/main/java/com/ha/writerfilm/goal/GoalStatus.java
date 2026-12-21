package com.ha.writerfilm.goal;

/**
 * 작품 목표 진행 상태 (설계서 5.3 예외 처리).
 * 판정 순서: COMPLETED > NO_DEADLINE > NO_TARGET > OVERDUE > NO_SCHEDULE > IN_PROGRESS
 */
public enum GoalStatus {
    /** 목표 글자 수 달성 (목표 > 0 이고 현재 >= 목표) */
    COMPLETED("완료"),
    /** 마감일 미설정 - 일일 목표를 계산하지 않는다 */
    NO_DEADLINE("마감일 없음"),
    /** 마감일은 있으나 목표 글자 수 미설정(0) - 미달성 개념이 없으므로 지연/일일 목표를 판정하지 않는다 */
    NO_TARGET("목표 미설정"),
    /** 마감일이 지났고 목표 미달성 */
    OVERDUE("지연"),
    /** 남은 집필 가능 일수가 0일인데 남은 글자 수가 있음 (0으로 나누지 않음) */
    NO_SCHEDULE("집필 일정 없음"),
    /** 진행 중 */
    IN_PROGRESS("진행 중");

    private final String label;

    GoalStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
