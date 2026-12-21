package com.ha.writerfilm.schedule.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 날짜별 메모 등록 */
@Getter
@Setter
public class MemoCreateRequest {
    /** null이면 전체 작품 공통 */
    private Long novelId;

    @NotNull(message = "메모 날짜는 필수입니다.")
    private LocalDate memoDate;

    @NotBlank(message = "메모 내용은 필수입니다.")
    @Size(max = 2000, message = "메모는 2000자 이하여야 합니다.")
    private String content;
}
