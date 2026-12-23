package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 복원 미리보기 결과 (DB에 쓰지 않음).
 * counts: 파일에서 복원 대상이 되는 항목 수(파일 내부 검사로 건너뛸 항목은 제외),
 * skipped: 파일 내부 문제로 건너뛸 항목 수, conflicts: 현재 계정과 이름이 겹치는 항목.
 */
@Getter
@Setter
@NoArgsConstructor
public class BackupPreviewResult {
    private Integer formatVersion;
    private String exportedAt;
    private boolean settingsIncluded;
    private Map<String, Integer> counts = new LinkedHashMap<>();
    private Map<String, Integer> skipped = new LinkedHashMap<>();
    /** 같은 이름이 이미 있어 건너뛸 프리셋 */
    private List<String> presetConflicts = new ArrayList<>();
    /** 같은 이름이 이미 있어 건너뛸 캐릭터 속성 양식 */
    private List<String> templateConflicts = new ArrayList<>();
    /** 같은 이름이 이미 있어 기존 출판사에 합칠 출판사 */
    private List<String> publisherMerges = new ArrayList<>();
    /** 프리셋 최대 개수를 넘어 건너뛸 수 */
    private int presetOverflow;
    private List<String> warnings = new ArrayList<>();
    /** 백업에 포함되지 않는 항목 (안내용) */
    private List<String> notIncluded = new ArrayList<>();
}
