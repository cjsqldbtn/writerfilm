package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 확인 필요 토글 */
@Getter
@Setter
@NoArgsConstructor
public class NeedsCheckRequest {
    @NotNull(message = "needsCheck가 필요합니다.")
    private Boolean needsCheck;
}
