package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 항목을 다른 챕터로 이동 (대상 챕터의 맨 뒤에 붙는다) */
@Getter
@Setter
@NoArgsConstructor
public class SbItemMoveRequest {
    @NotNull(message = "storyboardChapterId가 필요합니다.")
    private Long storyboardChapterId;
}
