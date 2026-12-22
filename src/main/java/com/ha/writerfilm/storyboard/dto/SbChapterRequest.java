package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리보드 챕터 생성/제목 수정 */
@Getter
@Setter
@NoArgsConstructor
public class SbChapterRequest {
    @NotBlank(message = "챕터 제목을 입력해 주세요.")
    private String title;
}
