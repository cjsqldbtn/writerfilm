package com.ha.writerfilm.storyboard.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리보드 챕터 순서 변경: 작품의 전체 챕터 ID를 새 순서대로 */
@Getter
@Setter
@NoArgsConstructor
public class SbChapterOrderRequest {
    @NotNull(message = "storyboardChapterIds가 필요합니다.")
    private List<Long> storyboardChapterIds;
}
