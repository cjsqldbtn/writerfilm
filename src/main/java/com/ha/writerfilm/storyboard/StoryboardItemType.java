package com.ha.writerfilm.storyboard;

/**
 * 스토리 항목 유형 (STORYBOARD_ITEM.ITEM_TYPE, 설계서 5.6: 사건, 복선, 회수, 인물 변화, 기타).
 * DDL에 CHECK 제약이 없으므로 애플리케이션에서 아래 코드만 허용한다.
 */
public enum StoryboardItemType {
    /** 사건 */
    EVENT,
    /** 복선 */
    FORESHADOW,
    /** 회수 */
    PAYOFF,
    /** 인물 변화 */
    CHARACTER,
    /** 기타 */
    ETC;

    public static StoryboardItemType parse(String value) {
        return StoryboardCodes.parse(StoryboardItemType.class, value, "항목 유형", null);
    }
}
