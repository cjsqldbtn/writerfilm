package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM 조회 결과 (NEEDS_CHECK는 NUMBER(1) 그대로). 회차 연결 조회 시 linkRole이 채워진다 */
@Getter
@Setter
@NoArgsConstructor
public class SbItemRow {
    private Long itemId;
    private Long novelId;
    private Long storyboardChapterId;
    private String storyboardChapterTitle;
    private Integer storyboardChapterOrder;
    private String itemType;
    private String title;
    private String content;
    private String status;
    private Integer needsCheck;
    private Integer displayOrder;
    /** findItemsLinkedToChapter 에서만 사용 */
    private String linkRole;
}
