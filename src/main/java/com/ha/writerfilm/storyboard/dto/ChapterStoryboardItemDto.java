package com.ha.writerfilm.storyboard.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 원고 회차에 연결된 스토리 항목 (에디터 '연결된 스토리보드 항목' 패널용) */
@Getter
@Setter
@NoArgsConstructor
public class ChapterStoryboardItemDto {
    /** 이 회차와의 연결 역할 */
    private String linkRole;
    private StoryboardItemDto item;
}
