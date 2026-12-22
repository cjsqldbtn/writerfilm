package com.ha.writerfilm.version.dto;

import java.time.LocalDateTime;

/**
 * 버전 복원 결과.
 *
 * @param chapterId     회차 ID
 * @param wordCount     복원 후 회차 글자 수
 * @param updatedAt     복원 후 회차 수정 토큰 (다음 자동 저장의 baseUpdatedAt)
 * @param changed       본문이 실제로 바뀌었는지 (현재 본문과 같으면 false, 버전도 만들지 않음)
 * @param backupVersion 복원 직전 본문을 보관한 자동 버전 (이미 같은 내용의 버전이 있거나 본문이 비어 있으면 null)
 * @param restoreVersion 복원 시점에 새로 만든 복원 버전 (changed=false면 null)
 */
public record VersionRestoreResult(Long chapterId, Integer wordCount, LocalDateTime updatedAt, boolean changed,
        VersionSummaryDto backupVersion, VersionSummaryDto restoreVersion) {
}
