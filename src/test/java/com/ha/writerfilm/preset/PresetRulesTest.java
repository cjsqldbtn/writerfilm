package com.ha.writerfilm.preset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.preset.dto.PresetRequest;

class PresetRulesTest {

    private static PresetRequest valid() {
        PresetRequest r = new PresetRequest();
        r.setPlatformName(" 카카오페이지 ");
        r.setViewportWidthPx(375);
        r.setFontFamily(" Noto Sans KR ");
        r.setFontSizePx(new BigDecimal("16"));
        r.setLineHeight(new BigDecimal("1.8"));
        r.setParagraphGapPx(16);
        r.setIndentPx(0);
        r.setPaddingXPx(20);
        r.setThemeMode("sepia");
        return r;
    }

    private static void assertBadRequest(PresetRequest r) {
        ApiException e = assertThrows(ApiException.class, () -> PresetRules.validate(r));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void validRequestIsNormalized() {
        PresetRow row = PresetRules.validate(valid());
        assertEquals("카카오페이지", row.getPlatformName());
        assertEquals("Noto Sans KR", row.getFontFamily());
        assertEquals(new BigDecimal("16.0"), row.getFontSizePx());
        assertEquals(new BigDecimal("1.80"), row.getLineHeight());
        assertEquals("SEPIA", row.getThemeMode());
        assertEquals(375, row.getViewportWidthPx());
    }

    @Test
    void decimalsAreRoundedToColumnScale() {
        PresetRequest r = valid();
        r.setFontSizePx(new BigDecimal("15.55"));
        r.setLineHeight(new BigDecimal("1.755"));
        PresetRow row = PresetRules.validate(r);
        assertEquals(new BigDecimal("15.6"), row.getFontSizePx());
        assertEquals(new BigDecimal("1.76"), row.getLineHeight());
    }

    @Test
    void nameRules() {
        PresetRequest blank = valid();
        blank.setPlatformName("   ");
        assertBadRequest(blank);

        PresetRequest none = valid();
        none.setPlatformName(null);
        assertBadRequest(none);

        PresetRequest multiLine = valid();
        multiLine.setPlatformName("a\nb");
        assertBadRequest(multiLine);

        // 한글 33자 = 99바이트 통과, 34자 = 102바이트 거부
        assertEquals("가".repeat(33), PresetRules.platformName("가".repeat(33)));
        PresetRequest tooLong = valid();
        tooLong.setPlatformName("가".repeat(34));
        assertBadRequest(tooLong);
        assertEquals("a".repeat(100), PresetRules.platformName("a".repeat(100)));
    }

    @Test
    void widthRange() {
        assertEquals(280, PresetRules.intRange(280, PresetRules.WIDTH_MIN, PresetRules.WIDTH_MAX, "w", "px"));
        assertEquals(800, PresetRules.intRange(800, PresetRules.WIDTH_MIN, PresetRules.WIDTH_MAX, "w", "px"));
        for (Integer bad : new Integer[] { 279, 801, null }) {
            PresetRequest r = valid();
            r.setViewportWidthPx(bad);
            assertBadRequest(r);
        }
    }

    @Test
    void fontSizeRange() {
        for (String ok : new String[] { "10", "30", "10.0", "29.96" }) {
            PresetRequest r = valid();
            r.setFontSizePx(new BigDecimal(ok));
            PresetRules.validate(r);
        }
        for (String bad : new String[] { "9.9", "30.1", "9.94" }) {
            PresetRequest r = valid();
            r.setFontSizePx(new BigDecimal(bad));
            assertBadRequest(r);
        }
        PresetRequest none = valid();
        none.setFontSizePx(null);
        assertBadRequest(none);
    }

    @Test
    void lineHeightRange() {
        for (String ok : new String[] { "1", "3", "1.0", "2.999" }) {
            PresetRequest r = valid();
            r.setLineHeight(new BigDecimal(ok));
            PresetRules.validate(r);
        }
        for (String bad : new String[] { "0.99", "3.01", "0.994" }) {
            PresetRequest r = valid();
            r.setLineHeight(new BigDecimal(bad));
            assertBadRequest(r);
        }
    }

    @Test
    void spacingRanges() {
        for (Integer bad : new Integer[] { -1, 101, null }) {
            PresetRequest gap = valid();
            gap.setParagraphGapPx(bad);
            assertBadRequest(gap);
            PresetRequest indent = valid();
            indent.setIndentPx(bad);
            assertBadRequest(indent);
            PresetRequest padding = valid();
            padding.setPaddingXPx(bad);
            assertBadRequest(padding);
        }
        PresetRequest edges = valid();
        edges.setParagraphGapPx(0);
        edges.setIndentPx(100);
        edges.setPaddingXPx(100);
        PresetRow row = PresetRules.validate(edges);
        assertEquals(0, row.getParagraphGapPx());
        assertEquals(100, row.getIndentPx());
    }

    @Test
    void themeRules() {
        assertEquals("LIGHT", PresetRules.theme(" light "));
        assertEquals("DARK", PresetRules.theme("DARK"));
        for (String bad : new String[] { null, "", "BLUE" }) {
            PresetRequest r = valid();
            r.setThemeMode(bad);
            assertBadRequest(r);
        }
    }

    @Test
    void fontFamilyRules() {
        assertEquals(PresetRules.DEFAULT_FONT_FAMILY, PresetRules.fontFamily(null));
        assertEquals(PresetRules.DEFAULT_FONT_FAMILY, PresetRules.fontFamily("  "));
        assertEquals("'Noto Serif KR', serif", PresetRules.fontFamily("'Noto Serif KR', serif"));
        for (String bad : new String[] { "Arial; color: red", "a{b}", "<script>", "a\\b", "a\nb",
                "a".repeat(101) }) {
            assertThrows(ApiException.class, () -> PresetRules.fontFamily(bad), bad);
        }
    }

    @Test
    void nameKeyIgnoresCaseAndSpaces() {
        assertEquals(PresetRules.nameKey(" Ridi "), PresetRules.nameKey("RIDI"));
        assertEquals("", PresetRules.nameKey(null));
    }

    @Test
    void nullRequestRejected() {
        assertThrows(ApiException.class, () -> PresetRules.validate(null));
    }

    @Test
    void defaultsPassValidationAndHaveUniqueNames() {
        List<PresetRow> rows = PresetDefaults.rows();
        assertTrue(rows.size() >= 1 && rows.size() <= PresetRules.MAX_PRESETS_PER_MEMBER);
        Set<String> keys = new HashSet<>();
        for (PresetRow d : rows) {
            PresetRequest r = new PresetRequest();
            r.setPlatformName(d.getPlatformName());
            r.setViewportWidthPx(d.getViewportWidthPx());
            r.setFontFamily(d.getFontFamily());
            r.setFontSizePx(d.getFontSizePx());
            r.setLineHeight(d.getLineHeight());
            r.setParagraphGapPx(d.getParagraphGapPx());
            r.setIndentPx(d.getIndentPx());
            r.setPaddingXPx(d.getPaddingXPx());
            r.setThemeMode(d.getThemeMode());
            PresetRow v = PresetRules.validate(r);
            assertEquals(d.getFontSizePx(), v.getFontSizePx());
            assertEquals(d.getLineHeight(), v.getLineHeight());
            assertTrue(keys.add(PresetRules.nameKey(d.getPlatformName())));
        }
    }
}
