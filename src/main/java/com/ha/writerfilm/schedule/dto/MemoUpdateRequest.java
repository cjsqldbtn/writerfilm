package com.ha.writerfilm.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 날짜별 메모 내용 수정 */
@Getter
@Setter
public class MemoUpdateRequest {
    @NotBlank(message = "메모 내용은 필수입니다.")
    @Size(max = 2000, message = "메모는 2000자 이하여야 합니다.")
    private String content;
}
