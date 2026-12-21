package com.ha.writerfilm.chapter.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회차 목록/메타데이터 (본문 제외) */
@Getter
@Setter
@NoArgsConstructor
public class ChapterSummaryDto {
    private Long chapterId;
    private Long novelId;
    private Integer chapterNo;
    private String title;
    private Integer wordCount;
    /** 자동 저장 충돌 감지 토큰 (TIMESTAMP(6)) */
    private LocalDateTime updatedAt;
}
