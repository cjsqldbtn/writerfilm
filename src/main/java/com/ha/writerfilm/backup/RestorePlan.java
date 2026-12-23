package com.ha.writerfilm.backup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupSettlement;
import com.ha.writerfilm.backup.dto.BackupTemplate;
import com.ha.writerfilm.member.editor.EditorSettings;
import com.ha.writerfilm.member.settings.MemberSettings;
import com.ha.writerfilm.preset.PresetRow;

import lombok.Getter;

/**
 * 검증·정규화를 마친 복원 계획 ({@link BackupPlanner} 결과). 파일 내부만 보고 판단할 수 있는 건너뛰기(파일 안 이름 중복,
 * 참조 대상 없음, 중복 관계)는 이미 반영되어 있다. 현재 계정과의 이름 충돌은 서비스가 DB를 보고 판단한다.
 * 목록의 객체는 정규화된 값으로 바뀌어 있고 순서 값(회차 번호, 표시 순서)은 1부터 다시 매겨져 있다.
 */
@Getter
public class RestorePlan {
    String exportedAt;
    /** 둘 다 검증을 통과했을 때만 값이 있다 */
    MemberSettings writingSettings;
    EditorSettings editorSettings;
    final List<PresetRow> presets = new ArrayList<>();
    final List<BackupTemplate> templates = new ArrayList<>();
    /** 작품 목록 순서(위→아래) */
    final List<BackupNovel> novels = new ArrayList<>();
    /** 파일 안 이름 중복을 합친 뒤의 출판사 */
    final List<BackupPublisher> publishers = new ArrayList<>();
    /** 파일 안 출판사 ID → 대표(남긴) 출판사의 파일 안 ID */
    final Map<Long, Long> publisherAlias = new LinkedHashMap<>();
    final List<BackupContract> contracts = new ArrayList<>();
    final List<BackupSettlement> settlements = new ArrayList<>();
    final List<BackupMail> mails = new ArrayList<>();
    /** 만들 항목 수 (DB 충돌 판단 전) */
    final Tally counts = new Tally();
    /** 파일 내부 문제로 건너뛸 항목 수 */
    final Tally skipped = new Tally();
    final List<String> warnings = new ArrayList<>();
    int mailAttachmentCount;

    public boolean hasSettings() {
        return writingSettings != null && editorSettings != null;
    }
}
