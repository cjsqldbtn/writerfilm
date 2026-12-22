package com.ha.writerfilm.storyboard.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 항목 상세: 항목 + 이 항목이 출발 또는 대상인 관계 */
@Getter
@Setter
@NoArgsConstructor
public class StoryboardItemDetailDto extends StoryboardItemDto {
    private List<StoryboardRelationDto> relations = new ArrayList<>();
}
