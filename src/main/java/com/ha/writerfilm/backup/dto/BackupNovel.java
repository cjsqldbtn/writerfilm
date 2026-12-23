package com.ha.writerfilm.backup.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** NOVEL 과 작품에 딸린 원고·스토리보드·캐릭터·세계관 */
@Getter
@Setter
@NoArgsConstructor
public class BackupNovel {
    private Long id;
    private String title;
    private Long targetWordCount;
    private LocalDate deadline;
    private String status;
    private Integer displayOrder;
    private List<BackupChapter> chapters = new ArrayList<>();
    private List<BackupSbChapter> storyboardChapters = new ArrayList<>();
    private List<BackupSbRelation> storyboardRelations = new ArrayList<>();
    private List<BackupCharacterField> characterFields = new ArrayList<>();
    private List<BackupCharacter> characters = new ArrayList<>();
    private List<BackupWorldSetting> worldSettings = new ArrayList<>();
    private List<BackupWorldRelation> worldRelations = new ArrayList<>();
}
