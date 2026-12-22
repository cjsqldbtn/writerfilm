package com.ha.writerfilm.version.dto;

import java.time.LocalDateTime;

import com.ha.writerfilm.version.VersionType;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 버전 목록 항목 (본문 제외). 설계서 5.5: 저장 날짜, 버전 유형, 메모 표시 */
@Getter
@Setter
@NoArgsConstructor
public class VersionSummaryDto {
    private Long versionId;
    private Long chapterId;
    /** 소유권 검증용 (회차의 작품) */
    private Long novelId;
    private VersionType versionType;
    private String versionMemo;
    /** 버전 생성 당시 회원 글자 수 기준으로 센 글자 수 */
    private Integer wordCount;
    private LocalDateTime createdAt;
}
