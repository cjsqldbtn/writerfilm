package com.ha.writerfilm.storyboard;

/** 항목-회차 연결 역할 (STORYBOARD_ITEM_CHAPTER.LINK_ROLE, 설계서 7.4: 설정, 단서, 회수, 관련 회차). 기본값 RELATED */
public enum StoryboardLinkRole {
    /** 설정 */
    SETUP,
    /** 단서 */
    CLUE,
    /** 회수 */
    PAYOFF,
    /** 관련 회차 */
    RELATED;

    public static StoryboardLinkRole parse(String value) {
        return StoryboardCodes.parse(StoryboardLinkRole.class, value, "연결 역할", RELATED);
    }
}
