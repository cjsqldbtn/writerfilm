package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM_RELATION INSERT 파라미터 (PK는 SEQ_SB_REL_ID) */
@Getter
@Setter
@NoArgsConstructor
public class SbRelationInsertParam {
    private Long relationId;
    private Long sourceItemId;
    private Long targetItemId;
    private String relationType;
}
