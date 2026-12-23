package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 전체 백업 파일 (JSON). 최상위 키: format, formatVersion, app, exportedAt, note, excluded, data.
 * 파일 안의 id 값은 원래 DB ID이며 파일 안에서 서로를 가리키는 참조 키로만 쓴다(복원 시 모두 새 ID를 받는다).
 */
@Getter
@Setter
@NoArgsConstructor
public class BackupFile {
    /** 항상 "writerfilm-backup" */
    private String format;
    /** 파일 형식 버전 (현재 1) */
    private Integer formatVersion;
    /** 항상 "writerfilm" */
    private String app;
    /** 내보낸 시각 (ISO-8601, 시간대 포함) */
    private String exportedAt;
    /** 안내 문구 (첨부 파일 본문 미포함 등) */
    private String note;
    /** 포함하지 않은 항목 목록 (안내용) */
    private List<String> excluded = new ArrayList<>();
    private BackupData data;
}
