package com.ha.writerfilm.storyboard.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리 항목 - 원고 회차 연결 (N:M) */
@Getter
@Setter
@NoArgsConstructor
public class ItemChapterLinkDto {
    private Long itemId;
    private Long chapterId;
    private Integer chapterNo;
    private String chapterTitle;
    private String linkRole;
    private LocalDateTime createdAt;
}
