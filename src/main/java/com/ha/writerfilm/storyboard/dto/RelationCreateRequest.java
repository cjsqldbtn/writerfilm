package com.ha.writerfilm.storyboard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 항목 간 관계 생성 (출발 → 대상) */
@Getter
@Setter
@NoArgsConstructor
public class RelationCreateRequest {
    @NotNull(message = "sourceItemId가 필요합니다.")
    private Long sourceItemId;
    @NotNull(message = "targetItemId가 필요합니다.")
    private Long targetItemId;
    @NotBlank(message = "관계 유형을 선택해 주세요.")
    private String relationType;
}
