package com.ha.writerfilm.character;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.character.dto.CharacterSaveRequest;
import com.ha.writerfilm.character.dto.CharacterSummaryDto;
import com.ha.writerfilm.character.dto.TemplateFieldRequest;
import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;

class CharacterRulesTest {

    @Test
    void basicInfoValidation() {
        CharacterSaveRequest req = new CharacterSaveRequest();
        req.setName("  레온  ");
        req.setAge(27);
        req.setHeight(new BigDecimal("181.25"));
        CharacterSummaryDto row = CharacterServiceImpl.validBasic(req);
        assertEquals("레온", row.getName());
        assertEquals(new BigDecimal("181.3"), row.getHeight());
        assertNull(row.getWeight());

        req.setName(" ");
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBasic(req));
        req.setName("가".repeat(34)); // 102바이트 > 100
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBasic(req));
        req.setName("레온");
        req.setAge(-1);
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBasic(req));
        req.setAge(100000);
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBasic(req));
    }

    @Test
    void bodyRange() {
        assertEquals(new BigDecimal("9999.9"), CharacterServiceImpl.validBody(new BigDecimal("9999.94"), "키"));
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBody(new BigDecimal("9999.95"), "키"));
        assertThrows(ApiException.class, () -> CharacterServiceImpl.validBody(new BigDecimal("-0.1"), "키"));
    }

    @Test
    void fieldOrder() {
        assertDoesNotThrow(() -> FieldOrderValidator.validate(List.of(2L, 1L), List.of(1L, 2L)));
        assertDoesNotThrow(() -> FieldOrderValidator.validate(List.of(), List.of()));
        assertThrows(ApiException.class, () -> FieldOrderValidator.validate(List.of(1L), List.of(1L, 2L)));
        assertThrows(ApiException.class, () -> FieldOrderValidator.validate(List.of(1L, 1L), List.of(1L, 2L)));
        assertThrows(ApiException.class, () -> FieldOrderValidator.validate(List.of(1L, 3L), List.of(1L, 2L)));
    }

    @Test
    void templateFieldsValidation() {
        TemplateFieldRequest a = field("마나 서클", "select", List.of("1서클", "2서클"));
        TemplateFieldRequest b = field("소속", "TEXT", List.of("무시됨"));
        List<TemplateFieldRow> rows = CharacterTemplateServiceImpl.validFields(List.of(a, b));
        assertEquals("SELECT", rows.get(0).getFieldType());
        assertEquals("1서클\n2서클", rows.get(0).getOptionsData());
        assertNull(rows.get(1).getOptionsData());

        TemplateFieldRequest dup = field(" 소속 ", "TEXT", null);
        assertThrows(ApiException.class, () -> CharacterTemplateServiceImpl.validFields(List.of(b, dup)));
        TemplateFieldRequest noOptions = field("등급", "SELECT", null);
        assertThrows(ApiException.class, () -> CharacterTemplateServiceImpl.validFields(List.of(noOptions)));
        assertTrue(CharacterTemplateServiceImpl.validFields(null).isEmpty());
    }

    @Test
    void copyNameFitsByteLimit() {
        assertEquals("판타지 (복사본)", CharacterTemplateServiceImpl.fitWithSuffix("판타지", " (복사본)", 100));
        String longName = "가".repeat(33); // 99바이트
        String fitted = CharacterTemplateServiceImpl.fitWithSuffix(longName, " (복사본)", 100);
        assertTrue(ByteLength.fits(fitted, 100));
        assertTrue(fitted.endsWith(" (복사본)"));
    }

    private static TemplateFieldRequest field(String name, String type, List<String> options) {
        TemplateFieldRequest r = new TemplateFieldRequest();
        r.setFieldName(name);
        r.setFieldType(type);
        r.setOptions(options);
        return r;
    }
}
