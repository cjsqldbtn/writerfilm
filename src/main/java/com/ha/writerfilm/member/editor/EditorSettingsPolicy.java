package com.ha.writerfilm.member.editor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;

/**
 * 에디터·자동 저장 설정 검증 (MEMBER CHECK 제약과 같은 범위). DB 없이 동작하는 순수 로직.
 * <ul>
 * <li>CK_MEMBER_EDITOR_FONT: SANS, SERIF, MONO</li>
 * <li>CK_MEMBER_EDITOR_SIZE: 12 ~ 28</li>
 * <li>CK_MEMBER_EDITOR_LH: 1.2 ~ 3 (NUMBER(3,2)이므로 소수 둘째 자리로 반올림한 뒤 검사)</li>
 * <li>CK_MEMBER_EDITOR_WIDTH: 560 ~ 1200</li>
 * <li>CK_MEMBER_AUTOSAVE: 500 ~ 10000</li>
 * </ul>
 */
public final class EditorSettingsPolicy {
    public static final String FONT_SANS = "SANS";
    public static final String FONT_SERIF = "SERIF";
    public static final String FONT_MONO = "MONO";
    public static final List<String> FONTS = List.of(FONT_SANS, FONT_SERIF, FONT_MONO);

    public static final int FONT_SIZE_MIN = 12;
    public static final int FONT_SIZE_MAX = 28;
    public static final BigDecimal LINE_HEIGHT_MIN = new BigDecimal("1.20");
    public static final BigDecimal LINE_HEIGHT_MAX = new BigDecimal("3.00");
    public static final int WIDTH_MIN = 560;
    public static final int WIDTH_MAX = 1200;
    public static final int AUTOSAVE_MIN_MS = 500;
    public static final int AUTOSAVE_MAX_MS = 10_000;

    private EditorSettingsPolicy() {
    }

    /** 검증 후 저장할 값으로 정규화한 새 객체를 돌려준다 (글꼴은 대문자, 줄 간격은 소수 둘째 자리) */
    public static EditorSettings validate(EditorSettings request) {
        if (request == null) {
            throw ApiException.badRequest("에디터 설정 값이 필요합니다.");
        }
        return new EditorSettings(
                fontFamily(request.getFontFamily()),
                intRange(request.getFontSize(), FONT_SIZE_MIN, FONT_SIZE_MAX, "글자 크기", "px"),
                lineHeight(request.getLineHeight()),
                intRange(request.getEditorWidth(), WIDTH_MIN, WIDTH_MAX, "본문 폭", "px"),
                autosaveDelay(request.getAutosaveDelayMs()));
    }

    static String fontFamily(String value) {
        String v = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!FONTS.contains(v)) {
            throw ApiException.badRequest("글꼴은 SANS(고딕), SERIF(명조), MONO(고정폭) 중 하나여야 합니다.");
        }
        return v;
    }

    static BigDecimal lineHeight(BigDecimal value) {
        if (value == null) {
            throw ApiException.badRequest("줄 간격 값을 입력해 주세요.");
        }
        BigDecimal rounded = value.setScale(2, RoundingMode.HALF_UP);
        if (rounded.compareTo(LINE_HEIGHT_MIN) < 0 || rounded.compareTo(LINE_HEIGHT_MAX) > 0) {
            throw ApiException.badRequest("줄 간격은 1.2 ~ 3.0배 사이여야 합니다.");
        }
        return rounded;
    }

    static int autosaveDelay(Integer value) {
        if (value == null) {
            throw ApiException.badRequest("자동 저장 대기 시간 값을 입력해 주세요.");
        }
        if (value < AUTOSAVE_MIN_MS || value > AUTOSAVE_MAX_MS) {
            throw ApiException.badRequest("자동 저장 대기 시간은 0.5 ~ 10초(500 ~ 10000ms) 사이여야 합니다.");
        }
        return value;
    }

    private static int intRange(Integer value, int min, int max, String label, String unit) {
        if (value == null) {
            throw ApiException.badRequest(label + " 값을 입력해 주세요.");
        }
        if (value < min || value > max) {
            throw ApiException.badRequest(label + "은(는) " + min + " ~ " + max + unit + " 사이여야 합니다.");
        }
        return value;
    }
}
