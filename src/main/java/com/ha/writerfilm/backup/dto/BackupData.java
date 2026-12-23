package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 백업 데이터 본문 */
@Getter
@Setter
@NoArgsConstructor
public class BackupData {
    private BackupSettings settings;
    private List<BackupPreset> previewPresets = new ArrayList<>();
    private List<BackupTemplate> characterTemplates = new ArrayList<>();
    /** 삭제되지 않은 작품만 (작품 목록 순서) */
    private List<BackupNovel> novels = new ArrayList<>();
    private List<BackupPublisher> publishers = new ArrayList<>();
    /** 삭제되지 않은 작품의 계약만 */
    private List<BackupContract> contracts = new ArrayList<>();
    private List<BackupSettlement> settlements = new ArrayList<>();
    /** 메일 기록 메타데이터 (첨부 파일 본문은 포함하지 않음) */
    private List<BackupMail> mails = new ArrayList<>();
}
