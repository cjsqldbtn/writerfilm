package com.ha.writerfilm.export;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * DOCX/PDF 본문 글꼴.
 *
 * <p>
 * DOCX는 글꼴을 넣지 않고 이름만 지정한다 (Windows/Office 기본 글꼴). PDF는 서버에 들어 있는 Noto Sans KR(고딕)만 임베드할 수
 * 있으므로 SERIF를 골라도 PDF는 Noto Sans KR로 만든다 (화면에서도 그렇게 안내한다).
 */
public enum ExportFontFamily {
    /** 고딕: DOCX 맑은 고딕, PDF Noto Sans KR */
    SANS("맑은 고딕", "Malgun Gothic"),
    /** 명조: DOCX 바탕, PDF는 Noto Sans KR로 대체 */
    SERIF("바탕", "Batang");

    /** DOCX 동아시아 문자용 글꼴 이름 */
    private final String docxEastAsia;
    /** DOCX 라틴 문자용 글꼴 이름 */
    private final String docxLatin;

    ExportFontFamily(String docxEastAsia, String docxLatin) {
        this.docxEastAsia = docxEastAsia;
        this.docxLatin = docxLatin;
    }

    public String docxEastAsia() {
        return docxEastAsia;
    }

    public String docxLatin() {
        return docxLatin;
    }

    /** null/빈 값이면 SANS, 알 수 없는 값이면 400 */
    public static ExportFontFamily parse(String value) {
        if (value == null || value.isBlank()) {
            return SANS;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("지원하지 않는 글꼴입니다: " + value);
        }
    }
}
