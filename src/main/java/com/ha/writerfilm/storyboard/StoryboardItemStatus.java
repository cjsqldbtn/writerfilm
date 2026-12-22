package com.ha.writerfilm.storyboard;

/** 스토리 항목 진행 상태 (STORYBOARD_ITEM.STATUS, 설계서 5.6: 기획, 진행 중, 완료 등). 기본값 PLANNED */
public enum StoryboardItemStatus {
    /** 기획 */
    PLANNED,
    /** 진행 중 */
    IN_PROGRESS,
    /** 완료 */
    DONE;

    public static StoryboardItemStatus parse(String value) {
        return StoryboardCodes.parse(StoryboardItemStatus.class, value, "진행 상태", PLANNED);
    }
}
