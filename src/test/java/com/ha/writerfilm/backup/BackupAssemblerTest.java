package com.ha.writerfilm.backup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupCharacterValue;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupMailFile;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.backup.dto.BackupSbLink;
import com.ha.writerfilm.backup.dto.BackupTemplate;
import com.ha.writerfilm.backup.dto.BackupTemplateField;

/** 평평한 조회 결과를 트리로 묶는 규칙, 파일명, ID 매핑 */
class BackupAssemblerTest {

    @Test
    void groupsRowsUnderParentsAndDropsOrphans() {
        BackupNovel novel = BackupFixtures.novel(1L, "작품", 1);
        BackupChapter c1 = BackupFixtures.chapter(10L, 1, "1화", "<p>a</p>");
        c1.setNovelId(1L);
        BackupChapter orphan = BackupFixtures.chapter(11L, 1, "삭제된 작품 회차", "");
        orphan.setNovelId(99L);

        BackupSbChapter sc = new BackupSbChapter();
        sc.setId(20L);
        sc.setNovelId(1L);
        BackupSbItem item = BackupFixtures.item(30L, "EVENT", "사건", 1);
        item.setStoryboardChapterId(20L);
        BackupSbLink link = BackupFixtures.link(10L, "SETUP");
        link.setItemId(30L);

        BackupCharacterField field = BackupFixtures.characterField(40L, "종족", "SELECT", null, 1);
        field.setNovelId(1L);
        field.setOptionsData("인간\n엘프\n");
        BackupCharacter ch = new BackupCharacter();
        ch.setId(50L);
        ch.setNovelId(1L);
        ch.setName("주인공");
        BackupCharacterValue value = BackupFixtures.value(40L, "인간");
        value.setCharacterId(50L);

        BackupTemplate t = new BackupTemplate();
        t.setId(60L);
        t.setTemplateName("양식");
        BackupTemplateField tf = BackupFixtures.templateField("성격", "TEXT", null, 1);
        tf.setTemplateId(60L);

        BackupMail mail = BackupFixtures.mail(70L, null, "제목");
        mail.setId(80L);
        BackupMailFile file = new BackupMailFile();
        file.setMailId(80L);
        file.setOriginalFileName("계약서.pdf");

        BackupFile result = BackupAssembler.assemble(BackupAssembler.Rows.builder()
                .novels(List.of(novel))
                .chapters(List.of(c1, orphan))
                .sbChapters(List.of(sc))
                .sbItems(List.of(item))
                .sbLinks(List.of(link))
                .characterFields(List.of(field))
                .characters(List.of(ch))
                .characterValues(List.of(value))
                .templates(List.of(t))
                .templateFields(List.of(tf))
                .mails(List.of(mail))
                .mailFiles(List.of(file))
                .build(), "2026-12-22T10:00:00+09:00");

        assertEquals(BackupFormat.FORMAT, result.getFormat());
        assertEquals(BackupFormat.VERSION, result.getFormatVersion());
        assertEquals(BackupFormat.NOT_INCLUDED, result.getExcluded());
        assertTrue(result.getNote().contains("첨부 파일 본문은 포함되지 않습니다"));
        BackupNovel n = result.getData().getNovels().get(0);
        assertEquals(1, n.getChapters().size());
        assertEquals(1, n.getStoryboardChapters().get(0).getItems().get(0).getLinks().size());
        assertEquals(List.of("인간", "엘프"), n.getCharacterFields().get(0).getOptions());
        assertEquals("인간", n.getCharacters().get(0).getValues().get(0).getValue());
        assertEquals(1, result.getData().getCharacterTemplates().get(0).getFields().size());
        assertEquals("계약서.pdf", result.getData().getMails().get(0).getAttachments().get(0).getOriginalFileName());
        assertTrue(result.getData().getPublishers().isEmpty());
        assertNull(result.getData().getSettings());
    }

    @Test
    void fileNameAndContentDisposition() {
        String name = BackupFileNames.fileName(LocalDateTime.of(2026, 12, 22, 9, 5));
        assertEquals("writerfilm-backup-20261222-0905.json", name);
        String header = BackupFileNames.contentDisposition(name);
        assertTrue(header.startsWith("attachment;"), header);
        assertTrue(header.contains("writerfilm-backup-20261222-0905.json"), header);
    }

    @Test
    void idMapIgnoresNullAndUnknownIds() {
        IdMap map = new IdMap();
        map.put(1L, 101L);
        map.put(null, 999L);
        assertEquals(101L, map.get(1L));
        assertNull(map.get(2L));
        assertNull(map.get(null));
        assertTrue(map.contains(1L));
        assertFalse(map.contains(null));
        assertEquals(1, map.size());
    }
}
