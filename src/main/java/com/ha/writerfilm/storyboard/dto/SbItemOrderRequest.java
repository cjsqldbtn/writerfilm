package com.ha.writerfilm.storyboard.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 한 챕터 안 항목 순서 변경: 챕터의 전체 항목 ID를 새 순서대로 */
@Getter
@Setter
@NoArgsConstructor
public class SbItemOrderRequest {
    @NotNull(message = "itemIds가 필요합니다.")
    private List<Long> itemIds;
}
