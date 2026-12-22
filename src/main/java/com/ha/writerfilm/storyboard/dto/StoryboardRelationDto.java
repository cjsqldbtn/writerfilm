package com.ha.writerfilm.storyboard.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스토리 항목 간 관계 (출발 → 대상) */
@Getter
@Setter
@NoArgsConstructor
public class StoryboardRelationDto {
    private Long relationId;
    private String relationType;
    private RelationEndDto source;
    private RelationEndDto target;
}
