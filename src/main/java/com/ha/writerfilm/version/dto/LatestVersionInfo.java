package com.ha.writerfilm.version.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 회차의 마지막 버전 (자동 버전 정책 판단용) */
@Getter
@Setter
@NoArgsConstructor
public class LatestVersionInfo {
    private Long versionId;
    private String contentHash;
    /** 마지막 버전 생성 후 지난 초 (DB 시각 기준으로 계산해 앱 서버와 DB 서버의 시간대 차이에 영향받지 않음) */
    private Long elapsedSeconds;
}
