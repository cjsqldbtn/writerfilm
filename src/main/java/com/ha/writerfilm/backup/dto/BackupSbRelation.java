package com.ha.writerfilm.backup.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM_RELATION: 같은 작품 스토리보드 항목 id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupSbRelation {
    @JsonIgnore
    private Long novelId;
    private Long sourceItemId;
    private Long targetItemId;
    private String relationType;
}
