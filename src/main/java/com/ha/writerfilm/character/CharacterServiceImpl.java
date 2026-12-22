package com.ha.writerfilm.character;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.character.dto.ApplyTemplateResult;
import com.ha.writerfilm.character.dto.CharacterDetailDto;
import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.CharacterFieldRequest;
import com.ha.writerfilm.character.dto.CharacterSaveRequest;
import com.ha.writerfilm.character.dto.CharacterSummaryDto;
import com.ha.writerfilm.character.dto.CharacterValueDto;
import com.ha.writerfilm.character.dto.TemplateSummaryDto;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.order.OrderListValidator;
import com.ha.writerfilm.common.security.NovelAccessValidator;

@Service
public class CharacterServiceImpl implements CharacterService {
    /** CHARACTER.NAME VARCHAR2(100) */
    static final int NAME_MAX_BYTES = 100;
    /** CHARACTER_FIELD.FIELD_NAME VARCHAR2(100) */
    static final int FIELD_NAME_MAX_BYTES = 100;
    /** 작품당 속성 수 상한 */
    static final int MAX_FIELDS = 100;
    /** CHARACTER_FIELD.HELP_TEXT VARCHAR2(500) */
    static final int HELP_TEXT_MAX_BYTES = 500;
    /** CHARACTER.AGE NUMBER(5) */
    static final int AGE_MAX = 99999;
    /** CHARACTER.HEIGHT / WEIGHT NUMBER(5,1) */
    static final BigDecimal BODY_MAX = new BigDecimal("9999.9");

    private final CharacterMapper mapper;
    private final CharacterTemplateMapper templateMapper;
    private final NovelAccessValidator accessValidator;

    public CharacterServiceImpl(CharacterMapper mapper, CharacterTemplateMapper templateMapper,
            NovelAccessValidator accessValidator) {
        this.mapper = mapper;
        this.templateMapper = templateMapper;
        this.accessValidator = accessValidator;
    }

    // ===================== 캐릭터 =====================

    @Override
    @Transactional(readOnly = true)
    public List<CharacterSummaryDto> getCharacters(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return mapper.findCharacters(novelId);
    }

    @Override
    @Transactional
    public List<CharacterSummaryDto> reorderCharacters(Long memberId, Long novelId, List<Long> characterIds) {
        accessValidator.checkOwner(memberId, novelId);
        lockNovel(novelId);
        List<Long> existing = mapper.findCharacters(novelId).stream().map(CharacterSummaryDto::getCharacterId).toList();
        OrderListValidator.validate(characterIds, existing, "characterIds", "해당 작품의 전체 캐릭터 목록");
        for (int i = 0; i < characterIds.size(); i++) {
            mapper.updateCharacterOrder(novelId, characterIds.get(i), i + 1);
        }
        return mapper.findCharacters(novelId);
    }

    @Override
    @Transactional(readOnly = true)
    public CharacterDetailDto getCharacter(Long memberId, Long characterId) {
        CharacterSummaryDto character = loadOwnedCharacter(memberId, characterId);
        return toDetail(character);
    }

    @Override
    @Transactional
    public CharacterDetailDto createCharacter(Long memberId, Long novelId, CharacterSaveRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        CharacterSummaryDto row = validBasic(request);
        row.setNovelId(novelId);
        lockNovel(novelId); // 속성 정의 변경(타입 변경·삭제)과 값 저장을 직렬화
        Map<Long, CharacterFieldDto> fields = fieldMap(novelId);
        List<CharacterValueDto> values = validValues(request.getValues(), fields);
        checkRequired(fields, values, List.of());
        mapper.insertCharacter(row);
        saveValues(row.getCharacterId(), values);
        return toDetail(mapper.findCharacter(row.getCharacterId()));
    }

    @Override
    @Transactional
    public CharacterDetailDto updateCharacter(Long memberId, Long characterId, CharacterSaveRequest request) {
        CharacterSummaryDto current = loadOwnedCharacter(memberId, characterId);
        CharacterSummaryDto row = validBasic(request);
        row.setCharacterId(characterId);
        row.setNovelId(current.getNovelId());
        lockNovel(current.getNovelId());
        Map<Long, CharacterFieldDto> fields = fieldMap(current.getNovelId());
        List<CharacterValueDto> values = validValues(request.getValues(), fields);
        if (values != null) {
            checkRequired(fields, values, mapper.findValuesByCharacter(characterId));
        }
        if (mapper.updateCharacter(row) == 0) {
            throw ApiException.notFound("캐릭터를 찾을 수 없습니다.");
        }
        saveValues(characterId, values);
        return toDetail(mapper.findCharacter(characterId));
    }

    @Override
    @Transactional
    public void deleteCharacter(Long memberId, Long characterId) {
        loadOwnedCharacter(memberId, characterId);
        mapper.deleteCharacter(characterId);
    }

    // ===================== 속성 정의 =====================

    @Override
    @Transactional(readOnly = true)
    public List<CharacterFieldDto> getFields(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        return mapper.findFields(novelId);
    }

    @Override
    @Transactional
    public CharacterFieldDto createField(Long memberId, Long novelId, CharacterFieldRequest request) {
        accessValidator.checkOwner(memberId, novelId);
        String name = CharacterText.required(request.getFieldName(), FIELD_NAME_MAX_BYTES, "속성명");
        CharacterFieldType type = CharacterFieldType.parse(request.getFieldType());
        String helpText = CharacterText.optional(request.getHelpText(), HELP_TEXT_MAX_BYTES, "도움말");
        String optionsData = CharacterFieldOptions.serialize(CharacterFieldOptions.normalize(type, request.getOptions()));

        lockNovel(novelId);
        List<CharacterFieldDto> existing = mapper.findFields(novelId);
        if (existing.size() >= MAX_FIELDS) {
            throw ApiException.badRequest("속성은 작품당 최대 " + MAX_FIELDS + "개까지 추가할 수 있습니다.");
        }
        checkNameUnique(existing, name, null);

        CharacterFieldDto row = new CharacterFieldDto();
        row.setNovelId(novelId);
        row.setFieldName(name);
        row.setFieldType(type.name());
        row.setRequired(Boolean.TRUE.equals(request.getRequired()));
        row.setHelpText(helpText);
        row.setOptionsData(optionsData);
        row.setDisplayOrder(mapper.nextDisplayOrder(novelId));
        mapper.insertField(row);
        return mapper.findField(row.getFieldId());
    }

    /**
     * 속성명·타입·필수 여부·도움말·선택지 수정. 값이 입력된 속성의 타입이나 선택지를 바꾸면 confirm=true일 때만
     * 진행하고(아니면 409로 영향 범위 안내), 새 타입·선택지에 맞게 변환할 수 없는 기존 값은 삭제한다(설계서 5.8).
     */
    @Override
    @Transactional
    public CharacterFieldDto updateField(Long memberId, Long fieldId, CharacterFieldRequest request) {
        CharacterFieldDto field = loadOwnedField(memberId, fieldId);
        String name = CharacterText.required(request.getFieldName(), FIELD_NAME_MAX_BYTES, "속성명");
        CharacterFieldType newType = CharacterFieldType.parse(request.getFieldType());
        String helpText = CharacterText.optional(request.getHelpText(), HELP_TEXT_MAX_BYTES, "도움말");
        List<String> options = CharacterFieldOptions.normalize(newType, request.getOptions());

        lockNovel(field.getNovelId());
        List<CharacterFieldDto> existing = mapper.findFields(field.getNovelId());
        checkNameUnique(existing, name, fieldId);

        CharacterFieldDto latest = mapper.findField(fieldId);
        if (latest == null) {
            throw ApiException.notFound("속성을 찾을 수 없습니다.");
        }
        boolean typeChanged = !newType.name().equals(latest.getFieldType());
        boolean optionsChanged = newType == CharacterFieldType.SELECT && !options.equals(latest.getOptions());
        int valueCount = latest.getValueCount() == null ? 0 : latest.getValueCount();
        if ((typeChanged || optionsChanged) && valueCount > 0 && !Boolean.TRUE.equals(request.getConfirm())) {
            throw ApiException.conflict("이 속성에 값이 입력된 캐릭터가 " + valueCount + "명 있습니다. "
                    + (typeChanged ? "입력 타입" : "선택지") + "을 바꾸면 맞지 않는 값은 삭제됩니다.");
        }

        mapper.updateField(fieldId, name, newType.name(), Boolean.TRUE.equals(request.getRequired()), helpText,
                CharacterFieldOptions.serialize(options));
        if ((typeChanged || optionsChanged) && valueCount > 0) {
            for (FieldValueRow value : mapper.findValuesByField(fieldId)) {
                String converted = CharacterFieldValueValidator.convertOrNull(newType, options,
                        value.getFieldValue());
                if (converted == null) {
                    mapper.deleteValueById(value.getValueId());
                } else if (!converted.equals(value.getFieldValue())) {
                    mapper.updateValueById(value.getValueId(), converted);
                }
            }
        }
        return mapper.findField(fieldId);
    }

    /** 속성 삭제. 캐릭터별 값도 함께 삭제된다(FK CASCADE). 화면은 valueCount로 영향 범위를 안내한다. */
    @Override
    @Transactional
    public void deleteField(Long memberId, Long fieldId) {
        CharacterFieldDto field = loadOwnedField(memberId, fieldId);
        lockNovel(field.getNovelId());
        mapper.deleteField(fieldId);
    }

    @Override
    @Transactional
    public List<CharacterFieldDto> reorderFields(Long memberId, Long novelId, List<Long> fieldIds) {
        accessValidator.checkOwner(memberId, novelId);
        lockNovel(novelId);
        List<CharacterFieldDto> existing = mapper.findFields(novelId);
        FieldOrderValidator.validate(fieldIds, existing.stream().map(CharacterFieldDto::getFieldId).toList());
        for (int i = 0; i < fieldIds.size(); i++) {
            mapper.updateDisplayOrder(novelId, fieldIds.get(i), i + 1);
        }
        return mapper.findFields(novelId);
    }

    @Override
    @Transactional
    public ApplyTemplateResult applyTemplate(Long memberId, Long novelId, Long templateId) {
        accessValidator.checkOwner(memberId, novelId);
        if (templateId == null) {
            throw ApiException.badRequest("적용할 양식을 선택해 주세요.");
        }
        TemplateSummaryDto template = templateMapper.findTemplate(memberId, templateId);
        if (template == null) {
            throw ApiException.notFound("양식을 찾을 수 없습니다.");
        }
        List<TemplateFieldRow> templateFields = templateMapper.findFields(templateId);

        lockNovel(novelId);
        List<CharacterFieldDto> existing = mapper.findFields(novelId);
        Set<String> names = new HashSet<>();
        existing.forEach(f -> names.add(CharacterText.nameKey(f.getFieldName())));

        List<String> skipped = new ArrayList<>();
        int added = 0;
        int nextOrder = mapper.nextDisplayOrder(novelId);
        for (TemplateFieldRow tf : templateFields) {
            if (!names.add(CharacterText.nameKey(tf.getFieldName()))) {
                skipped.add(tf.getFieldName());
                continue;
            }
            if (existing.size() + added >= MAX_FIELDS) {
                throw ApiException.badRequest("속성은 작품당 최대 " + MAX_FIELDS + "개까지 추가할 수 있습니다.");
            }
            CharacterFieldDto row = new CharacterFieldDto();
            row.setNovelId(novelId);
            row.setFieldName(tf.getFieldName());
            row.setFieldType(CharacterFieldType.fromStored(tf.getFieldType()).name());
            row.setRequired(tf.getIsRequired() != null && tf.getIsRequired() == 1);
            row.setHelpText(tf.getHelpText());
            row.setOptionsData(tf.getOptionsData());
            row.setSourceTemplateId(templateId);
            row.setDisplayOrder(nextOrder++);
            mapper.insertField(row);
            added++;
        }
        return new ApplyTemplateResult(added, skipped, mapper.findFields(novelId));
    }

    // ===================== 내부 =====================

    private void lockNovel(Long novelId) {
        if (mapper.lockNovel(novelId) == null) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
    }

    private CharacterSummaryDto loadOwnedCharacter(Long memberId, Long characterId) {
        CharacterSummaryDto character = mapper.findCharacter(characterId);
        if (character == null) {
            throw ApiException.notFound("캐릭터를 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, character.getNovelId());
        return character;
    }

    private CharacterFieldDto loadOwnedField(Long memberId, Long fieldId) {
        CharacterFieldDto field = mapper.findField(fieldId);
        // NOVEL_ID가 NULL인 공용 행은 이 API에서 다루지 않는다
        if (field == null || field.getNovelId() == null) {
            throw ApiException.notFound("속성을 찾을 수 없습니다.");
        }
        accessValidator.checkOwner(memberId, field.getNovelId());
        return field;
    }

    private static void checkNameUnique(List<CharacterFieldDto> existing, String name, Long excludeId) {
        String key = CharacterText.nameKey(name);
        for (CharacterFieldDto f : existing) {
            if (!f.getFieldId().equals(excludeId) && CharacterText.nameKey(f.getFieldName()).equals(key)) {
                throw ApiException.conflict("같은 이름의 속성이 이미 있습니다: " + f.getFieldName());
            }
        }
    }

    private Map<Long, CharacterFieldDto> fieldMap(Long novelId) {
        Map<Long, CharacterFieldDto> map = new LinkedHashMap<>();
        for (CharacterFieldDto f : mapper.findFields(novelId)) {
            map.put(f.getFieldId(), f);
        }
        return map;
    }

    static CharacterSummaryDto validBasic(CharacterSaveRequest request) {
        CharacterSummaryDto row = new CharacterSummaryDto();
        row.setName(CharacterText.required(request.getName(), NAME_MAX_BYTES, "캐릭터 이름"));
        Integer age = request.getAge();
        if (age != null && (age < 0 || age > AGE_MAX)) {
            throw ApiException.badRequest("나이는 0~" + AGE_MAX + " 사이로 입력해 주세요.");
        }
        row.setAge(age);
        row.setHeight(validBody(request.getHeight(), "키"));
        row.setWeight(validBody(request.getWeight(), "몸무게"));
        return row;
    }

    /** NUMBER(5,1): 0 이상 9999.9 이하, 소수 첫째 자리까지 반올림 */
    static BigDecimal validBody(BigDecimal value, String label) {
        if (value == null) {
            return null;
        }
        BigDecimal rounded = value.setScale(1, RoundingMode.HALF_UP);
        if (rounded.signum() < 0 || rounded.compareTo(BODY_MAX) > 0) {
            throw ApiException.badRequest(label + "은(는) 0~" + BODY_MAX.toPlainString() + " 사이로 입력해 주세요.");
        }
        return rounded;
    }

    /** 요청 값을 검증·정규화한다. null이면 값을 바꾸지 않는다(null 반환). */
    private static List<CharacterValueDto> validValues(List<CharacterValueDto> values,
            Map<Long, CharacterFieldDto> fields) {
        if (values == null) {
            return null;
        }
        Set<Long> seen = new HashSet<>();
        List<CharacterValueDto> result = new ArrayList<>();
        for (CharacterValueDto v : values) {
            if (v == null || v.getFieldId() == null) {
                throw ApiException.badRequest("속성 ID가 필요합니다.");
            }
            CharacterFieldDto field = fields.get(v.getFieldId());
            if (field == null) {
                throw ApiException.badRequest("이 작품의 속성이 아닙니다: " + v.getFieldId());
            }
            if (!seen.add(v.getFieldId())) {
                throw ApiException.badRequest("같은 속성 값이 중복되었습니다: " + field.getFieldName());
            }
            String normalized = CharacterFieldValueValidator.normalize(field.getFieldName(),
                    CharacterFieldType.fromStored(field.getFieldType()), field.getOptions(), v.getValue());
            result.add(new CharacterValueDto(v.getFieldId(), normalized));
        }
        return result;
    }

    /**
     * 저장 후 상태에서 필수 속성이 모두 채워져 있는지 검사한다. 요청에 없는 속성은 기존 값을 유지하므로 기존 값으로 판단한다.
     * 체크형은 체크 해제(값 없음)도 유효한 답이라 필수 검사에서 제외한다.
     */
    static void checkRequired(Map<Long, CharacterFieldDto> fields, List<CharacterValueDto> values,
            List<FieldValueRow> existing) {
        Map<Long, String> after = new LinkedHashMap<>();
        for (FieldValueRow row : existing) {
            after.put(row.getFieldId(), row.getFieldValue());
        }
        for (CharacterValueDto v : values) {
            after.put(v.getFieldId(), v.getValue());
        }
        List<String> missing = new ArrayList<>();
        for (CharacterFieldDto f : fields.values()) {
            if (f.isRequired() && CharacterFieldType.fromStored(f.getFieldType()) != CharacterFieldType.CHECK) {
                String value = after.get(f.getFieldId());
                if (value == null || value.isBlank()) {
                    missing.add(f.getFieldName());
                }
            }
        }
        if (!missing.isEmpty()) {
            throw ApiException.badRequest("필수 항목을 입력해 주세요: " + String.join(", ", missing));
        }
    }

    private void saveValues(Long characterId, List<CharacterValueDto> values) {
        if (values == null) {
            return;
        }
        for (CharacterValueDto v : values) {
            if (v.getValue() == null) {
                mapper.deleteValue(characterId, v.getFieldId());
            } else if (mapper.updateValue(characterId, v.getFieldId(), v.getValue()) == 0) {
                mapper.insertValue(characterId, v.getFieldId(), v.getValue());
            }
        }
    }

    private CharacterDetailDto toDetail(CharacterSummaryDto c) {
        if (c == null) {
            throw ApiException.notFound("캐릭터를 찾을 수 없습니다.");
        }
        CharacterDetailDto d = new CharacterDetailDto();
        d.setCharacterId(c.getCharacterId());
        d.setNovelId(c.getNovelId());
        d.setName(c.getName());
        d.setAge(c.getAge());
        d.setHeight(c.getHeight());
        d.setWeight(c.getWeight());
        for (FieldValueRow row : mapper.findValuesByCharacter(c.getCharacterId())) {
            d.getValues().add(new CharacterValueDto(row.getFieldId(), row.getFieldValue()));
        }
        return d;
    }
}
