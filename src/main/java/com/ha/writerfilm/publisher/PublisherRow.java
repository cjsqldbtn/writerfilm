package com.ha.writerfilm.publisher;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** PUBLISHER 행 + 메일 기록 수 */
@Getter
@Setter
@NoArgsConstructor
public class PublisherRow {
    private Long publisherId;
    private Long memberId;
    private String publisherName;
    private String email;
    /** 조회 전용: 이 출판사의 메일 기록 수 */
    private Integer mailCount;
}
