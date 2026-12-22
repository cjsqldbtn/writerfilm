package com.ha.writerfilm.world.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WorldRelationRequest {
    private Long targetSettingId;
    private String relationType;
}
