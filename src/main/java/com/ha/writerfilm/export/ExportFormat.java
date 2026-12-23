package com.ha.writerfilm.export;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/** 원고 내보내기 형식 (설계서 5.14). 실제 지원 여부는 해당 형식의 {@link ManuscriptWriter} 빈 등록 여부로 결정한다. */
public enum ExportFormat {
    TXT,
    /** Apache POI XWPF ({@link DocxManuscriptWriter}) */
    DOCX,
    /** openhtmltopdf + PDFBox ({@link PdfManuscriptWriter}) */
    PDF;

    /** 조판 옵션(글꼴, 크기, 줄 간격, 여백)을 쓰는 형식 */
    public boolean usesTypography() {
        return this != TXT;
    }

    /** null/빈 값이면 TXT. 알 수 없는 값이면 400 */
    public static ExportFormat parse(String value) {
        if (value == null || value.isBlank()) {
            return TXT;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("지원하지 않는 내보내기 형식입니다: " + value);
        }
    }
}
