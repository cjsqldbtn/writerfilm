package com.ha.writerfilm.world.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 세계관 관계 (WORLD_RELATION) + 양쪽 설정의 제목·카테고리 */
@Getter
@Setter
@NoArgsConstructor
public class WorldRelationDto {
    private Long relationId;
    private Long sourceSettingId;
    private String sourceTitle;
    private String sourceCategory;
    private Long targetSettingId;
    private String targetTitle;
    private String targetCategory;
    private String relationType;
}
