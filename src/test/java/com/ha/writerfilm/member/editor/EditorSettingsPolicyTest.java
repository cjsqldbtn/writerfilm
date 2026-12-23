package com.ha.writerfilm.member.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;

class EditorSettingsPolicyTest {

    private static EditorSettings settings(String font, Integer size, String lh, Integer width, Integer delay) {
        return new EditorSettings(font, size, lh == null ? null : new BigDecimal(lh), width, delay);
    }

    @Test
    void defaultsArePreviousHardCodedValues() {
        EditorSettings d = EditorSettings.defaults();
        EditorSettings v = EditorSettingsPolicy.validate(d);
        assertEquals("SERIF", v.getFontFamily());
        assertEquals(16, v.getFontSize());
        assertEquals(new BigDecimal("1.90"), v.getLineHeight());
        assertEquals(740, v.getEditorWidth());
        assertEquals(1500, v.getAutosaveDelayMs());
    }

    @Test
    void normalizesFontAndLineHeight() {
        EditorSettings v = EditorSettingsPolicy.validate(settings(" serif ", 12, "1.234", 560, 500));
        assertEquals("SERIF", v.getFontFamily());
        assertEquals(new BigDecimal("1.23"), v.getLineHeight());
        v = EditorSettingsPolicy.validate(settings("mono", 28, "3", 1200, 10000));
        assertEquals("MONO", v.getFontFamily());
        assertEquals(new BigDecimal("3.00"), v.getLineHeight());
    }

    @Test
    void rejectsOutOfRangeValuesWith400() {
        assertBad(settings("COMIC", 16, "1.9", 740, 1500), "글꼴");
        assertBad(settings(null, 16, "1.9", 740, 1500), "글꼴");
        assertBad(settings("SANS", 11, "1.9", 740, 1500), "글자 크기");
        assertBad(settings("SANS", 29, "1.9", 740, 1500), "글자 크기");
        assertBad(settings("SANS", null, "1.9", 740, 1500), "글자 크기");
        assertBad(settings("SANS", 16, "1.19", 740, 1500), "줄 간격");
        assertBad(settings("SANS", 16, "3.01", 740, 1500), "줄 간격");
        assertBad(settings("SANS", 16, null, 740, 1500), "줄 간격");
        assertBad(settings("SANS", 16, "1.9", 559, 1500), "본문 폭");
        assertBad(settings("SANS", 16, "1.9", 1201, 1500), "본문 폭");
        assertBad(settings("SANS", 16, "1.9", 740, 499), "자동 저장");
        assertBad(settings("SANS", 16, "1.9", 740, 10001), "자동 저장");
        assertBad(settings("SANS", 16, "1.9", 740, null), "자동 저장");
        assertThrows(ApiException.class, () -> EditorSettingsPolicy.validate(null));
    }

    @Test
    void lineHeightRoundsBeforeRangeCheck() {
        // 1.195 → 1.20 (NUMBER(3,2) 저장 값 기준으로 판단)
        assertEquals(new BigDecimal("1.20"),
                EditorSettingsPolicy.validate(settings("SANS", 16, "1.195", 740, 1500)).getLineHeight());
    }

    private static void assertBad(EditorSettings s, String messagePart) {
        ApiException e = assertThrows(ApiException.class, () -> EditorSettingsPolicy.validate(s));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains(messagePart), e.getMessage());
    }
}
