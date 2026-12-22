package com.ha.writerfilm.storyboard.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리 항목 (확인 필요 플래그, 연결 회차 포함) */
@Getter
@Setter
@NoArgsConstructor
public class StoryboardItemDto {
    private Long itemId;
    private Long novelId;
    private Long storyboardChapterId;
    private String storyboardChapterTitle;
    private Integer storyboardChapterOrder;
    private String itemType;
    private String title;
    private String content;
    private String status;
    /** 확인 필요 (DB NEEDS_CHECK = 1) */
    private boolean needsCheck;
    private Integer displayOrder;
    /** 연결된 원고 회차 (회차 번호순) */
    private List<ItemChapterLinkDto> links = new ArrayList<>();
}
