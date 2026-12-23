package com.ha.writerfilm.backup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPreviewResult;
import com.ha.writerfilm.backup.dto.BackupRestoreResult;
import com.ha.writerfilm.backup.dto.BackupWritingSettings;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.member.editor.EditorSettings;
import com.ha.writerfilm.member.editor.EditorSettingsService;
import com.ha.writerfilm.member.settings.MemberSettings;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.preset.PresetRow;

/** DB 없이 기록용 매퍼(동적 프록시)로 복원 순서, ID 재매핑, 이름 충돌 처리, 설정 복원을 검증한다. */
class BackupServiceImplTest {
    private static final long MEMBER = 1L;
    private static final long EXISTING_PUBLISHER = 55L;

    /** 매퍼 메서드 이름 → 호출 인자 목록 */
    private final Map<String, List<Object[]>> calls = new HashMap<>();
    private long seq = 5000;
    private boolean memberExists = true;
    private List<String> presetKeys = new ArrayList<>();
    private List<String> templateKeys = new ArrayList<>();
    private List<PublisherKeyRow> publishers = new ArrayList<>();
    private int topOrder = -3;

    private MemberSettings memberSettings = new MemberSettings(100, true, true, false);
    private final List<MemberSettings> settingsUpdates = new ArrayList<>();
    private final List<EditorSettings> editorUpdates = new ArrayList<>();

    private BackupServiceImpl service;

    @BeforeEach
    void setUp() {
        BackupRestoreMapper restoreMapper = (BackupRestoreMapper) Proxy.newProxyInstance(
                BackupRestoreMapper.class.getClassLoader(), new Class<?>[] { BackupRestoreMapper.class },
                (p, m, args) -> {
                    calls.computeIfAbsent(m.getName(), k -> new ArrayList<>()).add(args);
                    return switch (m.getName()) {
                        case "lockMember" -> memberExists ? MEMBER : null;
                        case "nextId" -> {
                            BackupSequence.valueOf((String) args[0]); // enum 이름만 넘어와야 한다
                            yield ++seq;
                        }
                        case "findTopNovelOrder" -> topOrder;
                        case "findPresetNameKeys" -> presetKeys;
                        case "findTemplateNameKeys" -> templateKeys;
                        case "findPublisherKeys" -> publishers;
                        default -> {
                            if (m.getName().startsWith("insert")) {
                                yield 1;
                            }
                            throw new UnsupportedOperationException(m.getName());
                        }
                    };
                });
        BackupExportMapper exportMapper = (BackupExportMapper) Proxy.newProxyInstance(
                BackupExportMapper.class.getClassLoader(), new Class<?>[] { BackupExportMapper.class },
                (p, m, args) -> switch (m.getName()) {
                    case "findWritingSettings" -> {
                        if (!memberExists) {
                            yield null;
                        }
                        BackupWritingSettings w = new BackupWritingSettings();
                        w.setMinDailyCount(100);
                        w.setCountSpaces(true);
                        w.setIncludeDeadlineDay(true);
                        w.setExcludeWeekends(false);
                        yield w;
                    }
                    case "findNovels" -> List.of(BackupFixtures.novel(1L, "내 작품", 1));
                    case "findChapters" -> {
                        BackupChapter c = BackupFixtures.chapter(10L, 1, "1화", "<p>본문</p>");
                        c.setNovelId(1L);
                        yield List.of(c);
                    }
                    default -> List.of();
                });
        MemberSettingsService settingsService = new MemberSettingsService() {
            @Override
            public MemberSettings get(Long memberId) {
                return memberSettings;
            }

            @Override
            public MemberSettings getForWrite(Long memberId) {
                return memberSettings;
            }

            @Override
            public MemberSettings update(Long memberId, MemberSettings settings) {
                settingsUpdates.add(settings);
                memberSettings = settings;
                return settings;
            }
        };
        EditorSettingsService editorService = new EditorSettingsService() {
            @Override
            public EditorSettings get(Long memberId) {
                return EditorSettings.defaults();
            }

            @Override
            public EditorSettings update(Long memberId, EditorSettings request) {
                editorUpdates.add(request);
                return request;
            }
        };
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T01:05:30Z"), ZoneId.of("Asia/Seoul"));
        service = new BackupServiceImpl(exportMapper, restoreMapper, settingsService, editorService, clock);
    }

    private List<Object[]> calls(String method) {
        return calls.getOrDefault(method, List.of());
    }

    // ===================== 내보내기 =====================

    @Test
    void exportAssemblesMemberData() {
        BackupFile file = service.export(MEMBER);
        assertEquals(BackupFormat.FORMAT, file.getFormat());
        assertEquals("2026-12-22T10:05:30+09:00", file.getExportedAt());
        assertEquals("SERIF", file.getData().getSettings().getEditor().getFontFamily());
        assertEquals(1, file.getData().getNovels().get(0).getChapters().size());
        assertEquals("writerfilm-backup-20261222-1005.json", service.exportFileName());
        // 내보낸 파일은 그대로 다시 검증을 통과해야 한다
        assertEquals(1, BackupPlanner.plan(file, BackupFixtures.TODAY).getNovels().size());
    }

    @Test
    void exportOfUnknownMemberIs404() {
        memberExists = false;
        ApiException e = assertThrows(ApiException.class, () -> service.export(MEMBER));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }

    // ===================== 미리보기 =====================

    @Test
    void previewReportsCountsAndConflictsWithoutWriting() {
        presetKeys = new ArrayList<>(List.of("리디"));
        templateKeys = new ArrayList<>(List.of("판타지 기본"));
        publishers = new ArrayList<>(List.of(existingPublisher()));

        BackupPreviewResult r = service.preview(MEMBER, BackupFixtures.fullFile());

        assertEquals(1, r.getFormatVersion());
        assertTrue(r.isSettingsIncluded());
        assertEquals(2, r.getCounts().get(BackupKeys.NOVELS));
        assertEquals(3, r.getCounts().get(BackupKeys.CHAPTERS));
        assertEquals(List.of("리디"), r.getPresetConflicts());
        assertEquals(List.of("판타지 기본"), r.getTemplateConflicts());
        assertEquals(List.of("문피아"), r.getPublisherMerges());
        assertEquals(0, r.getPresetOverflow());
        assertEquals(BackupFormat.NOT_INCLUDED, r.getNotIncluded());
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("첨부 파일 1개")));
        assertTrue(calls.keySet().stream().noneMatch(k -> k.startsWith("insert") || k.equals("lockMember")));
    }

    @Test
    void previewReportsPresetOverflow() {
        presetKeys = new ArrayList<>();
        for (int i = 0; i < 29; i++) {
            presetKeys.add("기존" + i);
        }
        BackupPreviewResult r = service.preview(MEMBER, BackupFixtures.fullFile());
        assertEquals(1, r.getPresetOverflow());
    }

    // ===================== 복원 =====================

    @Test
    void restoreRemapsEveryReferenceAndPutsNovelsOnTop() {
        presetKeys = new ArrayList<>(List.of("리디"));
        publishers = new ArrayList<>(List.of(existingPublisher()));

        BackupRestoreResult r = service.restore(MEMBER, BackupFixtures.fullFile(), false);

        assertEquals(1, calls("lockMember").size());
        assertTrue(settingsUpdates.isEmpty());
        assertTrue(editorUpdates.isEmpty());
        assertFalse(r.isSettingsRestored());

        // 작품: 파일 순서(B, A) 유지, 기존 맨 위(-3)보다 위
        List<Object[]> novels = calls("insertNovel");
        assertEquals(2, novels.size());
        assertEquals("작품 B", ((BackupNovel) novels.get(0)[2]).getTitle());
        assertEquals(-5, novels.get(0)[3]);
        assertEquals("작품 A", ((BackupNovel) novels.get(1)[2]).getTitle());
        assertEquals(-4, novels.get(1)[3]);
        Long novelB = (Long) novels.get(0)[0];
        Long novelA = (Long) novels.get(1)[0];
        assertEquals(List.of(novelB, novelA), r.getNovelIds());

        // 회차: 새 작품 ID, 현재 기준(공백 포함)으로 글자 수 다시 셈 ("가 나" + "다" = 4, 파일 값 12345는 무시)
        Map<Long, Long> chapterNewIds = new HashMap<>();
        for (Object[] c : calls("insertChapter")) {
            chapterNewIds.put(((BackupChapter) c[2]).getId(), (Long) c[0]);
        }
        Object[] first = calls("insertChapter").stream().filter(c -> ((BackupChapter) c[2]).getId() == 100L)
                .findFirst().orElseThrow();
        assertEquals(novelA, first[1]);
        assertEquals(4, first[3]);

        // 스토리보드: 항목-회차 연결은 새 회차 ID로
        Map<Long, Long> itemNewIds = new HashMap<>();
        for (Object[] i : calls("insertSbItem")) {
            itemNewIds.put(((com.ha.writerfilm.backup.dto.BackupSbItem) i[2]).getId(), (Long) i[0]);
        }
        List<Object[]> links = calls("insertSbLink");
        assertEquals(2, links.size());
        assertEquals(itemNewIds.get(300L), links.get(0)[0]);
        assertEquals(chapterNewIds.get(100L), links.get(0)[1]);
        assertEquals("SETUP", links.get(0)[2]);
        List<Object[]> relations = calls("insertSbRelation");
        assertEquals(1, relations.size());
        assertEquals(itemNewIds.get(300L), relations.get(0)[0]);
        assertEquals(itemNewIds.get(301L), relations.get(0)[1]);

        // 캐릭터: 값은 새 속성 ID로, 출처 양식은 새 양식 ID로
        Long templateId = (Long) calls("insertTemplate").get(0)[0];
        Map<Long, Long> fieldNewIds = new HashMap<>();
        for (Object[] f : calls("insertCharacterField")) {
            BackupCharacterField field = (BackupCharacterField) f[2];
            fieldNewIds.put(field.getId(), (Long) f[0]);
            if (field.getId() == 400L) {
                assertEquals(templateId, f[4]);
            } else {
                assertNull(f[4]);
            }
        }
        Long characterId = (Long) calls("insertCharacter").get(0)[0];
        List<Object[]> values = calls("insertCharacterValue");
        assertEquals(2, values.size());
        assertEquals(characterId, values.get(0)[0]);
        assertEquals(fieldNewIds.get(400L), values.get(0)[1]);
        assertEquals("엘프", values.get(0)[2]);

        // 세계관 관계는 새 설정 ID로
        List<Object[]> settings = calls("insertWorldSetting");
        List<Object[]> worldRelations = calls("insertWorldRelation");
        assertEquals(2, worldRelations.size());
        assertEquals(settings.get(0)[0], worldRelations.get(0)[0]);
        assertEquals(settings.get(1)[0], worldRelations.get(0)[1]);

        // 출판사: '문피아'는 기존 출판사(55)에 합치고 나머지 둘만 새로 만든다
        List<Object[]> newPublishers = calls("insertPublisher");
        assertEquals(2, newPublishers.size());
        assertEquals(1, r.getMergedPublishers());
        Long ridi = newPublishers.stream()
                .filter(x -> "리디".equals(((com.ha.writerfilm.backup.dto.BackupPublisher) x[2]).getPublisherName()))
                .map(x -> (Long) x[0]).findFirst().orElseThrow();

        // 계약: 합쳐진 출판사(703 → 700 → 기존 55), 새 작품 ID
        List<Object[]> contracts = calls("insertContract");
        assertEquals(2, contracts.size());
        assertEquals(novelA, contracts.get(0)[1]);
        assertEquals(EXISTING_PUBLISHER, contracts.get(0)[2]);
        assertEquals(novelB, contracts.get(1)[1]);
        assertEquals(ridi, contracts.get(1)[2]);

        // 정산: 새 계약 ID
        List<Object[]> settlements = calls("insertSettlement");
        assertEquals(2, settlements.size());
        assertEquals(contracts.get(0)[0], settlements.get(0)[0]);
        assertEquals(contracts.get(1)[0], settlements.get(1)[0]);

        // 메일: 출판사 재매핑, 없는 작품은 NULL
        List<Object[]> mails = calls("insertMail");
        assertEquals(2, mails.size());
        assertEquals(EXISTING_PUBLISHER, mails.get(0)[0]);
        assertEquals(novelA, mails.get(0)[1]);
        assertEquals(EXISTING_PUBLISHER, mails.get(1)[0]);
        assertNull(mails.get(1)[1]);

        // 프리셋: 같은 이름(리디)은 건너뛰고, 기존 프리셋이 있으므로 기본 지정 없음
        List<Object[]> presets = calls("insertPreset");
        assertEquals(1, presets.size());
        assertEquals("카카오페이지", ((PresetRow) presets.get(0)[1]).getPlatformName());
        assertEquals("N", ((PresetRow) presets.get(0)[1]).getIsDefault());

        // 요약
        Map<String, Integer> created = r.getCreated();
        assertEquals(2, created.get(BackupKeys.NOVELS));
        assertEquals(3, created.get(BackupKeys.CHAPTERS));
        assertEquals(2, created.get(BackupKeys.SB_ITEMS));
        assertEquals(2, created.get(BackupKeys.SB_LINKS));
        assertEquals(1, created.get(BackupKeys.SB_RELATIONS));
        assertEquals(2, created.get(BackupKeys.CHARACTER_FIELDS));
        assertEquals(2, created.get(BackupKeys.CHARACTER_VALUES));
        assertEquals(2, created.get(BackupKeys.WORLD_RELATIONS));
        assertEquals(2, created.get(BackupKeys.PUBLISHERS));
        assertEquals(2, created.get(BackupKeys.CONTRACTS));
        assertEquals(2, created.get(BackupKeys.SETTLEMENTS));
        assertEquals(2, created.get(BackupKeys.MAILS));
        assertEquals(1, created.get(BackupKeys.PRESETS));
        assertEquals(1, created.get(BackupKeys.TEMPLATES));
        assertEquals(2, created.get(BackupKeys.TEMPLATE_FIELDS));
        Map<String, Integer> skipped = r.getSkipped();
        assertEquals(1, skipped.get(BackupKeys.PRESETS));
        assertEquals(2, skipped.get(BackupKeys.SB_LINKS));
        assertEquals(1, skipped.get(BackupKeys.CONTRACTS));
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("첨부 파일")));
    }

    @Test
    void restoreSettingsWhenRequestedAndRecountWithRestoredBasis() {
        BackupRestoreResult r = service.restore(MEMBER, BackupFixtures.fullFile(), true);

        assertTrue(r.isSettingsRestored());
        assertEquals(1, settingsUpdates.size());
        assertEquals(300, settingsUpdates.get(0).minDailyCount());
        assertEquals(1, editorUpdates.size());
        assertEquals("SERIF", editorUpdates.get(0).getFontFamily());
        // 복원한 설정은 공백 제외 → "가나다" = 3
        Object[] first = calls("insertChapter").stream().filter(c -> ((BackupChapter) c[2]).getId() == 100L)
                .findFirst().orElseThrow();
        assertEquals(3, first[3]);
    }

    @Test
    void firstPresetsOfMemberGetDefaultFromFile() {
        service.restore(MEMBER, BackupFixtures.fullFile(), false);
        List<Object[]> presets = calls("insertPreset");
        assertEquals(2, presets.size());
        assertEquals("N", ((PresetRow) presets.get(0)[1]).getIsDefault());
        assertEquals("Y", ((PresetRow) presets.get(1)[1]).getIsDefault()); // 파일의 기본 프리셋 '리디'
    }

    @Test
    void existingTemplateNameIsSkippedAndFieldSourceBecomesNull() {
        templateKeys = new ArrayList<>(List.of("판타지 기본"));
        BackupRestoreResult r = service.restore(MEMBER, BackupFixtures.fullFile(), false);
        assertTrue(calls("insertTemplate").isEmpty());
        assertEquals(1, r.getSkipped().get(BackupKeys.TEMPLATES));
        assertTrue(calls("insertCharacterField").stream().allMatch(f -> f[4] == null));
    }

    @Test
    void presetsOverMemberLimitAreSkippedWithWarning() {
        for (int i = 0; i < 29; i++) {
            presetKeys.add("기존" + i);
        }
        BackupRestoreResult r = service.restore(MEMBER, BackupFixtures.fullFile(), false);
        assertEquals(1, calls("insertPreset").size());
        assertEquals(1, r.getSkipped().get(BackupKeys.PRESETS));
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("최대 30개")));
    }

    @Test
    void invalidFileWritesNothing() {
        BackupFile f = BackupFixtures.fullFile();
        f.setFormatVersion(9);
        assertThrows(ApiException.class, () -> service.restore(MEMBER, f, true));
        assertTrue(calls.isEmpty());
        assertTrue(settingsUpdates.isEmpty());
    }

    @Test
    void restoreForUnknownMemberIs404() {
        memberExists = false;
        ApiException e = assertThrows(ApiException.class,
                () -> service.restore(MEMBER, BackupFixtures.fullFile(), false));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertTrue(calls.keySet().stream().noneMatch(k -> k.startsWith("insert")));
    }

    @Test
    void settingsMissingInFileKeepsCurrentSettings() {
        BackupFile f = BackupFixtures.fullFile();
        f.getData().setSettings(null);
        BackupRestoreResult r = service.restore(MEMBER, f, true);
        assertFalse(r.isSettingsRestored());
        assertTrue(settingsUpdates.isEmpty());
        assertTrue(r.getWarnings().stream().anyMatch(w -> w.contains("현재 설정을 유지")));
    }

    private static PublisherKeyRow existingPublisher() {
        PublisherKeyRow row = new PublisherKeyRow();
        row.setPublisherId(EXISTING_PUBLISHER);
        row.setPublisherName("문피아");
        row.setNameKey("문피아");
        return row;
    }
}
