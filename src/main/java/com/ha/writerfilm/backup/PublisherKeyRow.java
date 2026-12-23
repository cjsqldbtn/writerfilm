package com.ha.writerfilm.backup;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회원의 기존 출판사 (UX_PUBLISHER_NAME 기준 키 UPPER(TRIM(PUBLISHER_NAME))) */
@Getter
@Setter
@NoArgsConstructor
public class PublisherKeyRow {
    private Long publisherId;
    private String publisherName;
    private String nameKey;
}
