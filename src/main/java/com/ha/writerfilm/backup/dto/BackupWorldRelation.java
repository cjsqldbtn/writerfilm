package com.ha.writerfilm.backup.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WORLD_RELATION: 같은 작품 worldSettings[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupWorldRelation {
    @JsonIgnore
    private Long novelId;
    private Long sourceSettingId;
    private Long targetSettingId;
    private String relationType;
}
