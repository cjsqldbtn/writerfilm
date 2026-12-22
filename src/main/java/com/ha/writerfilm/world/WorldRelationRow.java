package com.ha.writerfilm.world;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WORLD_RELATION 행 + 출발 설정의 작품 ID */
@Getter
@Setter
@NoArgsConstructor
public class WorldRelationRow {
    private Long relationId;
    private Long sourceSettingId;
    private Long targetSettingId;
    private String relationType;
    private Long novelId;
}
