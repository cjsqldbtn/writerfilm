package com.ha.writerfilm.novel.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 조회 응답 (목록/상세 공통) */
@Getter
@Setter
@NoArgsConstructor
public class NovelDto {
    private Long novelId;
    private String title;
    private Long targetWordCount;
    private LocalDate deadline;
    private String status;
    /** 작품 목록 표시 순서 (v4.5) */
    private Integer displayOrder;
    /** 현재 누적 글자 수 = SUM(CHAPTER.WORD_COUNT) */
    private Long currentWordCount;
    private Integer chapterCount;
    /** 진행률(%) - 목표 글자 수가 0이면 null */
    private Double progressRate;
}
