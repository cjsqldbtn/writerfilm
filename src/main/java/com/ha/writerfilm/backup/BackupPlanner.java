package com.ha.writerfilm.backup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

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
import com.ha.writerfilm.character.CharacterFieldOptions;
import com.ha.writerfilm.character.CharacterFieldType;
import com.ha.writerfilm.character.CharacterFieldValueValidator;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.member.editor.EditorSettings;
import com.ha.writerfilm.member.editor.EditorSettingsPolicy;
import com.ha.writerfilm.member.settings.MemberSettings;
import com.ha.writerfilm.member.settings.MemberSettingsPolicy;
import com.ha.writerfilm.novel.NovelDeadlinePolicy;
import com.ha.writerfilm.novel.NovelStatus;
import com.ha.writerfilm.preset.dto.PresetRequest;
import com.ha.writerfilm.preset.PresetRow;
import com.ha.writerfilm.preset.PresetRules;
import com.ha.writerfilm.storyboard.StoryboardItemStatus;
import com.ha.writerfilm.storyboard.StoryboardItemType;
import com.ha.writerfilm.storyboard.StoryboardLinkRole;
import com.ha.writerfilm.storyboard.StoryboardPolicy;
import com.ha.writerfilm.storyboard.StoryboardRelationType;
import com.ha.writerfilm.world.WorldRules;

/**
 * 백업 파일 검증·정규화와 파일 내부 참조 정리 (DB 없이 동작하는 순수 로직).
 *
 * <ul>
 * <li>머리글(format, formatVersion)과 항목 수 상한을 먼저 검사한다.</li>
 * <li>모든 값은 일반 생성·수정 API와 같은 규칙으로 검사한다. 규칙 위반은 어느 항목인지 경로를 붙여 400으로 거부한다
 * (일부만 복원하지 않는다).</li>
 * <li>파일 안에서 결정할 수 있는 중복·끊긴 참조는 건너뛰고 개수를 센다: 같은 이름의 프리셋·양식(뒤의 것),
 * 같은 작품 안 같은 이름의 속성(UX_CFIELD_NAME), 작품당 속성 100개 초과분, 없는 회차로의 연결, 같은 항목-회차 연결,
 * 같은 항목 쌍의 관계(UX_SB_REL_PAIR), 자기 자신과의 관계, 같은 (출발, 대상, 유형) 세계관 관계(UX_WREL_TRIPLE),
 * 복원하지 않는 작품·출판사를 가리키는 계약, 남지 않은 계약의 정산, 같은 계약·같은 월 정산(UK_SETTLE_CONTRACT_MONTH),
 * 없는 출판사의 메일. 같은 이름의 출판사는 첫 번째 출판사로 합친다. 없는 작품을 가리키는 메일은 공통 기록(작품 없음)으로 남긴다.</li>
 * <li>순서 값은 원래 순서를 유지한 채 1부터 다시 매긴다 (회차 번호 중복·빈 번호 정리).</li>
 * <li>필수 속성 값이 비어 있는 캐릭터도 그대로 복원한다 (속성을 나중에 필수로 바꾼 경우 기존 캐릭터와 같음).</li>
 * </ul>
 */
public final class BackupPlanner {
    private final LocalDate today;
    private final RestorePlan plan = new RestorePlan();

    private BackupPlanner(LocalDate today) {
        this.today = today;
    }

    /** 검증과 정규화를 마친 계획. 입력 객체를 정규화된 값으로 바꾼다 */
    public static RestorePlan plan(BackupFile file, LocalDate today) {
        BackupFormat.checkHeader(file);
        BackupLimits.check(file.getData());
        BackupPlanner planner = new BackupPlanner(today);
        planner.plan.exportedAt = file.getExportedAt();
        planner.build(file.getData());
        return planner.plan;
    }

    private void build(BackupData data) {
        settings(data.getSettings());
        presets(list(data.getPreviewPresets(), "미리보기 프리셋"));
        templates(list(data.getCharacterTemplates(), "캐릭터 속성 양식"));
        Set<Long> novelIds = novels(list(data.getNovels(), "작품"));
        Set<Long> publisherIds = publishers(list(data.getPublishers(), "출판사"));
        Set<Long> contractIds = contracts(list(data.getContracts(), "계약"), novelIds, publisherIds);
        settlements(list(data.getSettlements(), "정산"), contractIds);
        mails(list(data.getMails(), "메일 기록"), novelIds, publisherIds);
    }

    // ===================== 설정 =====================

    private void settings(BackupSettings s) {
        if (s == null || s.getWriting() == null || s.getEditor() == null) {
            if (s != null) {
                plan.warnings.add("백업 파일의 설정 정보가 일부 없어 설정은 복원할 수 없습니다.");
            }
            return;
        }
        try {
            BackupWritingSettings w = s.getWriting();
            if (w.getMinDailyCount() == null || w.getCountSpaces() == null || w.getIncludeDeadlineDay() == null
                    || w.getExcludeWeekends() == null) {
                throw ApiException.badRequest("집필 설정 값이 비어 있습니다.");
            }
            MemberSettings writing = new MemberSettings(w.getMinDailyCount(), w.getCountSpaces(),
                    w.getIncludeDeadlineDay(), w.getExcludeWeekends());
            MemberSettingsPolicy.validate(writing);
            EditorSettings editor = EditorSettingsPolicy.validate(s.getEditor());
            plan.writingSettings = writing;
            plan.editorSettings = editor;
        } catch (ApiException e) {
            // 설정이 잘못되어도 작품 등은 복원할 수 있도록 설정만 제외한다
            plan.warnings.add("백업 파일의 설정 값이 올바르지 않아 설정은 복원할 수 없습니다: " + e.getMessage());
        }
    }

    // ===================== 프리셋·양식 =====================

    private void presets(List<BackupPreset> presets) {
        Set<String> names = new HashSet<>();
        for (int i = 0; i < presets.size(); i++) {
            BackupPreset p = presets.get(i);
            String path = "미리보기 프리셋 " + (i + 1) + "번째";
            PresetRow row = at(path, () -> PresetRules.validate(toRequest(p)));
            if (!names.add(PresetRules.nameKey(row.getPlatformName()))) {
                plan.skipped.add(BackupKeys.PRESETS);
                continue;
            }
            row.setIsDefault(Boolean.TRUE.equals(p.getDefaultPreset()) ? "Y" : "N");
            plan.presets.add(row);
            plan.counts.add(BackupKeys.PRESETS);
        }
    }

    private static PresetRequest toRequest(BackupPreset p) {
        PresetRequest r = new PresetRequest();
        r.setPlatformName(p.getPlatformName());
        r.setViewportWidthPx(p.getViewportWidthPx());
        r.setFontFamily(p.getFontFamily());
        r.setFontSizePx(p.getFontSizePx());
        r.setLineHeight(p.getLineHeight());
        r.setParagraphGapPx(p.getParagraphGapPx());
        r.setIndentPx(p.getIndentPx());
        r.setPaddingXPx(p.getPaddingXPx());
        r.setThemeMode(p.getThemeMode());
        return r;
    }

    private void templates(List<BackupTemplate> templates) {
        Set<String> names = new HashSet<>();
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < templates.size(); i++) {
            BackupTemplate t = templates.get(i);
            String path = "캐릭터 속성 양식 " + (i + 1) + "번째";
            uniqueId(ids, t.getId(), path);
            t.setTemplateName(at(path, () -> BackupRules.required(t.getTemplateName(), BackupRules.NAME_MAX_BYTES, "양식명")));
            t.setDescription(at(path, () -> BackupRules.optional(t.getDescription(), BackupRules.HELP_MAX_BYTES, "설명")));
            String tpath = path + "('" + t.getTemplateName() + "')";
            List<BackupTemplateField> fields = sorted(list(t.getFields(), tpath + " 항목"),
                    BackupTemplateField::getDisplayOrder);
            if (fields.size() > BackupRules.MAX_FIELDS) {
                throw ApiException.badRequest(tpath + ": 양식 항목은 최대 " + BackupRules.MAX_FIELDS + "개까지 등록할 수 있습니다.");
            }
            Set<String> fieldNames = new HashSet<>();
            int order = 1;
            for (BackupTemplateField f : fields) {
                String fpath = tpath + " > 항목 " + order + "번째";
                f.setFieldName(at(fpath, () -> BackupRules.required(f.getFieldName(), BackupRules.NAME_MAX_BYTES, "속성명")));
                if (!fieldNames.add(BackupRules.nameKey(f.getFieldName()))) {
                    throw ApiException.badRequest(fpath + ": 같은 이름의 속성이 중복되었습니다: " + f.getFieldName());
                }
                CharacterFieldType type = at(fpath, () -> CharacterFieldType.parse(f.getFieldType()));
                f.setFieldType(type.name());
                f.setRequired(Boolean.TRUE.equals(f.getRequired()));
                f.setHelpText(at(fpath, () -> BackupRules.optional(f.getHelpText(), BackupRules.HELP_MAX_BYTES, "도움말")));
                List<String> options = at(fpath, () -> CharacterFieldOptions.normalize(type, f.getOptions()));
                f.setOptions(new ArrayList<>(options));
                f.setOptionsData(CharacterFieldOptions.serialize(options));
                f.setDisplayOrder(order++);
            }
            t.setFields(new ArrayList<>(fields));
            if (!names.add(BackupRules.nameKey(t.getTemplateName()))) {
                plan.skipped.add(BackupKeys.TEMPLATES);
                continue;
            }
            plan.templates.add(t);
            plan.counts.add(BackupKeys.TEMPLATES);
            plan.counts.add(BackupKeys.TEMPLATE_FIELDS, fields.size());
        }
    }

    // ===================== 작품 =====================

    /** @return 복원할 작품의 파일 안 ID */
    private Set<Long> novels(List<BackupNovel> novels) {
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < novels.size(); i++) {
            BackupNovel n = novels.get(i);
            String path = "작품 " + (i + 1) + "번째";
            uniqueId(ids, n.getId(), path);
            novel(n, path);
        }
        // 작품 목록 순서: 파일의 displayOrder 순 (같으면 파일 순서)
        plan.novels.addAll(sorted(novels, BackupNovel::getDisplayOrder));
        int order = 1;
        for (BackupNovel n : plan.novels) {
            n.setDisplayOrder(order++);
        }
        plan.counts.add(BackupKeys.NOVELS, novels.size());
        return ids;
    }

    private void novel(BackupNovel n, String path) {
        n.setTitle(at(path, () -> BackupRules.novelTitle(n.getTitle())));
        String p = path + "('" + n.getTitle() + "')";
        n.setTargetWordCount(at(p, () -> BackupRules.targetWordCount(n.getTargetWordCount())));
        at(p, () -> {
            NovelDeadlinePolicy.validate(n.getDeadline(), today);
            return null;
        });
        n.setStatus(BackupRules.blank(n.getStatus()) ? NovelStatus.PLANNING.name()
                : at(p, () -> NovelStatus.parse(n.getStatus()).name()));

        Set<Long> chapterIds = chapters(n, p);
        storyboard(n, p, chapterIds);
        characters(n, p);
        world(n, p);
    }

    private Set<Long> chapters(BackupNovel n, String path) {
        List<BackupChapter> chapters = sorted(list(n.getChapters(), path + " 회차"), BackupChapter::getChapterNo);
        Set<Long> ids = new HashSet<>();
        int no = 1;
        for (BackupChapter c : chapters) {
            String p = path + " > 회차 " + no + "번째";
            uniqueId(ids, c.getId(), p);
            c.setTitle(at(p, () -> BackupRules.chapterTitle(c.getTitle())));
            c.setContent(at(p, () -> BackupRules.chapterContent(c.getContent())));
            c.setChapterNo(no++);
        }
        n.setChapters(new ArrayList<>(chapters));
        plan.counts.add(BackupKeys.CHAPTERS, chapters.size());
        return ids;
    }

    private void storyboard(BackupNovel n, String path, Set<Long> chapterIds) {
        List<BackupSbChapter> sbChapters = sorted(list(n.getStoryboardChapters(), path + " 스토리보드 챕터"),
                BackupSbChapter::getChapterOrder);
        Set<Long> sbChapterIds = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        int chapterOrder = 1;
        for (BackupSbChapter c : sbChapters) {
            String p = path + " > 스토리보드 챕터 " + chapterOrder + "번째";
            uniqueId(sbChapterIds, c.getId(), p);
            c.setTitle(at(p, () -> StoryboardPolicy.title(c.getTitle(), "챕터 제목")));
            c.setChapterOrder(chapterOrder++);
            List<BackupSbItem> items = sorted(list(c.getItems(), p + " 항목"), BackupSbItem::getDisplayOrder);
            int itemOrder = 1;
            for (BackupSbItem item : items) {
                String ip = p + " > 항목 " + itemOrder + "번째";
                uniqueId(itemIds, item.getId(), ip);
                item.setItemType(at(ip, () -> StoryboardItemType.parse(item.getItemType()).name()));
                item.setTitle(at(ip, () -> StoryboardPolicy.title(item.getTitle(), "항목 제목")));
                item.setContent(at(ip, () -> BackupRules.sbItemContent(item.getContent())));
                item.setStatus(at(ip, () -> StoryboardItemStatus.parse(item.getStatus()).name()));
                item.setNeedsCheck(Boolean.TRUE.equals(item.getNeedsCheck()));
                item.setDisplayOrder(itemOrder++);
                item.setLinks(links(item, ip, chapterIds));
            }
            c.setItems(new ArrayList<>(items));
            plan.counts.add(BackupKeys.SB_ITEMS, items.size());
        }
        n.setStoryboardChapters(new ArrayList<>(sbChapters));
        plan.counts.add(BackupKeys.SB_CHAPTERS, sbChapters.size());

        List<BackupSbRelation> kept = new ArrayList<>();
        Set<String> pairs = new HashSet<>();
        List<BackupSbRelation> relations = list(n.getStoryboardRelations(), path + " 스토리보드 관계");
        for (int i = 0; i < relations.size(); i++) {
            BackupSbRelation r = relations.get(i);
            String p = path + " > 스토리보드 관계 " + (i + 1) + "번째";
            r.setRelationType(at(p, () -> StoryboardRelationType.parse(r.getRelationType()).name()));
            Long s = r.getSourceItemId();
            Long t = r.getTargetItemId();
            if (s == null || t == null || !itemIds.contains(s) || !itemIds.contains(t) || s.equals(t)
                    || !pairs.add(Math.min(s, t) + ":" + Math.max(s, t))) {
                plan.skipped.add(BackupKeys.SB_RELATIONS);
                continue;
            }
            kept.add(r);
        }
        n.setStoryboardRelations(kept);
        plan.counts.add(BackupKeys.SB_RELATIONS, kept.size());
    }

    private List<BackupSbLink> links(BackupSbItem item, String path, Set<Long> chapterIds) {
        List<BackupSbLink> kept = new ArrayList<>();
        Set<Long> linked = new HashSet<>();
        List<BackupSbLink> links = list(item.getLinks(), path + " 회차 연결");
        for (int i = 0; i < links.size(); i++) {
            BackupSbLink l = links.get(i);
            String p = path + " > 회차 연결 " + (i + 1) + "번째";
            l.setLinkRole(at(p, () -> StoryboardLinkRole.parse(l.getLinkRole()).name()));
            if (l.getChapterId() == null || !chapterIds.contains(l.getChapterId()) || !linked.add(l.getChapterId())) {
                plan.skipped.add(BackupKeys.SB_LINKS);
                continue;
            }
            kept.add(l);
        }
        plan.counts.add(BackupKeys.SB_LINKS, kept.size());
        return kept;
    }

    private void characters(BackupNovel n, String path) {
        List<BackupCharacterField> fields = sorted(list(n.getCharacterFields(), path + " 캐릭터 속성"),
                BackupCharacterField::getDisplayOrder);
        Map<Long, BackupCharacterField> fieldById = new HashMap<>();
        Set<Long> fieldIds = new HashSet<>();
        Set<String> names = new HashSet<>();
        List<BackupCharacterField> keptFields = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            BackupCharacterField f = fields.get(i);
            String p = path + " > 캐릭터 속성 " + (i + 1) + "번째";
            uniqueId(fieldIds, f.getId(), p);
            f.setFieldName(at(p, () -> BackupRules.required(f.getFieldName(), BackupRules.NAME_MAX_BYTES, "속성명")));
            CharacterFieldType type = at(p, () -> CharacterFieldType.parse(f.getFieldType()));
            f.setFieldType(type.name());
            f.setRequired(Boolean.TRUE.equals(f.getRequired()));
            f.setHelpText(at(p, () -> BackupRules.optional(f.getHelpText(), BackupRules.HELP_MAX_BYTES, "도움말")));
            List<String> options = at(p, () -> CharacterFieldOptions.normalize(type, f.getOptions()));
            f.setOptions(new ArrayList<>(options));
            f.setOptionsData(CharacterFieldOptions.serialize(options));
            if (!names.add(BackupRules.nameKey(f.getFieldName())) || keptFields.size() >= BackupRules.MAX_FIELDS) {
                plan.skipped.add(BackupKeys.CHARACTER_FIELDS);
                continue;
            }
            f.setDisplayOrder(keptFields.size() + 1);
            keptFields.add(f);
            if (f.getId() != null) {
                fieldById.put(f.getId(), f);
            }
        }
        if (fields.size() > keptFields.size() && keptFields.size() >= BackupRules.MAX_FIELDS) {
            plan.warnings.add(path + ": 캐릭터 속성은 작품당 최대 " + BackupRules.MAX_FIELDS + "개라 초과분은 건너뜁니다.");
        }
        n.setCharacterFields(keptFields);
        plan.counts.add(BackupKeys.CHARACTER_FIELDS, keptFields.size());

        List<BackupCharacter> characters = sorted(list(n.getCharacters(), path + " 캐릭터"),
                BackupCharacter::getDisplayOrder);
        int order = 1;
        for (BackupCharacter c : characters) {
            String p = path + " > 캐릭터 " + order + "번째";
            c.setName(at(p, () -> BackupRules.required(c.getName(), BackupRules.NAME_MAX_BYTES, "캐릭터 이름")));
            String cp = p + "('" + c.getName() + "')";
            c.setAge(at(cp, () -> BackupRules.age(c.getAge())));
            c.setHeight(at(cp, () -> BackupRules.body(c.getHeight(), "키")));
            c.setWeight(at(cp, () -> BackupRules.body(c.getWeight(), "몸무게")));
            c.setDisplayOrder(order++);
            c.setValues(values(c, cp, fieldById));
        }
        n.setCharacters(new ArrayList<>(characters));
        plan.counts.add(BackupKeys.CHARACTERS, characters.size());
    }

    private List<BackupCharacterValue> values(BackupCharacter c, String path, Map<Long, BackupCharacterField> fields) {
        List<BackupCharacterValue> kept = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (BackupCharacterValue v : list(c.getValues(), path + " 속성 값")) {
            BackupCharacterField field = v.getFieldId() == null ? null : fields.get(v.getFieldId());
            if (field == null || !seen.add(v.getFieldId())) {
                plan.skipped.add(BackupKeys.CHARACTER_VALUES);
                continue;
            }
            String normalized = at(path, () -> CharacterFieldValueValidator.normalize(field.getFieldName(),
                    CharacterFieldType.fromStored(field.getFieldType()), field.getOptions(), v.getValue()));
            if (normalized == null) {
                continue; // 빈 값은 저장하지 않는다 (일반 저장과 같음)
            }
            v.setValue(normalized);
            kept.add(v);
        }
        plan.counts.add(BackupKeys.CHARACTER_VALUES, kept.size());
        return kept;
    }

    private void world(BackupNovel n, String path) {
        List<BackupWorldSetting> settings = list(n.getWorldSettings(), path + " 세계관 설정");
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < settings.size(); i++) {
            BackupWorldSetting s = settings.get(i);
            String p = path + " > 세계관 설정 " + (i + 1) + "번째";
            uniqueId(ids, s.getId(), p);
            s.setCategory(at(p, () -> WorldRules.required(s.getCategory(), WorldRules.CATEGORY_MAX_BYTES, "카테고리")));
            s.setTitle(at(p, () -> WorldRules.required(s.getTitle(), WorldRules.TITLE_MAX_BYTES, "설정 제목")));
            s.setContent(at(p, () -> WorldRules.content(s.getContent())));
        }
        n.setWorldSettings(new ArrayList<>(settings));
        plan.counts.add(BackupKeys.WORLD_SETTINGS, settings.size());

        List<BackupWorldRelation> kept = new ArrayList<>();
        Set<String> triples = new HashSet<>();
        List<BackupWorldRelation> relations = list(n.getWorldRelations(), path + " 세계관 관계");
        for (int i = 0; i < relations.size(); i++) {
            BackupWorldRelation r = relations.get(i);
            String p = path + " > 세계관 관계 " + (i + 1) + "번째";
            r.setRelationType(at(p, () -> WorldRules.required(r.getRelationType(), WorldRules.RELATION_TYPE_MAX_BYTES,
                    "관계 유형")));
            Long s = r.getSourceSettingId();
            Long t = r.getTargetSettingId();
            if (s == null || t == null || !ids.contains(s) || !ids.contains(t) || s.equals(t)
                    || !triples.add(s + ":" + t + ":" + WorldRules.relationTypeKey(r.getRelationType()))) {
                plan.skipped.add(BackupKeys.WORLD_RELATIONS);
                continue;
            }
            kept.add(r);
        }
        n.setWorldRelations(kept);
        plan.counts.add(BackupKeys.WORLD_RELATIONS, kept.size());
    }

    // ===================== 출판사·계약·정산·메일 =====================

    /** @return 참조 가능한 출판사의 파일 안 ID (합쳐진 출판사 포함) */
    private Set<Long> publishers(List<BackupPublisher> publishers) {
        Map<String, Long> firstByName = new HashMap<>();
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < publishers.size(); i++) {
            BackupPublisher p = publishers.get(i);
            String path = "출판사 " + (i + 1) + "번째";
            uniqueId(ids, p.getId(), path);
            p.setPublisherName(at(path, () -> BackupRules.publisherName(p.getPublisherName())));
            p.setEmail(at(path, () -> BackupRules.email(p.getEmail(), "출판사 이메일")));
            String key = BackupRules.nameKey(p.getPublisherName());
            if (firstByName.containsKey(key)) {
                // 같은 이름(UX_PUBLISHER_NAME 기준)은 첫 번째 출판사로 합친다
                Long first = firstByName.get(key);
                if (p.getId() != null && first != null) {
                    plan.publisherAlias.put(p.getId(), first);
                }
                plan.skipped.add(BackupKeys.PUBLISHERS);
                continue;
            }
            firstByName.put(key, p.getId());
            if (p.getId() != null) {
                plan.publisherAlias.put(p.getId(), p.getId());
            }
            plan.publishers.add(p);
            plan.counts.add(BackupKeys.PUBLISHERS);
        }
        return plan.publisherAlias.keySet();
    }

    /** @return 남긴 계약의 파일 안 ID */
    private Set<Long> contracts(List<BackupContract> contracts, Set<Long> novelIds, Set<Long> publisherIds) {
        Set<Long> ids = new HashSet<>();
        Set<Long> kept = new HashSet<>();
        for (int i = 0; i < contracts.size(); i++) {
            BackupContract c = contracts.get(i);
            String path = "계약 " + (i + 1) + "번째";
            uniqueId(ids, c.getId(), path);
            c.setRoyaltyRate(at(path, () -> BackupRules.royaltyRate(c.getRoyaltyRate())));
            c.setContractDate(at(path, () -> BackupRules.requiredDate(c.getContractDate(), "계약일")));
            c.setContractStatus(at(path, () -> BackupRules.code(c.getContractStatus(), BackupRules.CONTRACT_STATUSES,
                    "ACTIVE", "계약 상태")));
            if (c.getNovelId() == null || !novelIds.contains(c.getNovelId()) || c.getPublisherId() == null
                    || !publisherIds.contains(c.getPublisherId())) {
                plan.skipped.add(BackupKeys.CONTRACTS);
                continue;
            }
            plan.contracts.add(c);
            plan.counts.add(BackupKeys.CONTRACTS);
            if (c.getId() != null) {
                kept.add(c.getId());
            }
        }
        return kept;
    }

    private void settlements(List<BackupSettlement> settlements, Set<Long> contractIds) {
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < settlements.size(); i++) {
            BackupSettlement s = settlements.get(i);
            String path = "정산 " + (i + 1) + "번째";
            s.setSettlementMonth(at(path, () -> BackupRules.settlementMonth(s.getSettlementMonth())));
            s.setGrossAmount(at(path, () -> BackupRules.amount(s.getGrossAmount(), "총매출")));
            s.setDeductionAmount(at(path, () -> BackupRules.amount(s.getDeductionAmount(), "공제액")));
            s.setNetAmount(at(path, () -> BackupRules.amount(s.getNetAmount(), "실수령액")));
            s.setPaymentStatus(at(path, () -> BackupRules.code(s.getPaymentStatus(), BackupRules.PAYMENT_STATUSES,
                    "PENDING", "지급 상태")));
            s.setPaymentDueDate(at(path, () -> BackupRules.optionalDate(s.getPaymentDueDate(), "지급 예정일")));
            s.setPaidDate(at(path, () -> BackupRules.optionalDate(s.getPaidDate(), "지급일")));
            s.setMemo(at(path, () -> BackupRules.memo(s.getMemo())));
            if (s.getContractId() == null || !contractIds.contains(s.getContractId())
                    || !keys.add(s.getContractId() + ":" + s.getSettlementMonth())) {
                plan.skipped.add(BackupKeys.SETTLEMENTS);
                continue;
            }
            plan.settlements.add(s);
            plan.counts.add(BackupKeys.SETTLEMENTS);
        }
    }

    private void mails(List<BackupMail> mails, Set<Long> novelIds, Set<Long> publisherIds) {
        int detached = 0;
        for (int i = 0; i < mails.size(); i++) {
            BackupMail m = mails.get(i);
            String path = "메일 기록 " + (i + 1) + "번째";
            m.setSubject(at(path, () -> BackupRules.requiredLine(m.getSubject(), BackupRules.SUBJECT_MAX_BYTES, "메일 제목")));
            m.setMailType(at(path, () -> BackupRules.code(m.getMailType(), BackupRules.MAIL_TYPES, null, "메일 구분")));
            m.setDirection(BackupRules.blank(m.getDirection()) ? null
                    : at(path, () -> BackupRules.code(m.getDirection(), BackupRules.DIRECTIONS, null, "수신/발신 구분")));
            m.setProcessStatus(at(path, () -> BackupRules.code(m.getProcessStatus(), BackupRules.PROCESS_STATUSES,
                    "UNREAD", "처리 상태")));
            m.setContactName(at(path, () -> BackupRules.optionalLine(m.getContactName(), BackupRules.CONTACT_MAX_BYTES,
                    "담당자")));
            m.setEmailAddress(at(path, () -> BackupRules.email(m.getEmailAddress(), "메일 주소")));
            m.setMemo(at(path, () -> BackupRules.memo(m.getMemo())));
            for (BackupMailFile f : list(m.getAttachments(), path + " 첨부 파일")) {
                Objects.requireNonNull(f);
                plan.mailAttachmentCount++;
            }
            if (m.getPublisherId() == null || !publisherIds.contains(m.getPublisherId())) {
                plan.skipped.add(BackupKeys.MAILS);
                continue;
            }
            if (m.getNovelId() != null && !novelIds.contains(m.getNovelId())) {
                m.setNovelId(null);
                detached++;
            }
            plan.mails.add(m);
            plan.counts.add(BackupKeys.MAILS);
        }
        if (detached > 0) {
            plan.warnings.add("백업에 없는 작품과 연결된 메일 기록 " + detached + "건은 작품 연결 없이(공통 기록으로) 복원합니다.");
        }
    }

    // ===================== 내부 =====================

    /** null 목록은 빈 목록, null 항목은 400 */
    private static <T> List<T> list(List<T> list, String label) {
        if (list == null) {
            return new ArrayList<>();
        }
        for (T item : list) {
            if (item == null) {
                throw ApiException.badRequest(label + " 목록에 빈 항목(null)이 있습니다.");
            }
        }
        return list;
    }

    /** 순서 값 오름차순(값이 없으면 뒤로), 같으면 원래 순서를 유지하는 정렬 복사본 */
    static <T> List<T> sorted(List<T> items, Function<T, Integer> order) {
        List<T> copy = new ArrayList<>(items);
        copy.sort(Comparator.comparing(order, Comparator.nullsLast(Comparator.naturalOrder())));
        return copy;
    }

    /** 참조 키 중복 검사 (null은 참조되지 않는 항목으로 허용) */
    private static void uniqueId(Set<Long> ids, Long id, String path) {
        if (id != null && !ids.add(id)) {
            throw ApiException.badRequest(path + ": 같은 id(" + id + ")가 중복되었습니다.");
        }
    }

    /** 규칙 위반 메시지 앞에 항목 경로를 붙인다 */
    private static <T> T at(String path, Supplier<T> supplier) {
        try {
            return supplier.get();
        } catch (ApiException e) {
            throw ApiException.badRequest(path + ": " + e.getMessage());
        }
    }
}
