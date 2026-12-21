package com.ha.writerfilm.chapter.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회차 상세 (리치 텍스트 HTML 본문 포함) */
@Getter
@Setter
@NoArgsConstructor
public class ChapterDetailDto extends ChapterSummaryDto {
    private String content;
}
