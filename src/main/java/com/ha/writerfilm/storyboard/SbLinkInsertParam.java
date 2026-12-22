package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM_CHAPTER INSERT 파라미터 (PK는 SEQ_SB_ITEM_CH_ID) */
@Getter
@Setter
@NoArgsConstructor
public class SbLinkInsertParam {
    private Long itemChapterId;
    private Long itemId;
    private Long chapterId;
    private String linkRole;
}
