package com.ha.writerfilm.version.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 버전 복원 요청 */
@Getter
@Setter
@NoArgsConstructor
public class VersionRestoreRequest {
    /** 클라이언트가 마지막으로 받은 회차 updatedAt (자동 저장과 같은 수정 토큰). 다르면 409 */
    @NotNull(message = "baseUpdatedAt이 필요합니다.")
    private LocalDateTime baseUpdatedAt;

    /** 복원 버전 메모 (선택, 최대 500바이트). 없으면 "yyyy-MM-dd HH:mm 버전에서 복원" */
    private String memo;
}
