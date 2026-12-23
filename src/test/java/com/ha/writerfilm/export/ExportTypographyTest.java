package com.ha.writerfilm.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.export.dto.ExportRequest;

class ExportTypographyTest {

    private static ExportOptions options(String format, Consumer<ExportRequest> customizer) {
        ExportRequest r = new ExportRequest();
        r.setFormat(format);
        customizer.accept(r);
        return ExportOptions.from(r);
    }

    private static void assertBadRequest(Consumer<ExportRequest> customizer) {
        for (String format : new String[] { "DOCX", "PDF" }) {
            ApiException e = assertThrows(ApiException.class, () -> options(format, customizer));
            assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        }
    }

    @Test
    void defaults() {
        ExportTypography t = options("PDF", r -> {
        }).typography();
        assertEquals(ExportFontFamily.SANS, t.fontFamily());
        assertEquals(11.0, t.fontSize());
        assertEquals(1.6, t.lineSpacing());
        assertEquals(20, t.marginTop());
        assertEquals(20, t.marginBottom());
        assertEquals(20, t.marginLeft());
        assertEquals(20, t.marginRight());
    }

    @Test
    void explicitValuesAndRounding() {
        ExportTypography t = options("docx", r -> {
            r.setFontFamily(" serif ");
            r.setFontSize(10.3);
            r.setLineSpacing(1.83);
            r.setMargin(15);
            r.setMarginRight(40);
        }).typography();
        assertEquals(ExportFontFamily.SERIF, t.fontFamily());
        assertEquals(10.5, t.fontSize());
        assertEquals(1.85, t.lineSpacing(), 1e-9);
        assertEquals(15, t.marginTop());
        assertEquals(15, t.marginLeft());
        assertEquals(40, t.marginRight());

        ExportTypography edges = options("PDF", r -> {
            r.setFontSize(8.0);
            r.setLineSpacing(3.0);
            r.setMargin(5);
            r.setMarginTop(50);
        }).typography();
        assertEquals(8.0, edges.fontSize());
        assertEquals(3.0, edges.lineSpacing());
        assertEquals(5, edges.marginBottom());
        assertEquals(50, edges.marginTop());
    }

    @Test
    void rejectsOutOfRange() {
        assertBadRequest(r -> r.setFontSize(7.9));
        assertBadRequest(r -> r.setFontSize(20.5));
        assertBadRequest(r -> r.setFontSize(Double.NaN));
        assertBadRequest(r -> r.setLineSpacing(0.9));
        assertBadRequest(r -> r.setLineSpacing(3.1));
        assertBadRequest(r -> r.setMargin(4));
        assertBadRequest(r -> r.setMargin(51));
        assertBadRequest(r -> r.setMarginLeft(0));
        assertBadRequest(r -> r.setMarginBottom(-10));
        assertBadRequest(r -> r.setFontFamily("comic"));
    }

    @Test
    void txtIgnoresTypography() {
        ExportOptions o = options("TXT", r -> {
            r.setFontSize(99.0);
            r.setMargin(0);
            r.setFontFamily("comic");
        });
        assertSame(ExportTypography.DEFAULT, o.typography());
    }
}
