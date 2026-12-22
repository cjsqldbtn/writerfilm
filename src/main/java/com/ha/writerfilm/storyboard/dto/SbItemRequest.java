package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리 항목 생성/수정 (수정은 전체 값 교체). status 생략 시 PLANNED, needsCheck 생략 시 false */
@Getter
@Setter
@NoArgsConstructor
public class SbItemRequest {
    @NotBlank(message = "항목 유형을 선택해 주세요.")
    private String itemType;
    @NotBlank(message = "항목 제목을 입력해 주세요.")
    private String title;
    private String content;
    private String status;
    private Boolean needsCheck;
}
