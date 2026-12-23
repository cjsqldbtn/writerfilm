package com.ha.writerfilm.settlement.dto;

import lombok.Getter;

/** 출판사별 합계 */
@Getter
public class PublisherTotals extends AmountTotals {
    private final Long publisherId;
    private final String publisherName;

    public PublisherTotals(Long publisherId, String publisherName) {
        this.publisherId = publisherId;
        this.publisherName = publisherName;
    }
}
