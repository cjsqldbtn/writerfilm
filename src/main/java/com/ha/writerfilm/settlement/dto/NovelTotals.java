package com.ha.writerfilm.settlement.dto;

import lombok.Getter;

/** 작품별 합계 */
@Getter
public class NovelTotals extends AmountTotals {
    private final Long novelId;
    private final String novelTitle;
    private final boolean novelDeleted;

    public NovelTotals(Long novelId, String novelTitle, boolean novelDeleted) {
        this.novelId = novelId;
        this.novelTitle = novelTitle;
        this.novelDeleted = novelDeleted;
    }
}
