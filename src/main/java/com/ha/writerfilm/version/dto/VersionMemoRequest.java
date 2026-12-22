package com.ha.writerfilm.version.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 버전 메모 수정 요청 (빈 값이면 메모 삭제) */
@Getter
@Setter
@NoArgsConstructor
public class VersionMemoRequest {
    private String memo;
}
