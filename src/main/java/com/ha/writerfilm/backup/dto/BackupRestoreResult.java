package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 복원 결과 요약 */
@Getter
@Setter
@NoArgsConstructor
public class BackupRestoreResult {
    /** 새로 만든 항목 수 */
    private Map<String, Integer> created = new LinkedHashMap<>();
    /** 건너뛴 항목 수 (이름 중복, 참조 대상 없음, 중복 관계 등) */
    private Map<String, Integer> skipped = new LinkedHashMap<>();
    /** 같은 이름의 기존 출판사에 합친 수 */
    private int mergedPublishers;
    private boolean settingsRestored;
    /** 새로 만든 작품 ID (목록 맨 위부터) */
    private List<Long> novelIds = new ArrayList<>();
    private List<String> warnings = new ArrayList<>();
}
