package com.ha.writerfilm.character;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.character.dto.CharacterFieldDto;
import com.ha.writerfilm.character.dto.CharacterValueDto;
import com.ha.writerfilm.common.exception.ApiException;

/** v4.4 필수 속성 검사: 저장 후 상태 기준, 체크형 제외 */
class CharacterRequiredTest {

    private static CharacterFieldDto field(long id, String name, String type, boolean required) {
        CharacterFieldDto f = new CharacterFieldDto();
        f.setFieldId(id);
        f.setFieldName(name);
        f.setFieldType(type);
        f.setRequired(required);
        return f;
    }

    private static FieldValueRow existing(long fieldId, String value) {
        FieldValueRow r = new FieldValueRow();
        r.setFieldId(fieldId);
        r.setFieldValue(value);
        return r;
    }

    private final Map<Long, CharacterFieldDto> fields = new LinkedHashMap<>();

    {
        fields.put(1L, field(1, "성격", "TEXT", true));
        fields.put(2L, field(2, "소속", "SELECT", false));
        fields.put(3L, field(3, "생존", "CHECK", true));
    }

    @Test
    void missingRequiredValueRejectedWithFieldName() {
        ApiException e = assertThrows(ApiException.class,
                () -> CharacterServiceImpl.checkRequired(fields, List.of(new CharacterValueDto(2L, "A")), List.of()));
        assertTrue(e.getMessage().contains("성격"));
    }

    @Test
    void requiredSatisfiedByRequestValue() {
        assertDoesNotThrow(() -> CharacterServiceImpl.checkRequired(fields,
                List.of(new CharacterValueDto(1L, "차분함")), List.of()));
    }

    @Test
    void existingValueCountsWhenNotInRequest() {
        assertDoesNotThrow(() -> CharacterServiceImpl.checkRequired(fields, List.of(),
                List.of(existing(1L, "차분함"))));
    }

    @Test
    void clearingExistingRequiredValueRejected() {
        // 요청에서 null(삭제)로 보내면 기존 값이 있어도 비게 된다
        assertThrows(ApiException.class, () -> CharacterServiceImpl.checkRequired(fields,
                List.of(new CharacterValueDto(1L, null)), List.of(existing(1L, "차분함"))));
    }

    @Test
    void requiredCheckFieldMayBeUnchecked() {
        // 체크형은 '아니요'(값 없음)도 유효한 답
        assertDoesNotThrow(() -> CharacterServiceImpl.checkRequired(fields,
                List.of(new CharacterValueDto(1L, "x")), List.of()));
    }
}
