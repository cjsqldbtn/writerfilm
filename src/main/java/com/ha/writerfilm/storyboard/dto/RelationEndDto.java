package com.ha.writerfilm.storyboard.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 관계 한쪽 항목 요약 */
@Getter
@Setter
@NoArgsConstructor
public class RelationEndDto {
    private Long itemId;
    private String title;
    private String itemType;
    private String status;
    private boolean needsCheck;
    private Long storyboardChapterId;
    private String storyboardChapterTitle;
}
