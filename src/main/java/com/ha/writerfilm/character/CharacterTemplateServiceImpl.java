package com.ha.writerfilm.character;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.SaveLayoutRequest;
import com.ha.writerfilm.character.dto.TemplateDetailDto;
import com.ha.writerfilm.character.dto.TemplateFieldDto;
import com.ha.writerfilm.character.dto.TemplateFieldRequest;
import com.ha.writerfilm.character.dto.TemplateSaveRequest;
import com.ha.writerfilm.character.dto.TemplateSummaryDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.common.text.ByteLength;

@Service
public class CharacterTemplateServiceImpl implements CharacterTemplateService {
    /** CHARACTER_SHEET_TEMPLATE.TEMPLATE_NAME VARCHAR2(100) */
    static final int TEMPLATE_NAME_MAX_BYTES = 100;
    /** CHARACTER_SHEET_TEMPLATE.DESCRIPTION VARCHAR2(500) */
    static final int DESCRIPTION_MAX_BYTES = 500;
    /** CHARACTER_SHEET_TEMPLATE_FIELD.FIELD_NAME VARCHAR2(100) */
    static final int FIELD_NAME_MAX_BYTES = 100;
    /** CHARACTER_SHEET_TEMPLATE_FIELD.HELP_TEXT VARCHAR2(500) */
    static final int HELP_TEXT_MAX_BYTES = 500;
    static final int MAX_FIELDS = CharacterServiceImpl.MAX_FIELDS;
    private static final String COPY_SUFFIX = " (복사본)";

    private final CharacterTemplateMapper mapper;
    private final CharacterMapper characterMapper;
    private final NovelAccessValidator accessValidator;

    public CharacterTemplateServiceImpl(CharacterTemplateMapper mapper, CharacterMapper characterMapper,
            NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.characterMapper = characterMapper;
        this.accessValidator = accessValidator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TemplateSummaryDto> getTemplates(Long memberId) {
        return mapper.findTemplates(memberId);
    }

    @Override
    @Transactional(readOnly = true)
    public TemplateDetailDto getTemplate(Long memberId, Long templateId) {
        return toDetail(loadOwned(memberId, templateId));
    }

    @Override
    @Transactional
    public TemplateDetailDto createTemplate(Long memberId, TemplateSaveRequest request) {
        String name = CharacterText.required(request.getTemplateName(), TEMPLATE_NAME_MAX_BYTES, "양식명");
        String description = CharacterText.optional(request.getDescription(), DESCRIPTION_MAX_BYTES, "설명");
        List<TemplateFieldRow> fields = validFields(request.getFields());

        lockMember(memberId);
        checkNameUnique(memberId, name, null);
        Long templateId = insert(memberId, name, description, fields);
        return toDetail(mapper.findTemplate(memberId, templateId));
    }

    @Override
    @Transactional
    public TemplateDetailDto updateTemplate(Long memberId, Long templateId, TemplateSaveRequest request) {
        loadOwned(memberId, templateId);
        String name = CharacterText.required(request.getTemplateName(), TEMPLATE_NAME_MAX_BYTES, "양식명");
        String description = CharacterText.optional(request.getDescription(), DESCRIPTION_MAX_BYTES, "설명");
        List<TemplateFieldRow> fields = request.getFields() == null ? null : validFields(request.getFields());

        lockMember(memberId);
        checkNameUnique(memberId, name, templateId);
        if (mapper.updateTemplate(memberId, templateId, name, description) == 0) {
            throw ApiException.notFound("양식을 찾을 수 없습니다.");
        }
        if (fields != null) {
            // 양식 원본만 바뀐다. 이미 적용된 작품의 속성(CHARACTER_FIELD)은 소급 변경되지 않는다(설계서 5.8).
            mapper.deleteFields(templateId);
            insertFields(templateId, fields);
        }
        return toDetail(mapper.findTemplate(memberId, templateId));
    }

    @Override
    @Transactional
    public TemplateDetailDto copyTemplate(Long memberId, Long templateId) {
        TemplateSummaryDto source = loadOwned(memberId, templateId);
        List<TemplateFieldRow> fields = mapper.findFields(templateId);
        lockMember(memberId);
        String name = uniqueCopyName(memberId, source.getTemplateName());
        Long copiedId = insert(memberId, name, source.getDescription(), fields);
        return toDetail(mapper.findTemplate(memberId, copiedId));
    }

    @Override
    @Transactional
    public void deleteTemplate(Long memberId, Long templateId) {
        loadOwned(memberId, templateId);
        mapper.deleteTemplate(memberId, templateId);
    }

    /**
     * 작품 속성 구성(이름·타입·필수 여부·도움말·선택지, 표시 순서)을 양식으로 저장한다.
     */
    @Override
    @Transactional
    public TemplateDetailDto saveLayoutAsTemplate(Long memberId, Long novelId, SaveLayoutRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        String name = CharacterText.required(request.getTemplateName(), TEMPLATE_NAME_MAX_BYTES, "양식명");
        String description = CharacterText.optional(request.getDescription(), DESCRIPTION_MAX_BYTES, "설명");

        List<CharacterFieldDto> novelFields = characterMapper.findFields(novelId);
        if (novelFields.isEmpty()) {
            throw ApiException.badRequest("양식으로 저장할 속성이 없습니다. 먼저 속성을 추가해 주세요.");
        }
        List<TemplateFieldRow> fields = new ArrayList<>();
        for (CharacterFieldDto f : novelFields) {
            TemplateFieldRow row = new TemplateFieldRow();
            row.setFieldName(f.getFieldName());
            row.setFieldType(CharacterFieldType.fromStored(f.getFieldType()).name());
            row.setIsRequired(f.isRequired() ? 1 : 0);
            row.setHelpText(f.getHelpText());
            row.setOptionsData(f.optionsData());
            fields.add(row);
        }

        lockMember(memberId);
        checkNameUnique(memberId, name, null);
        Long templateId = insert(memberId, name, description, fields);
        return toDetail(mapper.findTemplate(memberId, templateId));
    }

    // ===================== 내부 =====================

    private TemplateSummaryDto loadOwned(Long memberId, Long templateId) {
        TemplateSummaryDto template = mapper.findTemplate(memberId, templateId);
        if (template == null) {
            throw ApiException.notFound("양식을 찾을 수 없습니다.");
        }
        return template;
    }

    private void lockMember(Long memberId) {
        if (mapper.lockMember(memberId) == null) {
            throw ApiException.notFound("회원 정보를 찾을 수 없습니다.");
        }
    }

    private void checkNameUnique(Long memberId, String name, Long excludeId) {
        if (mapper.countByName(memberId, name, excludeId) > 0) {
            throw ApiException.conflict("같은 이름의 양식이 이미 있습니다: " + name);
        }
    }

    private Long insert(Long memberId, String name, String description, List<TemplateFieldRow> fields) {
        TemplateInsertParam param = new TemplateInsertParam();
        param.setMemberId(memberId);
        param.setTemplateName(name);
        param.setDescription(description);
        mapper.insertTemplate(param);
        insertFields(param.getTemplateId(), fields);
        return param.getTemplateId();
    }

    private void insertFields(Long templateId, List<TemplateFieldRow> fields) {
        int order = 1;
        for (TemplateFieldRow f : fields) {
            TemplateFieldRow row = new TemplateFieldRow();
            row.setTemplateId(templateId);
            row.setFieldName(f.getFieldName());
            row.setFieldType(f.getFieldType());
            row.setIsRequired(f.getIsRequired() == null ? 0 : f.getIsRequired());
            row.setDisplayOrder(order++);
            row.setHelpText(f.getHelpText());
            row.setOptionsData(f.getOptionsData());
            mapper.insertField(row);
        }
    }

    /** 양식 항목 요청 검증. 목록 순서가 표시 순서가 된다. */
    static List<TemplateFieldRow> validFields(List<TemplateFieldRequest> requests) {
        List<TemplateFieldRow> rows = new ArrayList<>();
        if (requests == null) {
            return rows;
        }
        if (requests.size() > MAX_FIELDS) {
            throw ApiException.badRequest("양식 항목은 최대 " + MAX_FIELDS + "개까지 등록할 수 있습니다.");
        }
        Set<String> names = new HashSet<>();
        for (TemplateFieldRequest req : requests) {
            if (req == null) {
                throw ApiException.badRequest("양식 항목에 빈 값이 있습니다.");
            }
            String name = CharacterText.required(req.getFieldName(), FIELD_NAME_MAX_BYTES, "속성명");
            if (!names.add(CharacterText.nameKey(name))) {
                throw ApiException.badRequest("같은 이름의 속성이 중복되었습니다: " + name);
            }
            CharacterFieldType type = CharacterFieldType.parse(req.getFieldType());
            TemplateFieldRow row = new TemplateFieldRow();
            row.setFieldName(name);
            row.setFieldType(type.name());
            row.setIsRequired(Boolean.TRUE.equals(req.getRequired()) ? 1 : 0);
            row.setHelpText(CharacterText.optional(req.getHelpText(), HELP_TEXT_MAX_BYTES, "도움말"));
            row.setOptionsData(CharacterFieldOptions.serialize(CharacterFieldOptions.normalize(type, req.getOptions())));
            rows.add(row);
        }
        return rows;
    }

    /** '원본 (복사본)', '원본 (복사본 2)' … 중 아직 없는 이름. 길이 제한을 넘으면 원본 이름을 줄인다. */
    private String uniqueCopyName(Long memberId, String original) {
        for (int i = 1; i <= 100; i++) {
            String suffix = i == 1 ? COPY_SUFFIX : " (복사본 " + i + ")";
            String name = fitWithSuffix(original, suffix, TEMPLATE_NAME_MAX_BYTES);
            if (mapper.countByName(memberId, name, null) == 0) {
                return name;
            }
        }
        throw ApiException.conflict("복사본 이름을 정할 수 없습니다. 기존 복사본의 이름을 바꾼 뒤 다시 시도해 주세요.");
    }

    static String fitWithSuffix(String base, String suffix, int maxBytes) {
        String b = base == null ? "" : base.strip();
        while (!b.isEmpty() && !ByteLength.fits(b + suffix, maxBytes)) {
            b = b.substring(0, b.offsetByCodePoints(b.length(), -1)).stripTrailing();
        }
        return b + suffix;
    }

    private TemplateDetailDto toDetail(TemplateSummaryDto t) {
        if (t == null) {
            throw ApiException.notFound("양식을 찾을 수 없습니다.");
        }
        TemplateDetailDto d = new TemplateDetailDto();
        d.setTemplateId(t.getTemplateId());
        d.setTemplateName(t.getTemplateName());
        d.setDescription(t.getDescription());
        d.setFieldCount(t.getFieldCount());
        d.setCreatedAt(t.getCreatedAt());
        d.setUpdatedAt(t.getUpdatedAt());
        for (TemplateFieldRow row : mapper.findFields(t.getTemplateId())) {
            TemplateFieldDto f = new TemplateFieldDto();
            f.setTemplateFieldId(row.getTemplateFieldId());
            f.setFieldName(row.getFieldName());
            f.setFieldType(CharacterFieldType.fromStored(row.getFieldType()).name());
            f.setRequired(row.getIsRequired() != null && row.getIsRequired() == 1);
            f.setDisplayOrder(row.getDisplayOrder());
            f.setHelpText(row.getHelpText());
            f.setOptions(CharacterFieldOptions.parse(row.getOptionsData()));
            d.getFields().add(f);
        }
        d.setFieldCount(d.getFields().size());
        return d;
    }
}
