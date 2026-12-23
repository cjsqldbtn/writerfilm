package com.ha.writerfilm.publisher.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 출판사 생성·수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class PublisherRequest {
    private String publisherName;
    /** 대표 이메일 (선택) */
    private String email;
}
