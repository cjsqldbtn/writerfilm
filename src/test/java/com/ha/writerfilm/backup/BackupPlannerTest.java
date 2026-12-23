package com.ha.writerfilm.backup;

import static com.ha.writerfilm.backup.BackupFixtures.TODAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.common.exception.ApiException;

class BackupPlannerTest {

    // ===================== 머리글·상한 =====================

    @Test
    void rejectsWrongFormatVersionAndMissingData() {
        BackupFile f = BackupFixtures.emptyFile();
        f.setFormat("other-app");
        assertBad(f, "writerfilm 백업 파일이 아닙니다");

        f = BackupFixtures.emptyFile();
        f.setFormatVersion(2);
        assertBad(f, "지원하지 않는 백업 파일 버전");

        f = BackupFixtures.emptyFile();
        f.setFormatVersion(null);
        assertBad(f, "formatVersion");

        f = BackupFixtures.emptyFile();
        f.setData(null);
        assertBad(f, "데이터");

        assertThrows(ApiException.class, () -> BackupPlanner.plan(null, TODAY));
    }

    @Test
    void rejectsTooManyEntities() {
        BackupFile f = BackupFixtures.emptyFile();
        for (int i = 0; i <= BackupLimits.MAX_NOVELS; i++) {
            f.getData().getNovels().add(BackupFixtures.novel((long) i, "작품" + i, i));
        }
        assertBad(f, "작품 수가 너무 많습니다");

        f = BackupFixtures.emptyFile();
        BackupNovel n = BackupFixtures.novel(1L, "작품", 1);
        for (int i = 0; i <= BackupLimits.MAX_CHAPTERS; i++) {
            n.getChapters().add(new BackupChapter());
        }
        f.getData().getNovels().add(n);
        assertBad(f, "회차 수가 너무 많습니다");
    }

    @Test
    void emptyFileIsValid() {
        RestorePlan plan = BackupPlanner.plan(BackupFixtures.emptyFile(), TODAY);
        assertTrue(plan.getNovels().isEmpty());
        assertTrue(plan.getCounts().toMap().isEmpty());
        assertFalse(plan.hasSettings());
    }

    // ===================== 정규화·파일 안 정리 =====================

    @Test
    void fullFileIsNormalizedAndDeduplicated() {
        RestorePlan plan = BackupPlanner.plan(BackupFixtures.fullFile(), TODAY);

        // 설정
        assertTrue(plan.hasSettings());
        assertEquals(300, plan.getWritingSettings().minDailyCount());
        assertFalse(plan.getWritingSettings().countSpaces());
        assertEquals("SERIF", plan.getEditorSettings().getFontFamily());
        assertEquals(new BigDecimal("2.00"), plan.getEditorSettings().getLineHeight());

        // 프리셋·양식
        assertEquals(2, plan.getPresets().size());
        assertEquals("LIGHT", plan.getPresets().get(0).getThemeMode());
        assertEquals("Y", plan.getPresets().get(1).getIsDefault());
        assertEquals(1, plan.getTemplates().size());
        assertEquals(List.of("성격", "종족"),
                plan.getTemplates().get(0).getFields().stream().map(x -> x.getFieldName()).toList());
        assertEquals("인간\n엘프", plan.getTemplates().get(0).getFields().get(1).getOptionsData());

        // 작품 순서: displayOrder 순 (B=1, A=2) → 1부터 다시 매김
        assertEquals(List.of("작품 B", "작품 A"), plan.getNovels().stream().map(BackupNovel::getTitle).toList());
        assertEquals(List.of(1, 2), plan.getNovels().stream().map(BackupNovel::getDisplayOrder).toList());
        BackupNovel a = plan.getNovels().get(1);
        BackupNovel b = plan.getNovels().get(0);
        assertEquals("WRITING", a.getStatus());

        // 회차: 번호순 정렬, null 본문은 빈 원고
        assertEquals(List.of(100L, 101L), a.getChapters().stream().map(BackupChapter::getId).toList());
        assertEquals(List.of(1, 2), a.getChapters().stream().map(BackupChapter::getChapterNo).toList());
        assertEquals("", b.getChapters().get(0).getContent());

        // 스토리보드: 항목 표시 순서 정렬, 끊긴·중복 연결과 중복·자기 관계는 건너뜀
        List<BackupSbItem> items = a.getStoryboardChapters().get(0).getItems();
        assertEquals(List.of(300L, 301L), items.stream().map(BackupSbItem::getId).toList());
        assertEquals(1, items.get(0).getLinks().size());
        assertEquals("SETUP", items.get(0).getLinks().get(0).getLinkRole());
        assertEquals("RELATED", items.get(1).getLinks().get(0).getLinkRole());
        assertEquals(1, a.getStoryboardRelations().size());

        // 캐릭터: 같은 이름 속성 건너뜀, 그 속성 값도 건너뜀, 값 정규화
        assertEquals(List.of(400L, 402L), a.getCharacterFields().stream().map(x -> x.getId()).toList());
        assertEquals(List.of(1, 2), a.getCharacterFields().stream().map(x -> x.getDisplayOrder()).toList());
        BackupCharacter ch = a.getCharacters().get(0);
        assertEquals(new BigDecimal("170.3"), ch.getHeight());
        assertEquals(2, ch.getValues().size());
        assertEquals("2000-01-02", ch.getValues().get(1).getValue());

        // 세계관: 본문 줄바꿈 정리, 같은 (출발, 대상, 유형) 관계 건너뜀
        assertEquals("본문", a.getWorldSettings().get(0).getContent());
        assertEquals(2, a.getWorldRelations().size());

        // 출판사: 같은 이름은 첫 번째로 합침
        assertEquals(List.of(700L, 701L, 702L), plan.getPublishers().stream().map(x -> x.getId()).toList());
        assertEquals(700L, plan.getPublisherAlias().get(703L));
        assertEquals(701L, plan.getPublisherAlias().get(704L));

        // 계약·정산·메일
        assertEquals(List.of(800L, 802L), plan.getContracts().stream().map(x -> x.getId()).toList());
        assertEquals("ACTIVE", plan.getContracts().get(0).getContractStatus());
        assertEquals(new BigDecimal("70.00"), plan.getContracts().get(0).getRoyaltyRate());
        assertEquals(2, plan.getSettlements().size());
        assertEquals("PAID", plan.getSettlements().get(0).getPaymentStatus());
        List<BackupMail> mails = plan.getMails();
        assertEquals(2, mails.size());
        assertEquals("SUBMISSION", mails.get(0).getMailType());
        assertEquals("OUT", mails.get(0).getDirection());
        assertEquals("UNREAD", mails.get(0).getProcessStatus());
        assertNull(mails.get(1).getNovelId());
        assertEquals(1, plan.getMailAttachmentCount());
        assertTrue(plan.getWarnings().stream().anyMatch(w -> w.contains("작품 연결 없이")));

        // 개수
        Tally c = plan.getCounts();
        assertEquals(2, c.get(BackupKeys.PRESETS));
        assertEquals(1, c.get(BackupKeys.TEMPLATES));
        assertEquals(2, c.get(BackupKeys.TEMPLATE_FIELDS));
        assertEquals(2, c.get(BackupKeys.NOVELS));
        assertEquals(3, c.get(BackupKeys.CHAPTERS));
        assertEquals(1, c.get(BackupKeys.SB_CHAPTERS));
        assertEquals(2, c.get(BackupKeys.SB_ITEMS));
        assertEquals(2, c.get(BackupKeys.SB_LINKS));
        assertEquals(1, c.get(BackupKeys.SB_RELATIONS));
        assertEquals(2, c.get(BackupKeys.CHARACTER_FIELDS));
        assertEquals(1, c.get(BackupKeys.CHARACTERS));
        assertEquals(2, c.get(BackupKeys.CHARACTER_VALUES));
        assertEquals(2, c.get(BackupKeys.WORLD_SETTINGS));
        assertEquals(2, c.get(BackupKeys.WORLD_RELATIONS));
        assertEquals(3, c.get(BackupKeys.PUBLISHERS));
        assertEquals(2, c.get(BackupKeys.CONTRACTS));
        assertEquals(2, c.get(BackupKeys.SETTLEMENTS));
        assertEquals(2, c.get(BackupKeys.MAILS));

        Tally s = plan.getSkipped();
        assertEquals(2, s.get(BackupKeys.SB_LINKS));
        assertEquals(2, s.get(BackupKeys.SB_RELATIONS));
        assertEquals(1, s.get(BackupKeys.CHARACTER_FIELDS));
        assertEquals(1, s.get(BackupKeys.CHARACTER_VALUES));
        assertEquals(1, s.get(BackupKeys.WORLD_RELATIONS));
        assertEquals(2, s.get(BackupKeys.PUBLISHERS));
        assertEquals(1, s.get(BackupKeys.CONTRACTS));
        assertEquals(2, s.get(BackupKeys.SETTLEMENTS));
        assertEquals(1, s.get(BackupKeys.MAILS));
    }

    @Test
    void duplicateNamesInFileAreSkipped() {
        BackupFile f = BackupFixtures.emptyFile();
        f.getData().getPreviewPresets().add(BackupFixtures.preset("문피아", false));
        f.getData().getPreviewPresets().add(BackupFixtures.preset(" 문피아", false));
        var t1 = new com.ha.writerfilm.backup.dto.BackupTemplate();
        t1.setTemplateName("기본");
        var t2 = new com.ha.writerfilm.backup.dto.BackupTemplate();
        t2.setTemplateName("기본 ");
        f.getData().getCharacterTemplates().addAll(List.of(t1, t2));
        RestorePlan plan = BackupPlanner.plan(f, TODAY);
        assertEquals(1, plan.getPresets().size());
        assertEquals(1, plan.getSkipped().get(BackupKeys.PRESETS));
        assertEquals(1, plan.getTemplates().size());
        assertEquals(1, plan.getSkipped().get(BackupKeys.TEMPLATES));
    }

    @Test
    void characterFieldsOverLimitAreSkipped() {
        BackupFile f = BackupFixtures.emptyFile();
        BackupNovel n = BackupFixtures.novel(1L, "작품", 1);
        for (int i = 0; i < BackupRules.MAX_FIELDS + 3; i++) {
            n.getCharacterFields().add(BackupFixtures.characterField((long) i, "속성" + i, "TEXT", null, i));
        }
        f.getData().getNovels().add(n);
        RestorePlan plan = BackupPlanner.plan(f, TODAY);
        assertEquals(BackupRules.MAX_FIELDS, plan.getNovels().get(0).getCharacterFields().size());
        assertEquals(3, plan.getSkipped().get(BackupKeys.CHARACTER_FIELDS));
        assertTrue(plan.getWarnings().stream().anyMatch(w -> w.contains("최대 100개")));
    }

    @Test
    void chapterNumbersAreRenumberedKeepingOrder() {
        BackupFile f = BackupFixtures.emptyFile();
        BackupNovel n = BackupFixtures.novel(1L, "작품", 1);
        n.getChapters().add(BackupFixtures.chapter(1L, 5, "다섯", ""));
        n.getChapters().add(BackupFixtures.chapter(2L, 2, "둘", ""));
        n.getChapters().add(BackupFixtures.chapter(3L, 2, "둘-중복", ""));
        BackupChapter noNumber = BackupFixtures.chapter(4L, 1, "번호 없음", "");
        noNumber.setChapterNo(null);
        n.getChapters().add(noNumber);
        f.getData().getNovels().add(n);
        RestorePlan plan = BackupPlanner.plan(f, TODAY);
        List<BackupChapter> chapters = plan.getNovels().get(0).getChapters();
        assertEquals(List.of("둘", "둘-중복", "다섯", "번호 없음"), chapters.stream().map(BackupChapter::getTitle).toList());
        assertEquals(List.of(1, 2, 3, 4), chapters.stream().map(BackupChapter::getChapterNo).toList());
    }

    @Test
    void invalidSettingsBecomeWarningNotError() {
        BackupFile f = BackupFixtures.fullFile();
        f.getData().getSettings().getEditor().setFontSize(99);
        RestorePlan plan = BackupPlanner.plan(f, TODAY);
        assertFalse(plan.hasSettings());
        assertTrue(plan.getWarnings().stream().anyMatch(w -> w.contains("설정은 복원할 수 없습니다")));
        assertEquals(2, plan.getNovels().size());
    }

    // ===================== 검증 실패 (경로 포함 400) =====================

    @Test
    void invalidValuesAreRejectedWithPath() {
        BackupFile f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).setTitle("  ");
        assertBad(f, "작품 1번째: 작품 제목을 입력해 주세요.");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).getChapters().get(0).setTitle("가".repeat(67));
        assertBad(f, "작품 1번째('작품 A') > 회차 2번째: 회차 제목이 너무 깁니다");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).setStatus("DRAFT");
        assertBad(f, "작품 상태는");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).setDeadline(LocalDate.of(2100, 1, 1));
        assertBad(f, "마감일은 오늘로부터");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).getStoryboardRelations().get(0).setRelationType("LOVE");
        assertBad(f, "관계 유형");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).getCharacters().get(0).getValues().get(2).setValue("어제");
        assertBad(f, "캐릭터 1번째('주인공'): '생일' 항목은 날짜");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).getCharacters().get(0).getValues().get(0).setValue("드워프");
        assertBad(f, "선택지에 없는 값");

        f = BackupFixtures.fullFile();
        f.getData().getPreviewPresets().get(0).setViewportWidthPx(10);
        assertBad(f, "미리보기 프리셋 1번째: 화면 가로 폭");

        f = BackupFixtures.fullFile();
        f.getData().getSettlements().get(0).setSettlementMonth("2026-13");
        assertBad(f, "정산 1번째: 정산 월은 YYYY-MM");

        f = BackupFixtures.fullFile();
        f.getData().getContracts().get(0).setRoyaltyRate(new BigDecimal("120"));
        assertBad(f, "계약 1번째: 수익 배분율");

        f = BackupFixtures.fullFile();
        f.getData().getMails().get(0).setMailType("SPAM");
        assertBad(f, "메일 기록 1번째: 메일 구분");

        f = BackupFixtures.fullFile();
        f.getData().getPublishers().get(0).setPublisherName("가".repeat(51));
        assertBad(f, "출판사 1번째: 출판사명이(가) 너무 깁니다");
    }

    @Test
    void duplicateReferenceIdsAndNullElementsAreRejected() {
        BackupFile f = BackupFixtures.fullFile();
        f.getData().getNovels().get(0).getChapters().get(1).setId(101L);
        assertBad(f, "같은 id(101)");

        f = BackupFixtures.fullFile();
        f.getData().getNovels().get(1).setId(10L);
        assertBad(f, "같은 id(10)");

        f = BackupFixtures.fullFile();
        List<BackupNovel> novels = new ArrayList<>(f.getData().getNovels());
        novels.add(null);
        f.getData().setNovels(novels);
        assertBad(f, "빈 항목");
    }

    private static void assertBad(BackupFile f, String messagePart) {
        ApiException e = assertThrows(ApiException.class, () -> BackupPlanner.plan(f, TODAY));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains(messagePart), e.getMessage());
    }
}
