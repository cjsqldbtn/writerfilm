package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 관계 + 양쪽 항목 요약 조회 결과 */
@Getter
@Setter
@NoArgsConstructor
public class SbRelationRow {
    private Long relationId;
    private String relationType;
    private Long sourceItemId;
    private String sourceTitle;
    private String sourceItemType;
    private String sourceStatus;
    private Integer sourceNeedsCheck;
    private Long sourceStoryboardChapterId;
    private String sourceStoryboardChapterTitle;
    private Long targetItemId;
    private String targetTitle;
    private String targetItemType;
    private String targetStatus;
    private Integer targetNeedsCheck;
    private Long targetStoryboardChapterId;
    private String targetStoryboardChapterTitle;
}
