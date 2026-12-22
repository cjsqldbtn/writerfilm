package com.ha.writerfilm.storyboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** STORYBOARD_ITEM INSERT/UPDATE 파라미터 (PK는 SEQ_SB_ITEM_ID, needsCheck는 0/1) */
@Getter
@Setter
@NoArgsConstructor
public class SbItemParam {
    private Long itemId;
    private Long storyboardChapterId;
    private String itemType;
    private String title;
    private String content;
    private String status;
    private Integer needsCheck;
    private Integer displayOrder;
}
