package com.ha.writerfilm.backup;

import java.util.List;

/** 결과 요약(created/skipped/counts)에 쓰는 항목 키. 화면은 이 키로 한글 이름을 붙인다 */
public final class BackupKeys {
    public static final String SETTINGS = "settings";
    public static final String PRESETS = "previewPresets";
    public static final String TEMPLATES = "characterTemplates";
    public static final String TEMPLATE_FIELDS = "characterTemplateFields";
    public static final String NOVELS = "novels";
    public static final String CHAPTERS = "chapters";
    public static final String SB_CHAPTERS = "storyboardChapters";
    public static final String SB_ITEMS = "storyboardItems";
    public static final String SB_LINKS = "storyboardLinks";
    public static final String SB_RELATIONS = "storyboardRelations";
    public static final String CHARACTER_FIELDS = "characterFields";
    public static final String CHARACTERS = "characters";
    public static final String CHARACTER_VALUES = "characterValues";
    public static final String WORLD_SETTINGS = "worldSettings";
    public static final String WORLD_RELATIONS = "worldRelations";
    public static final String PUBLISHERS = "publishers";
    public static final String CONTRACTS = "contracts";
    public static final String SETTLEMENTS = "settlements";
    public static final String MAILS = "mails";
    /** 첨부 파일 메타데이터 수 (복원하지 않음, 안내용) */
    public static final String MAIL_ATTACHMENTS = "mailAttachments";

    /** 요약 표시 순서 */
    public static final List<String> ORDER = List.of(PRESETS, TEMPLATES, TEMPLATE_FIELDS, NOVELS, CHAPTERS,
            SB_CHAPTERS, SB_ITEMS, SB_LINKS, SB_RELATIONS, CHARACTER_FIELDS, CHARACTERS, CHARACTER_VALUES,
            WORLD_SETTINGS, WORLD_RELATIONS, PUBLISHERS, CONTRACTS, SETTLEMENTS, MAILS);

    private BackupKeys() {
    }
}
