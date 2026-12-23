package com.ha.writerfilm.backup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupPreset;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupSettlement;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupCharacterValue;
import com.ha.writerfilm.backup.dto.BackupData;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupMailFile;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.backup.dto.BackupSbLink;
import com.ha.writerfilm.backup.dto.BackupSbRelation;
import com.ha.writerfilm.backup.dto.BackupSettings;
import com.ha.writerfilm.backup.dto.BackupTemplate;
import com.ha.writerfilm.backup.dto.BackupTemplateField;
import com.ha.writerfilm.backup.dto.BackupWorldRelation;
import com.ha.writerfilm.backup.dto.BackupWorldSetting;
import com.ha.writerfilm.character.CharacterFieldOptions;

import lombok.Builder;

/**
 * 회원 범위로 읽은 평평한 행 목록을 백업 파일의 트리 구조로 묶는다 (DB 없이 동작하는 순수 로직).
 * 부모가 목록에 없는 행(삭제된 작품의 하위 데이터 등)은 버린다.
 */
public final class BackupAssembler {

    private BackupAssembler() {
    }

    /** 조회 결과 묶음 */
    @Builder
    public record Rows(
            BackupSettings settings,
            List<BackupPreset> presets,
            List<BackupTemplate> templates,
            List<BackupTemplateField> templateFields,
            List<BackupNovel> novels,
            List<BackupChapter> chapters,
            List<BackupSbChapter> sbChapters,
            List<BackupSbItem> sbItems,
            List<BackupSbLink> sbLinks,
            List<BackupSbRelation> sbRelations,
            List<BackupCharacterField> characterFields,
            List<BackupCharacter> characters,
            List<BackupCharacterValue> characterValues,
            List<BackupWorldSetting> worldSettings,
            List<BackupWorldRelation> worldRelations,
            List<BackupPublisher> publishers,
            List<BackupContract> contracts,
            List<BackupSettlement> settlements,
            List<BackupMail> mails,
            List<BackupMailFile> mailFiles) {
    }

    public static BackupFile assemble(Rows rows, String exportedAt) {
        BackupData data = new BackupData();
        data.setSettings(rows.settings());
        data.setPreviewPresets(copy(rows.presets()));

        Map<Long, BackupTemplate> templates = index(rows.templates(), BackupTemplate::getId);
        for (BackupTemplateField f : nonNull(rows.templateFields())) {
            BackupTemplate t = templates.get(f.getTemplateId());
            if (t != null) {
                f.setOptions(new ArrayList<>(CharacterFieldOptions.parse(f.getOptionsData())));
                t.getFields().add(f);
            }
        }
        data.setCharacterTemplates(copy(rows.templates()));

        Map<Long, BackupNovel> novels = index(rows.novels(), BackupNovel::getId);
        for (BackupChapter c : nonNull(rows.chapters())) {
            BackupNovel n = novels.get(c.getNovelId());
            if (n != null) {
                n.getChapters().add(c);
            }
        }
        Map<Long, BackupSbChapter> sbChapters = new HashMap<>();
        for (BackupSbChapter c : nonNull(rows.sbChapters())) {
            BackupNovel n = novels.get(c.getNovelId());
            if (n != null) {
                n.getStoryboardChapters().add(c);
                sbChapters.put(c.getId(), c);
            }
        }
        Map<Long, BackupSbItem> items = new HashMap<>();
        for (BackupSbItem i : nonNull(rows.sbItems())) {
            BackupSbChapter c = sbChapters.get(i.getStoryboardChapterId());
            if (c != null) {
                c.getItems().add(i);
                items.put(i.getId(), i);
            }
        }
        for (BackupSbLink l : nonNull(rows.sbLinks())) {
            BackupSbItem i = items.get(l.getItemId());
            if (i != null) {
                i.getLinks().add(l);
            }
        }
        for (BackupSbRelation r : nonNull(rows.sbRelations())) {
            BackupNovel n = novels.get(r.getNovelId());
            if (n != null) {
                n.getStoryboardRelations().add(r);
            }
        }
        for (BackupCharacterField f : nonNull(rows.characterFields())) {
            BackupNovel n = novels.get(f.getNovelId());
            if (n != null) {
                f.setOptions(new ArrayList<>(CharacterFieldOptions.parse(f.getOptionsData())));
                n.getCharacterFields().add(f);
            }
        }
        Map<Long, BackupCharacter> characters = new HashMap<>();
        for (BackupCharacter c : nonNull(rows.characters())) {
            BackupNovel n = novels.get(c.getNovelId());
            if (n != null) {
                n.getCharacters().add(c);
                characters.put(c.getId(), c);
            }
        }
        for (BackupCharacterValue v : nonNull(rows.characterValues())) {
            BackupCharacter c = characters.get(v.getCharacterId());
            if (c != null) {
                c.getValues().add(v);
            }
        }
        for (BackupWorldSetting s : nonNull(rows.worldSettings())) {
            BackupNovel n = novels.get(s.getNovelId());
            if (n != null) {
                n.getWorldSettings().add(s);
            }
        }
        for (BackupWorldRelation r : nonNull(rows.worldRelations())) {
            BackupNovel n = novels.get(r.getNovelId());
            if (n != null) {
                n.getWorldRelations().add(r);
            }
        }
        data.setNovels(copy(rows.novels()));

        data.setPublishers(copy(rows.publishers()));
        data.setContracts(copy(rows.contracts()));
        data.setSettlements(copy(rows.settlements()));
        Map<Long, BackupMail> mails = index(rows.mails(), BackupMail::getId);
        for (BackupMailFile f : nonNull(rows.mailFiles())) {
            BackupMail m = mails.get(f.getMailId());
            if (m != null) {
                m.getAttachments().add(f);
            }
        }
        data.setMails(copy(rows.mails()));

        BackupFile file = new BackupFile();
        file.setFormat(BackupFormat.FORMAT);
        file.setFormatVersion(BackupFormat.VERSION);
        file.setApp(BackupFormat.APP);
        file.setExportedAt(exportedAt);
        file.setNote(BackupFormat.NOTE);
        file.setExcluded(new ArrayList<>(BackupFormat.NOT_INCLUDED));
        file.setData(data);
        return file;
    }

    private static <T> Map<Long, T> index(List<T> rows, Function<T, Long> id) {
        Map<Long, T> map = new HashMap<>();
        for (T row : nonNull(rows)) {
            map.put(id.apply(row), row);
        }
        return map;
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static <T> List<T> copy(List<T> list) {
        return new ArrayList<>(nonNull(list));
    }
}
