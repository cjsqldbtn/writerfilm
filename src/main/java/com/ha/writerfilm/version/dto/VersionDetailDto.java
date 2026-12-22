package com.ha.writerfilm.version.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 버전 상세 (리치 텍스트 HTML 본문 포함) */
@Getter
@Setter
@NoArgsConstructor
public class VersionDetailDto extends VersionSummaryDto {
    private String content;
}
