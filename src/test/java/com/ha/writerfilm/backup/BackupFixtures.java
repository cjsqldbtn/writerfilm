package com.ha.writerfilm.backup;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupCharacterValue;
import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupData;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupMailFile;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPreset;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupSbChapter;
import com.ha.writerfilm.backup.dto.BackupSbItem;
import com.ha.writerfilm.backup.dto.BackupSbLink;
import com.ha.writerfilm.backup.dto.BackupSbRelation;
import com.ha.writerfilm.backup.dto.BackupSettings;
import com.ha.writerfilm.backup.dto.BackupSettlement;
import com.ha.writerfilm.backup.dto.BackupTemplate;
import com.ha.writerfilm.backup.dto.BackupTemplateField;
import com.ha.writerfilm.backup.dto.BackupWorldRelation;
import com.ha.writerfilm.backup.dto.BackupWorldSetting;
import com.ha.writerfilm.backup.dto.BackupWritingSettings;
import com.ha.writerfilm.member.editor.EditorSettings;

/** 테스트용 백업 파일 */
final class BackupFixtures {
    static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private BackupFixtures() {
    }

    static BackupFile emptyFile() {
        BackupFile f = new BackupFile();
        f.setFormat(BackupFormat.FORMAT);
        f.setFormatVersion(BackupFormat.VERSION);
        f.setApp(BackupFormat.APP);
        f.setExportedAt("2026-12-22T10:00:00+09:00");
        f.setData(new BackupData());
        return f;
    }

    /**
     * 작품 2개(목록 순서 B=1, A=2), 프리셋 2, 양식 1, 출판사 5행(이름 중복 2행 포함), 계약·정산·메일이 있는 파일.
     */
    static BackupFile fullFile() {
        BackupFile f = emptyFile();
        BackupData d = f.getData();

        BackupSettings s = new BackupSettings();
        BackupWritingSettings w = new BackupWritingSettings();
        w.setMinDailyCount(300);
        w.setCountSpaces(false);
        w.setIncludeDeadlineDay(true);
        w.setExcludeWeekends(true);
        s.setWriting(w);
        s.setEditor(new EditorSettings("serif", 18, new BigDecimal("2.0"), 900, 3000));
        d.setSettings(s);

        d.getPreviewPresets().add(preset("카카오페이지", false));
        d.getPreviewPresets().add(preset("리디", true));

        BackupTemplate t = new BackupTemplate();
        t.setId(900L);
        t.setTemplateName("판타지 기본");
        t.getFields().add(templateField("종족", "SELECT", List.of("인간", "엘프"), 2));
        t.getFields().add(templateField("성격", "TEXTAREA", null, 1));
        d.getCharacterTemplates().add(t);

        BackupNovel a = novel(10L, "작품 A", 2);
        a.getChapters().add(chapter(101L, 2, "둘째 화", "<p>둘 째</p>"));
        a.getChapters().add(chapter(100L, 1, "첫 화", "<p>가 나</p><p>다</p>"));
        BackupSbChapter sc = new BackupSbChapter();
        sc.setId(200L);
        sc.setChapterOrder(1);
        sc.setTitle("1부");
        BackupSbItem i1 = item(300L, "EVENT", "사건", 1);
        i1.getLinks().add(link(100L, "SETUP"));
        i1.getLinks().add(link(100L, "CLUE")); // 같은 회차 중복 → 건너뜀
        i1.getLinks().add(link(999L, null)); // 없는 회차 → 건너뜀
        BackupSbItem i2 = item(301L, "PAYOFF", "회수", 2);
        i2.getLinks().add(link(101L, null));
        sc.getItems().add(i2);
        sc.getItems().add(i1);
        a.getStoryboardChapters().add(sc);
        a.getStoryboardRelations().add(relation(300L, 301L, "PAYOFF"));
        a.getStoryboardRelations().add(relation(301L, 300L, "CLUE")); // 같은 쌍 → 건너뜀
        a.getStoryboardRelations().add(relation(300L, 300L, "CLUE")); // 자기 자신 → 건너뜀

        BackupCharacterField race = characterField(400L, "종족", "SELECT", List.of("인간", "엘프"), 1);
        race.setSourceTemplateId(900L);
        a.getCharacterFields().add(race);
        a.getCharacterFields().add(characterField(401L, " 종족 ", "TEXT", null, 2)); // 같은 이름 → 건너뜀
        a.getCharacterFields().add(characterField(402L, "생일", "DATE", null, 3));
        BackupCharacter ch = new BackupCharacter();
        ch.setId(500L);
        ch.setName("주인공");
        ch.setAge(17);
        ch.setHeight(new BigDecimal("170.25"));
        ch.setDisplayOrder(1);
        ch.getValues().add(value(400L, "엘프"));
        ch.getValues().add(value(401L, "무시")); // 건너뛴 속성 → 건너뜀
        ch.getValues().add(value(402L, " 2000-01-02 "));
        a.getCharacters().add(ch);

        BackupWorldSetting ws1 = world(600L, "지역", "왕국");
        BackupWorldSetting ws2 = world(601L, "세력", "기사단");
        a.getWorldSettings().add(ws1);
        a.getWorldSettings().add(ws2);
        a.getWorldRelations().add(worldRelation(600L, 601L, "소속"));
        a.getWorldRelations().add(worldRelation(600L, 601L, " 소속 ")); // 같은 (출발, 대상, 유형) → 건너뜀
        a.getWorldRelations().add(worldRelation(600L, 601L, "적대"));

        BackupNovel b = novel(11L, "작품 B", 1);
        b.getChapters().add(chapter(110L, 1, "프롤로그", null));

        d.getNovels().add(a);
        d.getNovels().add(b);

        d.getPublishers().add(publisher(700L, "문피아"));
        d.getPublishers().add(publisher(701L, "Ridibooks"));
        d.getPublishers().add(publisher(702L, "리디"));
        d.getPublishers().add(publisher(703L, " 문피아 ")); // 700과 같은 이름 → 700으로 합침
        d.getPublishers().add(publisher(704L, "RIDIBOOKS")); // 701과 대소문자만 다름 → 701로 합침

        d.getContracts().add(contract(800L, 10L, 703L)); // 합쳐진 출판사 703 → 700
        d.getContracts().add(contract(801L, 99L, 700L)); // 없는 작품 → 건너뜀
        d.getContracts().add(contract(802L, 11L, 702L));

        d.getSettlements().add(settlement(800L, "2026-11"));
        d.getSettlements().add(settlement(800L, "2026-11")); // 같은 계약·같은 월 → 건너뜀
        d.getSettlements().add(settlement(801L, "2026-11")); // 건너뛴 계약 → 건너뜀
        d.getSettlements().add(settlement(802L, "2026-10"));

        BackupMail m1 = mail(700L, 10L, "투고합니다");
        m1.getAttachments().add(new BackupMailFile());
        d.getMails().add(m1);
        d.getMails().add(mail(703L, 77L, "삭제된 작품 관련")); // 없는 작품 → 작품 연결 없이
        d.getMails().add(mail(799L, null, "모르는 출판사")); // 없는 출판사 → 건너뜀
        return f;
    }

    static BackupPreset preset(String name, boolean isDefault) {
        BackupPreset p = new BackupPreset();
        p.setPlatformName(name);
        p.setViewportWidthPx(375);
        p.setFontFamily("Pretendard");
        p.setFontSizePx(new BigDecimal("16"));
        p.setLineHeight(new BigDecimal("1.8"));
        p.setParagraphGapPx(16);
        p.setIndentPx(0);
        p.setPaddingXPx(20);
        p.setThemeMode("light");
        p.setDefaultPreset(isDefault);
        return p;
    }

    static BackupTemplateField templateField(String name, String type, List<String> options, int order) {
        BackupTemplateField f = new BackupTemplateField();
        f.setFieldName(name);
        f.setFieldType(type);
        f.setOptions(options == null ? new ArrayList<>() : new ArrayList<>(options));
        f.setDisplayOrder(order);
        return f;
    }

    static BackupNovel novel(Long id, String title, int order) {
        BackupNovel n = new BackupNovel();
        n.setId(id);
        n.setTitle(title);
        n.setTargetWordCount(100_000L);
        n.setStatus("writing");
        n.setDisplayOrder(order);
        return n;
    }

    static BackupChapter chapter(Long id, int no, String title, String content) {
        BackupChapter c = new BackupChapter();
        c.setId(id);
        c.setChapterNo(no);
        c.setTitle(title);
        c.setContent(content);
        c.setWordCount(12345);
        return c;
    }

    static BackupSbItem item(Long id, String type, String title, int order) {
        BackupSbItem i = new BackupSbItem();
        i.setId(id);
        i.setItemType(type);
        i.setTitle(title);
        i.setDisplayOrder(order);
        return i;
    }

    static BackupSbLink link(Long chapterId, String role) {
        BackupSbLink l = new BackupSbLink();
        l.setChapterId(chapterId);
        l.setLinkRole(role);
        return l;
    }

    static BackupSbRelation relation(Long source, Long target, String type) {
        BackupSbRelation r = new BackupSbRelation();
        r.setSourceItemId(source);
        r.setTargetItemId(target);
        r.setRelationType(type);
        return r;
    }

    static BackupCharacterField characterField(Long id, String name, String type, List<String> options, int order) {
        BackupCharacterField f = new BackupCharacterField();
        f.setId(id);
        f.setFieldName(name);
        f.setFieldType(type);
        f.setOptions(options == null ? new ArrayList<>() : new ArrayList<>(options));
        f.setDisplayOrder(order);
        return f;
    }

    static BackupCharacterValue value(Long fieldId, String value) {
        BackupCharacterValue v = new BackupCharacterValue();
        v.setFieldId(fieldId);
        v.setValue(value);
        return v;
    }

    static BackupWorldSetting world(Long id, String category, String title) {
        BackupWorldSetting s = new BackupWorldSetting();
        s.setId(id);
        s.setCategory(category);
        s.setTitle(title);
        s.setContent("본문\r\n");
        return s;
    }

    static BackupWorldRelation worldRelation(Long source, Long target, String type) {
        BackupWorldRelation r = new BackupWorldRelation();
        r.setSourceSettingId(source);
        r.setTargetSettingId(target);
        r.setRelationType(type);
        return r;
    }

    static BackupPublisher publisher(Long id, String name) {
        BackupPublisher p = new BackupPublisher();
        p.setId(id);
        p.setPublisherName(name);
        return p;
    }

    static BackupContract contract(Long id, Long novelId, Long publisherId) {
        BackupContract c = new BackupContract();
        c.setId(id);
        c.setNovelId(novelId);
        c.setPublisherId(publisherId);
        c.setRoyaltyRate(new BigDecimal("70"));
        c.setContractDate(LocalDate.of(2026, 1, 5));
        return c;
    }

    static BackupSettlement settlement(Long contractId, String month) {
        BackupSettlement s = new BackupSettlement();
        s.setContractId(contractId);
        s.setSettlementMonth(month);
        s.setGrossAmount(new BigDecimal("1000000"));
        s.setDeductionAmount(new BigDecimal("300000"));
        s.setNetAmount(new BigDecimal("700000"));
        s.setPaymentStatus("paid");
        return s;
    }

    static BackupMail mail(Long publisherId, Long novelId, String subject) {
        BackupMail m = new BackupMail();
        m.setPublisherId(publisherId);
        m.setNovelId(novelId);
        m.setSubject(subject);
        m.setMailType("submission");
        m.setDirection("out");
        return m;
    }
}
