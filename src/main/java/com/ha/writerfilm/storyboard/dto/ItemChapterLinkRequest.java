package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 항목에 원고 회차 연결. linkRole 생략 시 RELATED */
@Getter
@Setter
@NoArgsConstructor
public class ItemChapterLinkRequest {
    @NotNull(message = "chapterId가 필요합니다.")
    private Long chapterId;
    private String linkRole;
}
