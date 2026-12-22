package com.ha.writerfilm.preset;

import java.math.BigDecimal;
import java.util.List;

/**
 * 최초 사용 시 제공하는 기본 프리셋 (설계서 5.13 '기본 프리셋 제공').
 * <p>
 * 주의: 아래 수치는 각 플랫폼 모바일 뷰어의 기본 화면을 눈으로 비교해 정한 <b>근사값</b>이다. 공식 수치가 아니며
 * 앱 버전·기기·사용자 뷰어 설정에 따라 실제 화면과 다르다. 사용자가 자유롭게 고쳐 쓰는 출발점으로만 쓴다.
 */
final class PresetDefaults {

    private PresetDefaults() {
    }

    /** 순서대로 저장하며 첫 번째를 기본 프리셋으로 지정한다 */
    static List<PresetRow> rows() {
        return List.of(
                row("카카오페이지", 360, "Pretendard", "17.0", "1.80", 20, 0, 20, "LIGHT"),
                row("네이버 시리즈", 360, "Nanum Gothic", "16.0", "1.75", 16, 0, 18, "LIGHT"),
                row("문피아", 375, "Noto Sans KR", "16.0", "1.70", 14, 10, 16, "LIGHT"),
                row("리디", 375, "RIDIBatang", "16.0", "1.80", 12, 16, 22, "SEPIA"),
                row("노벨피아", 390, "Pretendard", "16.0", "1.80", 16, 0, 16, "LIGHT"));
    }

    private static PresetRow row(String name, int width, String font, String size, String lineHeight, int gap,
            int indent, int padding, String theme) {
        PresetRow r = new PresetRow();
        r.setPlatformName(name);
        r.setViewportWidthPx(width);
        r.setFontFamily(font);
        r.setFontSizePx(new BigDecimal(size));
        r.setLineHeight(new BigDecimal(lineHeight));
        r.setParagraphGapPx(gap);
        r.setIndentPx(indent);
        r.setPaddingXPx(padding);
        r.setThemeMode(theme);
        return r;
    }
}
