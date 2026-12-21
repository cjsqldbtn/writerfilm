package com.ha.writerfilm.chapter.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회차 순서 변경 요청: 해당 작품의 전체 회차 ID를 새 순서대로 나열 */
@Getter
@Setter
@NoArgsConstructor
public class ChapterOrderRequest {
    @NotEmpty(message = "chapterIds가 필요합니다.")
    private List<@NotNull Long> chapterIds;
}
