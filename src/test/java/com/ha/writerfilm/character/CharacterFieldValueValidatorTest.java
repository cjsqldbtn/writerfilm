package com.ha.writerfilm.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class CharacterFieldValueValidatorTest {

    private static String norm(CharacterFieldType type, String raw) {
        return CharacterFieldValueValidator.normalize("항목", type, List.of(), raw);
    }

    @Test
    void blankIsNoValue() {
        for (CharacterFieldType type : CharacterFieldType.values()) {
            assertNull(norm(type, null));
            assertNull(norm(type, "   "));
        }
    }

    @Test
    void textIsTrimmedSingleLine() {
        assertEquals("마탑주", norm(CharacterFieldType.TEXT, "  마탑주 "));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.TEXT, "첫 줄\n둘째 줄"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.TEXT, "가".repeat(1001)));
        assertEquals("가".repeat(1000), norm(CharacterFieldType.TEXT, "가".repeat(1000)));
    }

    @Test
    void textareaKeepsLinesAndNormalizesBreaks() {
        assertEquals("  첫 줄\n둘째 줄", norm(CharacterFieldType.TEXTAREA, "  첫 줄\r\n둘째 줄\n\n"));
    }

    @Test
    void numberNormalization() {
        assertEquals("1000", norm(CharacterFieldType.NUMBER, "1,000"));
        assertEquals("12.5", norm(CharacterFieldType.NUMBER, " 12.50 "));
        assertEquals("0", norm(CharacterFieldType.NUMBER, "-0.000"));
        assertEquals("-3", norm(CharacterFieldType.NUMBER, "-3"));
        assertEquals("100", norm(CharacterFieldType.NUMBER, "+100"));
        assertEquals("0.5", norm(CharacterFieldType.NUMBER, ".5"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.NUMBER, "1e5"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.NUMBER, "열둘"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.NUMBER, "NaN"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.NUMBER, "1".repeat(41)));
    }

    @Test
    void dateMustBeIso() {
        assertEquals("2026-02-28", norm(CharacterFieldType.DATE, " 2026-02-28 "));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.DATE, "2026-02-30"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.DATE, "2026/02/28"));
    }

    @Test
    void selectWithOptions() {
        List<String> options = List.of("1서클", "2서클");
        assertEquals("2서클",
                CharacterFieldValueValidator.normalize("등급", CharacterFieldType.SELECT, options, " 2서클 "));
        assertThrows(ApiException.class,
                () -> CharacterFieldValueValidator.normalize("등급", CharacterFieldType.SELECT, options, "9서클"));
    }

    @Test
    void selectWithoutOptionsIsFreeSingleLine() {
        assertEquals("상급", norm(CharacterFieldType.SELECT, "상급"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.SELECT, "a\nb"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.SELECT, "가".repeat(101)));
    }

    @Test
    void checkValues() {
        assertEquals("true", norm(CharacterFieldType.CHECK, "TRUE"));
        assertEquals("true", norm(CharacterFieldType.CHECK, "1"));
        assertNull(norm(CharacterFieldType.CHECK, "false"));
        assertNull(norm(CharacterFieldType.CHECK, "0"));
        assertThrows(ApiException.class, () -> norm(CharacterFieldType.CHECK, "maybe"));
    }

    @Test
    void convertOrNullDropsIncompatibleValues() {
        assertEquals("170", CharacterFieldValueValidator.convertOrNull(CharacterFieldType.NUMBER, List.of(), "170"));
        assertNull(CharacterFieldValueValidator.convertOrNull(CharacterFieldType.NUMBER, List.of(), "키 큼"));
        assertNull(CharacterFieldValueValidator.convertOrNull(CharacterFieldType.TEXT, List.of(), "a\nb"));
        assertEquals("a\nb", CharacterFieldValueValidator.convertOrNull(CharacterFieldType.TEXTAREA, List.of(), "a\nb"));
    }

    @Test
    void fieldTypeParsing() {
        assertEquals(CharacterFieldType.TEXTAREA, CharacterFieldType.parse(" textarea "));
        assertThrows(ApiException.class, () -> CharacterFieldType.parse("RADIO"));
        assertThrows(ApiException.class, () -> CharacterFieldType.parse(null));
        assertEquals(CharacterFieldType.TEXT, CharacterFieldType.fromStored("LEGACY"));
    }
}
