package com.ha.writerfilm.storyboard;

/**
 * 스토리 항목 간 관계 유형 (STORYBOARD_ITEM_RELATION.RELATION_TYPE, 설계서 7.4 / 12장 "설정 → 단서 → 회수").
 * 출발(SOURCE) → 대상(TARGET) 방향으로 읽는다.
 */
public enum StoryboardRelationType {
    /** 설정 → 단서 */
    CLUE,
    /** 단서 → 회수 */
    PAYOFF,
    /** 설정 → 회수 (최종 해결) */
    RESOLUTION;

    public static StoryboardRelationType parse(String value) {
        return StoryboardCodes.parse(StoryboardRelationType.class, value, "관계 유형", null);
    }
}
