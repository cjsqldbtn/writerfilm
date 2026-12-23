package com.ha.writerfilm.backup;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.backup.dto.BackupChapter;
import com.ha.writerfilm.backup.dto.BackupCharacter;
import com.ha.writerfilm.backup.dto.BackupCharacterField;
import com.ha.writerfilm.backup.dto.BackupCharacterValue;
import com.ha.writerfilm.backup.dto.BackupContract;
import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupMail;
import com.ha.writerfilm.backup.dto.BackupNovel;
import com.ha.writerfilm.backup.dto.BackupPreviewResult;
import com.ha.writerfilm.backup.dto.BackupPublisher;
import com.ha.writerfilm.backup.dto.BackupRestoreResult;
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
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.TextCounter;
import com.ha.writerfilm.member.editor.EditorSettingsService;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.preset.PresetRow;
import com.ha.writerfilm.preset.PresetRules;

/**
 * 전체 백업·추가 복원.
 *
 * <p>복원 규칙 (설계서 9, 비파괴 "추가 복원"):
 * <ul>
 * <li>파일의 작품은 모두 새 작품으로 만든다(제목 그대로). 하위 데이터의 모든 참조는 새 ID로 바꾼다.
 * 복원한 작품은 파일의 작품 순서를 유지한 채 작품 목록 맨 위에 놓인다.</li>
 * <li>회차 글자 수는 회원의 현재 공백 포함/제외 기준으로 다시 센다. 집필 로그·원고 버전은 만들지 않는다.</li>
 * <li>같은 이름의 프리셋·캐릭터 속성 양식이 이미 있으면 건너뛴다. 프리셋은 회원당 최대 개수를 넘는 만큼 건너뛴다.</li>
 * <li>같은 이름(UPPER(TRIM()))의 출판사가 이미 있으면 기존 출판사에 합치고 계약·메일을 그 출판사에 연결한다.</li>
 * <li>설정(집필·에디터)은 restoreSettings=true일 때만 바꾼다. 글자 수 기준이 바뀌면 기존 설정 변경과 같이 전체 회차를 다시 센다.</li>
 * <li>메일 첨부 파일은 파일 본문이 없으므로 복원하지 않는다.</li>
 * </ul>
 */
@Service
public class BackupServiceImpl implements BackupService {
    private final BackupExportMapper exportMapper;
    private final BackupRestoreMapper restoreMapper;
    private final MemberSettingsService settingsService;
    private final EditorSettingsService editorSettingsService;
    private final Clock clock;

    public BackupServiceImpl(BackupExportMapper exportMapper, BackupRestoreMapper restoreMapper,
            MemberSettingsService settingsService, EditorSettingsService editorSettingsService, Clock clock) {
        this.exportMapper = exportMapper;
        this.restoreMapper = restoreMapper;
        this.settingsService = settingsService;
        this.editorSettingsService = editorSettingsService;
        this.clock = clock;
    }

    // ===================== 내보내기 =====================

    @Override
    @Transactional(readOnly = true)
    public BackupFile export(Long memberId) {
        BackupWritingSettings writing = exportMapper.findWritingSettings(memberId);
        if (writing == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        BackupSettings settings = new BackupSettings();
        settings.setWriting(writing);
        settings.setEditor(editorSettingsService.get(memberId));

        BackupAssembler.Rows rows = BackupAssembler.Rows.builder()
                .settings(settings)
                .presets(exportMapper.findPresets(memberId))
                .templates(exportMapper.findTemplates(memberId))
                .templateFields(exportMapper.findTemplateFields(memberId))
                .novels(exportMapper.findNovels(memberId))
                .chapters(exportMapper.findChapters(memberId))
                .sbChapters(exportMapper.findSbChapters(memberId))
                .sbItems(exportMapper.findSbItems(memberId))
                .sbLinks(exportMapper.findSbLinks(memberId))
                .sbRelations(exportMapper.findSbRelations(memberId))
                .characterFields(exportMapper.findCharacterFields(memberId))
                .characters(exportMapper.findCharacters(memberId))
                .characterValues(exportMapper.findCharacterValues(memberId))
                .worldSettings(exportMapper.findWorldSettings(memberId))
                .worldRelations(exportMapper.findWorldRelations(memberId))
                .publishers(exportMapper.findPublishers(memberId))
                .contracts(exportMapper.findContracts(memberId))
                .settlements(exportMapper.findSettlements(memberId))
                .mails(exportMapper.findMails(memberId))
                .mailFiles(exportMapper.findMailFiles(memberId))
                .build();
        return BackupAssembler.assemble(rows, OffsetDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS).toString());
    }

    @Override
    public String exportFileName() {
        return BackupFileNames.fileName(LocalDateTime.now(clock));
    }

    // ===================== 미리보기 =====================

    @Override
    @Transactional(readOnly = true)
    public BackupPreviewResult preview(Long memberId, BackupFile file) {
        RestorePlan plan = BackupPlanner.plan(file, LocalDate.now(clock));
        Existing existing = loadExisting(memberId);

        BackupPreviewResult result = new BackupPreviewResult();
        result.setFormatVersion(file.getFormatVersion());
        result.setExportedAt(plan.getExportedAt());
        result.setSettingsIncluded(plan.hasSettings());
        result.setCounts(plan.getCounts().toMap());
        result.setSkipped(plan.getSkipped().toMap());
        result.getWarnings().addAll(plan.getWarnings());
        result.getNotIncluded().addAll(BackupFormat.NOT_INCLUDED);
        if (plan.getMailAttachmentCount() > 0) {
            result.getWarnings().add("메일 첨부 파일 " + plan.getMailAttachmentCount()
                    + "개는 파일 본문이 백업에 없어 복원되지 않습니다(메일 기록만 복원).");
        }

        int addable = 0;
        for (PresetRow p : plan.getPresets()) {
            if (existing.presetKeys.contains(PresetRules.nameKey(p.getPlatformName()))) {
                result.getPresetConflicts().add(p.getPlatformName());
            } else {
                addable++;
            }
        }
        result.setPresetOverflow(Math.max(0, existing.presetCount + addable - PresetRules.MAX_PRESETS_PER_MEMBER));
        for (BackupTemplate t : plan.getTemplates()) {
            if (existing.templateKeys.contains(BackupRules.nameKey(t.getTemplateName()))) {
                result.getTemplateConflicts().add(t.getTemplateName());
            }
        }
        for (BackupPublisher p : plan.getPublishers()) {
            if (existing.publishers.containsKey(BackupRules.nameKey(p.getPublisherName()))) {
                result.getPublisherMerges().add(p.getPublisherName());
            }
        }
        return result;
    }

    // ===================== 복원 =====================

    @Override
    @Transactional
    public BackupRestoreResult restore(Long memberId, BackupFile file, boolean restoreSettings) {
        RestorePlan plan = BackupPlanner.plan(file, LocalDate.now(clock));
        if (restoreMapper.lockMember(memberId) == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
        Run run = new Run(memberId);
        run.skipped.addAll(plan.getSkipped());
        run.result.getWarnings().addAll(plan.getWarnings());

        if (restoreSettings) {
            if (plan.hasSettings()) {
                // 기존 설정 변경 경로를 그대로 쓴다 (글자 수 기준 변경 시 전체 회차 재계산, 일정 스냅샷 고정)
                settingsService.update(memberId, plan.getWritingSettings());
                editorSettingsService.update(memberId, plan.getEditorSettings());
                run.result.setSettingsRestored(true);
            } else {
                run.result.getWarnings().add("백업 파일에 복원할 수 있는 설정이 없어 현재 설정을 유지했습니다.");
            }
        }
        // 회원 행을 잠근 상태의 현재 기준 (설정을 복원했다면 복원한 기준)
        boolean countSpaces = settingsService.getForWrite(memberId).countSpaces();
        Existing existing = loadExisting(memberId);

        restorePresets(run, plan.getPresets(), existing);
        IdMap templateIds = restoreTemplates(run, plan.getTemplates(), existing);

        IdMap novelIds = new IdMap();
        int top = restoreMapper.findTopNovelOrder(memberId);
        List<BackupNovel> novels = plan.getNovels();
        for (int i = 0; i < novels.size(); i++) {
            // 파일 순서를 유지한 채 기존 작품보다 위: top - n, ..., top - 1
            int order = top - novels.size() + i;
            Long novelId = restoreNovel(run, novels.get(i), order, countSpaces, templateIds);
            novelIds.put(novels.get(i).getId(), novelId);
            run.result.getNovelIds().add(novelId);
        }

        IdMap publisherIds = restorePublishers(run, plan.getPublishers(), existing);
        IdMap contractIds = restoreContracts(run, plan, novelIds, publisherIds);
        restoreSettlements(run, plan.getSettlements(), contractIds);
        restoreMails(run, plan, novelIds, publisherIds);

        if (plan.getMailAttachmentCount() > 0) {
            run.result.getWarnings().add("메일 첨부 파일 " + plan.getMailAttachmentCount()
                    + "개는 파일 본문이 백업에 없어 복원하지 않았습니다.");
        }
        run.result.setCreated(run.created.toMap());
        run.result.setSkipped(run.skipped.toMap());
        return run.result;
    }

    /** 이름이 겹치면 건너뛰고, 회원당 최대 개수를 넘는 만큼 건너뛴다. 프리셋이 하나도 없던 회원이면 파일의 기본 프리셋을 기본으로 둔다 */
    private void restorePresets(Run run, List<PresetRow> presets, Existing existing) {
        List<PresetRow> toInsert = new ArrayList<>();
        int overflow = 0;
        for (PresetRow p : presets) {
            if (existing.presetKeys.contains(PresetRules.nameKey(p.getPlatformName()))) {
                run.skipped.add(BackupKeys.PRESETS);
            } else if (existing.presetCount + toInsert.size() >= PresetRules.MAX_PRESETS_PER_MEMBER) {
                run.skipped.add(BackupKeys.PRESETS);
                overflow++;
            } else {
                toInsert.add(p);
            }
        }
        if (overflow > 0) {
            run.result.getWarnings().add("미리보기 프리셋은 회원당 최대 " + PresetRules.MAX_PRESETS_PER_MEMBER + "개라 "
                    + overflow + "개를 건너뛰었습니다.");
        }
        int defaultIndex = -1;
        if (existing.presetCount == 0 && !toInsert.isEmpty()) {
            defaultIndex = 0;
            for (int i = 0; i < toInsert.size(); i++) {
                if ("Y".equals(toInsert.get(i).getIsDefault())) {
                    defaultIndex = i;
                    break;
                }
            }
        }
        for (int i = 0; i < toInsert.size(); i++) {
            PresetRow p = toInsert.get(i);
            p.setIsDefault(i == defaultIndex ? "Y" : "N");
            restoreMapper.insertPreset(run.memberId, p);
            run.created.add(BackupKeys.PRESETS);
        }
    }

    private IdMap restoreTemplates(Run run, List<BackupTemplate> templates, Existing existing) {
        IdMap ids = new IdMap();
        for (BackupTemplate t : templates) {
            if (existing.templateKeys.contains(BackupRules.nameKey(t.getTemplateName()))) {
                run.skipped.add(BackupKeys.TEMPLATES);
                continue;
            }
            Long id = nextId(BackupSequence.SEQ_TEMPLATE_ID);
            restoreMapper.insertTemplate(id, run.memberId, t.getTemplateName(), t.getDescription());
            for (BackupTemplateField f : t.getFields()) {
                restoreMapper.insertTemplateField(id, f, flag(f.getRequired()));
                run.created.add(BackupKeys.TEMPLATE_FIELDS);
            }
            ids.put(t.getId(), id);
            run.created.add(BackupKeys.TEMPLATES);
        }
        return ids;
    }

    private Long restoreNovel(Run run, BackupNovel n, int displayOrder, boolean countSpaces, IdMap templateIds) {
        Long novelId = nextId(BackupSequence.SEQ_NOVEL_ID);
        restoreMapper.insertNovel(novelId, run.memberId, n, displayOrder);
        run.created.add(BackupKeys.NOVELS);

        IdMap chapterIds = new IdMap();
        for (BackupChapter c : n.getChapters()) {
            Long id = nextId(BackupSequence.SEQ_CHAPTER_ID);
            restoreMapper.insertChapter(id, novelId, c, TextCounter.count(c.getContent(), countSpaces));
            chapterIds.put(c.getId(), id);
            run.created.add(BackupKeys.CHAPTERS);
        }

        IdMap itemIds = new IdMap();
        for (BackupSbChapter sc : n.getStoryboardChapters()) {
            Long scId = nextId(BackupSequence.SEQ_SB_CHAPTER_ID);
            restoreMapper.insertSbChapter(scId, novelId, sc);
            run.created.add(BackupKeys.SB_CHAPTERS);
            for (BackupSbItem item : sc.getItems()) {
                Long itemId = nextId(BackupSequence.SEQ_SB_ITEM_ID);
                restoreMapper.insertSbItem(itemId, scId, item, flag(item.getNeedsCheck()));
                itemIds.put(item.getId(), itemId);
                run.created.add(BackupKeys.SB_ITEMS);
                for (BackupSbLink l : item.getLinks()) {
                    Long chapterId = chapterIds.get(l.getChapterId());
                    if (chapterId == null) {
                        run.skipped.add(BackupKeys.SB_LINKS);
                        continue;
                    }
                    restoreMapper.insertSbLink(itemId, chapterId, l.getLinkRole());
                    run.created.add(BackupKeys.SB_LINKS);
                }
            }
        }
        for (BackupSbRelation r : n.getStoryboardRelations()) {
            Long source = itemIds.get(r.getSourceItemId());
            Long target = itemIds.get(r.getTargetItemId());
            if (source == null || target == null) {
                run.skipped.add(BackupKeys.SB_RELATIONS);
                continue;
            }
            restoreMapper.insertSbRelation(source, target, r.getRelationType());
            run.created.add(BackupKeys.SB_RELATIONS);
        }

        IdMap fieldIds = new IdMap();
        for (BackupCharacterField f : n.getCharacterFields()) {
            Long id = nextId(BackupSequence.SEQ_CHAR_FIELD_ID);
            // 출처 양식은 이번 복원으로 만든 양식만 연결한다 (건너뛴 양식·없는 양식이면 NULL)
            restoreMapper.insertCharacterField(id, novelId, f, flag(f.getRequired()),
                    templateIds.get(f.getSourceTemplateId()));
            fieldIds.put(f.getId(), id);
            run.created.add(BackupKeys.CHARACTER_FIELDS);
        }
        for (BackupCharacter c : n.getCharacters()) {
            Long id = nextId(BackupSequence.SEQ_CHARACTER_ID);
            restoreMapper.insertCharacter(id, novelId, c);
            run.created.add(BackupKeys.CHARACTERS);
            for (BackupCharacterValue v : c.getValues()) {
                Long fieldId = fieldIds.get(v.getFieldId());
                if (fieldId == null) {
                    run.skipped.add(BackupKeys.CHARACTER_VALUES);
                    continue;
                }
                restoreMapper.insertCharacterValue(id, fieldId, v.getValue());
                run.created.add(BackupKeys.CHARACTER_VALUES);
            }
        }

        IdMap settingIds = new IdMap();
        for (BackupWorldSetting s : n.getWorldSettings()) {
            Long id = nextId(BackupSequence.SEQ_WORLD_ID);
            restoreMapper.insertWorldSetting(id, novelId, s);
            settingIds.put(s.getId(), id);
            run.created.add(BackupKeys.WORLD_SETTINGS);
        }
        for (BackupWorldRelation r : n.getWorldRelations()) {
            Long source = settingIds.get(r.getSourceSettingId());
            Long target = settingIds.get(r.getTargetSettingId());
            if (source == null || target == null) {
                run.skipped.add(BackupKeys.WORLD_RELATIONS);
                continue;
            }
            restoreMapper.insertWorldRelation(source, target, r.getRelationType());
            run.created.add(BackupKeys.WORLD_RELATIONS);
        }
        return novelId;
    }

    /** 같은 이름의 기존 출판사가 있으면 그 ID를 쓴다(합치기), 없으면 새로 만든다 */
    private IdMap restorePublishers(Run run, List<BackupPublisher> publishers, Existing existing) {
        IdMap ids = new IdMap();
        for (BackupPublisher p : publishers) {
            PublisherKeyRow same = existing.publishers.get(BackupRules.nameKey(p.getPublisherName()));
            if (same != null) {
                ids.put(p.getId(), same.getPublisherId());
                run.result.setMergedPublishers(run.result.getMergedPublishers() + 1);
                continue;
            }
            Long id = nextId(BackupSequence.SEQ_PUBLISHER_ID);
            restoreMapper.insertPublisher(id, run.memberId, p);
            ids.put(p.getId(), id);
            run.created.add(BackupKeys.PUBLISHERS);
        }
        return ids;
    }

    private IdMap restoreContracts(Run run, RestorePlan plan, IdMap novelIds, IdMap publisherIds) {
        IdMap ids = new IdMap();
        for (BackupContract c : plan.getContracts()) {
            Long novelId = novelIds.get(c.getNovelId());
            Long publisherId = publisherIds.get(plan.getPublisherAlias().get(c.getPublisherId()));
            if (novelId == null || publisherId == null) {
                run.skipped.add(BackupKeys.CONTRACTS);
                continue;
            }
            Long id = nextId(BackupSequence.SEQ_CONTRACT_ID);
            restoreMapper.insertContract(id, novelId, publisherId, c);
            ids.put(c.getId(), id);
            run.created.add(BackupKeys.CONTRACTS);
        }
        return ids;
    }

    private void restoreSettlements(Run run, List<BackupSettlement> settlements, IdMap contractIds) {
        for (BackupSettlement s : settlements) {
            Long contractId = contractIds.get(s.getContractId());
            if (contractId == null) {
                run.skipped.add(BackupKeys.SETTLEMENTS);
                continue;
            }
            restoreMapper.insertSettlement(contractId, s);
            run.created.add(BackupKeys.SETTLEMENTS);
        }
    }

    private void restoreMails(Run run, RestorePlan plan, IdMap novelIds, IdMap publisherIds) {
        for (BackupMail m : plan.getMails()) {
            Long publisherId = publisherIds.get(plan.getPublisherAlias().get(m.getPublisherId()));
            if (publisherId == null) {
                run.skipped.add(BackupKeys.MAILS);
                continue;
            }
            restoreMapper.insertMail(publisherId, novelIds.get(m.getNovelId()), m);
            run.created.add(BackupKeys.MAILS);
        }
    }

    // ===================== 내부 =====================

    private Long nextId(BackupSequence sequence) {
        Long id = restoreMapper.nextId(sequence.name());
        if (id == null) {
            throw new IllegalStateException("시퀀스 값을 받지 못했습니다: " + sequence);
        }
        return id;
    }

    private static int flag(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }

    private Existing loadExisting(Long memberId) {
        Existing e = new Existing();
        List<String> presetKeys = restoreMapper.findPresetNameKeys(memberId);
        e.presetCount = presetKeys.size();
        e.presetKeys.addAll(presetKeys);
        e.templateKeys.addAll(restoreMapper.findTemplateNameKeys(memberId));
        for (PublisherKeyRow row : restoreMapper.findPublisherKeys(memberId)) {
            e.publishers.putIfAbsent(row.getNameKey(), row);
        }
        return e;
    }

    /** 현재 계정의 이름 충돌 판단용 기존 데이터 */
    private static final class Existing {
        int presetCount;
        final Set<String> presetKeys = new HashSet<>();
        final Set<String> templateKeys = new HashSet<>();
        final Map<String, PublisherKeyRow> publishers = new HashMap<>();
    }

    /** 복원 한 번의 집계 */
    private static final class Run {
        final Long memberId;
        final Tally created = new Tally();
        final Tally skipped = new Tally();
        final BackupRestoreResult result = new BackupRestoreResult();

        Run(Long memberId) {
            this.memberId = memberId;
        }
    }
}
