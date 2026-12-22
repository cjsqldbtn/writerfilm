package com.ha.writerfilm.storyboard.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리보드 챕터(큰 구간)와 소속 항목 */
@Getter
@Setter
@NoArgsConstructor
public class StoryboardChapterDto {
    private Long storyboardChapterId;
    private Long novelId;
    private Integer chapterOrder;
    private String title;
    private List<StoryboardItemDto> items = new ArrayList<>();
}
