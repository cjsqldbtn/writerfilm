package com.ha.writerfilm.preset;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Set;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.text.ByteLength;
import com.ha.writerfilm.preset.dto.PresetRequest;

/**
 * 모바일 미리보기 프리셋 입력 검증 (설계서 5.13, MOBILE_PREVIEW_PRESET). DB 없이 동작하는 순수 로직.
 * VARCHAR2는 BYTE 기준이므로 UTF-8 바이트로 검사한다.
 */
public final class PresetRules {
    /** PLATFORM_NAME VARCHAR2(100) */
    public static final int NAME_MAX_BYTES = 100;
    /** FONT_FAMILY VARCHAR2(100) */
    public static final int FONT_FAMILY_MAX_BYTES = 100;
    public static final String DEFAULT_FONT_FAMILY = "Pretendard";

    public static final int WIDTH_MIN = 280;
    public static final int WIDTH_MAX = 800;
    public static final BigDecimal FONT_SIZE_MIN = new BigDecimal("10");
    public static final BigDecimal FONT_SIZE_MAX = new BigDecimal("30");
    public static final BigDecimal LINE_HEIGHT_MIN = new BigDecimal("1.0");
    public static final BigDecimal LINE_HEIGHT_MAX = new BigDecimal("3.0");
    /** 문단 간격·들여쓰기·좌우 여백 공통 범위 (px) */
    public static final int SPACING_MIN = 0;
    public static final int SPACING_MAX = 100;

    /** 회원당 프리셋 최대 개수 (DB 제약은 없음, 목록·탭 표시를 위한 상한) */
    public static final int MAX_PRESETS_PER_MEMBER = 30;

    public static final Set<String> THEMES = Set.of("LIGHT", "SEPIA", "DARK");

    static final String FLAG_YES = "Y";
    static final String FLAG_NO = "N";

    private PresetRules() {
    }

    /** 요청을 검증하고 저장할 값으로 정규화한 행을 만든다 (presetId, memberId, isDefault는 채우지 않음) */
    public static PresetRow validate(PresetRequest request) {
        if (request == null) {
            throw ApiException.badRequest("프리셋 값이 필요합니다.");
        }
        PresetRow row = new PresetRow();
        row.setPlatformName(platformName(request.getPlatformName()));
        row.setViewportWidthPx(intRange(request.getViewportWidthPx(), WIDTH_MIN, WIDTH_MAX, "화면 가로 폭", "px"));
        row.setFontFamily(fontFamily(request.getFontFamily()));
        row.setFontSizePx(decimalRange(request.getFontSizePx(), FONT_SIZE_MIN, FONT_SIZE_MAX, 1, "글자 크기", "px"));
        row.setLineHeight(decimalRange(request.getLineHeight(), LINE_HEIGHT_MIN, LINE_HEIGHT_MAX, 2, "줄 간격", "배"));
        row.setParagraphGapPx(intRange(request.getParagraphGapPx(), SPACING_MIN, SPACING_MAX, "문단 간격", "px"));
        row.setIndentPx(intRange(request.getIndentPx(), SPACING_MIN, SPACING_MAX, "들여쓰기", "px"));
        row.setPaddingXPx(intRange(request.getPaddingXPx(), SPACING_MIN, SPACING_MAX, "좌우 여백", "px"));
        row.setThemeMode(theme(request.getThemeMode()));
        return row;
    }

    /** 플랫폼명: 앞뒤 공백 제거, 비어 있으면 400, 한 줄, 100바이트 이하 */
    public static String platformName(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("플랫폼명을 입력해 주세요.");
        }
        String v = value.strip();
        if (v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            throw ApiException.badRequest("플랫폼명은 한 줄로 입력해 주세요.");
        }
        if (!ByteLength.fits(v, NAME_MAX_BYTES)) {
            throw ApiException.badRequest("플랫폼명이 너무 깁니다. (최대 " + NAME_MAX_BYTES + "바이트, 한글 약 "
                    + (NAME_MAX_BYTES / 3) + "자)");
        }
        return v;
    }

    /**
     * 글꼴: 비어 있으면 Pretendard. CSS font-family 값으로 그대로 쓰이므로 선언을 끝내거나 블록을 여는 문자는 받지 않는다.
     */
    public static String fontFamily(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_FONT_FAMILY;
        }
        String v = value.strip();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == ';' || c == '{' || c == '}' || c == '<' || c == '>' || c == '\\' || Character.isISOControl(c)) {
                throw ApiException.badRequest("글꼴 이름에 사용할 수 없는 문자가 있습니다.");
            }
        }
        if (!ByteLength.fits(v, FONT_FAMILY_MAX_BYTES)) {
            throw ApiException.badRequest("글꼴 이름이 너무 깁니다. (최대 " + FONT_FAMILY_MAX_BYTES + "바이트)");
        }
        return v;
    }

    /** 테마: LIGHT / SEPIA / DARK (대소문자 무시) */
    public static String theme(String value) {
        String v = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!THEMES.contains(v)) {
            throw ApiException.badRequest("테마는 LIGHT, SEPIA, DARK 중 하나여야 합니다.");
        }
        return v;
    }

    /** 플랫폼명 중복 판정 키 (앞뒤 공백 제거, 대소문자 무시) */
    public static String nameKey(String name) {
        return name == null ? "" : name.strip().toUpperCase(Locale.ROOT);
    }

    static String flag(boolean value) {
        return value ? FLAG_YES : FLAG_NO;
    }

    static int intRange(Integer value, int min, int max, String label, String unit) {
        if (value == null) {
            throw ApiException.badRequest(label + " 값을 입력해 주세요.");
        }
        if (value < min || value > max) {
            throw ApiException.badRequest(label + "은(는) " + min + " ~ " + max + unit + " 사이여야 합니다.");
        }
        return value;
    }

    /** 범위 검사 후 컬럼 소수 자릿수(NUMBER(4,1), NUMBER(4,2))에 맞춰 반올림한다 */
    static BigDecimal decimalRange(BigDecimal value, BigDecimal min, BigDecimal max, int scale, String label,
            String unit) {
        if (value == null) {
            throw ApiException.badRequest(label + " 값을 입력해 주세요.");
        }
        BigDecimal rounded = value.setScale(scale, RoundingMode.HALF_UP);
        if (rounded.compareTo(min) < 0 || rounded.compareTo(max) > 0) {
            throw ApiException.badRequest(label + "은(는) " + min.toPlainString() + " ~ " + max.toPlainString() + unit
                    + " 사이여야 합니다.");
        }
        return rounded;
    }
}
