package com.ha.writerfilm.chapter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회차 메타데이터(제목) 수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class ChapterTitleRequest {
    @NotBlank(message = "회차 제목을 입력해 주세요.")
    @Size(max = 200, message = "회차 제목은 200자 이하여야 합니다.")
    private String title;
}
