package com.ha.writerfilm.export;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.export.dto.ExportRequest;

/**
 * DOCX/PDF 조판 옵션 (설계서 5.14 "글꼴 및 글자 크기, 줄 간격, 페이지 여백"). TXT는 사용하지 않는다. 용지는 A4 고정.
 *
 * @param fontSize    글자 크기 pt (8~20, 0.5pt 단위로 반올림)
 * @param lineSpacing 줄 간격 배수 (1.0~3.0, 0.05 단위로 반올림)
 * @param marginTop   위 여백 mm (5~50), 나머지도 같음
 */
public record ExportTypography(ExportFontFamily fontFamily, double fontSize, double lineSpacing, int marginTop,
        int marginBottom, int marginLeft, int marginRight) {

    public static final double MIN_FONT_SIZE = 8;
    public static final double MAX_FONT_SIZE = 20;
    public static final double DEFAULT_FONT_SIZE = 11;
    public static final double MIN_LINE_SPACING = 1.0;
    public static final double MAX_LINE_SPACING = 3.0;
    public static final double DEFAULT_LINE_SPACING = 1.6;
    public static final int MIN_MARGIN = 5;
    public static final int MAX_MARGIN = 50;
    public static final int DEFAULT_MARGIN = 20;

    public static final ExportTypography DEFAULT = new ExportTypography(ExportFontFamily.SANS, DEFAULT_FONT_SIZE,
            DEFAULT_LINE_SPACING, DEFAULT_MARGIN, DEFAULT_MARGIN, DEFAULT_MARGIN, DEFAULT_MARGIN);

    /** 요청 값을 검증하고 기본값을 채운다. 범위를 벗어나면 400 */
    public static ExportTypography from(ExportRequest r) {
        ExportFontFamily family = ExportFontFamily.parse(r.getFontFamily());
        double fontSize = r.getFontSize() == null ? DEFAULT_FONT_SIZE : r.getFontSize();
        if (!Double.isFinite(fontSize) || fontSize < MIN_FONT_SIZE || fontSize > MAX_FONT_SIZE) {
            throw ApiException.badRequest("글자 크기는 " + (int) MIN_FONT_SIZE + "~" + (int) MAX_FONT_SIZE + "pt 사이여야 합니다.");
        }
        double lineSpacing = r.getLineSpacing() == null ? DEFAULT_LINE_SPACING : r.getLineSpacing();
        if (!Double.isFinite(lineSpacing) || lineSpacing < MIN_LINE_SPACING || lineSpacing > MAX_LINE_SPACING) {
            throw ApiException.badRequest("줄 간격은 1.0~3.0 사이여야 합니다.");
        }
        int all = margin(r.getMargin(), DEFAULT_MARGIN);
        return new ExportTypography(family, Math.round(fontSize * 2) / 2.0, Math.round(lineSpacing * 20) / 20.0,
                margin(r.getMarginTop(), all), margin(r.getMarginBottom(), all), margin(r.getMarginLeft(), all),
                margin(r.getMarginRight(), all));
    }

    private static int margin(Integer value, int fallback) {
        if (value == null) {
            return fallback;
        }
        if (value < MIN_MARGIN || value > MAX_MARGIN) {
            throw ApiException.badRequest("페이지 여백은 " + MIN_MARGIN + "~" + MAX_MARGIN + "mm 사이여야 합니다.");
        }
        return value;
    }
}
