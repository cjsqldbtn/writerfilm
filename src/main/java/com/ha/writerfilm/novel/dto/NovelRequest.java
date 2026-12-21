package com.ha.writerfilm.novel.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 생성/수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class NovelRequest {
    @NotBlank(message = "작품 제목을 입력해 주세요.")
    @Size(max = 200, message = "작품 제목은 200자 이하여야 합니다.")
    private String title;

    /** NUMBER(12) */
    @NotNull(message = "목표 글자 수를 입력해 주세요.")
    @Min(value = 0, message = "목표 글자 수는 0 이상이어야 합니다.")
    @Max(value = 999_999_999_999L, message = "목표 글자 수가 너무 큽니다.")
    private Long targetWordCount;

    /** 선택 */
    private LocalDate deadline;

    /** PLANNING, WRITING, PAUSED, COMPLETED. 생성 시 생략하면 PLANNING, 수정 시 생략하면 기존 값 유지 */
    private String status;
}
