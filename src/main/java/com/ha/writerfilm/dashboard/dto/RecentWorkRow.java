package com.ha.writerfilm.dashboard.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 최근 수정한 회차 (대시보드 최근 작업) */
@Getter
@Setter
@NoArgsConstructor
public class RecentWorkRow {
    private Long chapterId;
    private Integer chapterNo;
    private String chapterTitle;
    private Long novelId;
    private String novelTitle;
    private LocalDateTime updatedAt;
}
