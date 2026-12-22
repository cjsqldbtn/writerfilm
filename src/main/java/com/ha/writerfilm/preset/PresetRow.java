package com.ha.writerfilm.preset;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ha.writerfilm.preset.dto.PresetDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** MOBILE_PREVIEW_PRESET 행 */
@Getter
@Setter
@NoArgsConstructor
public class PresetRow {
    private Long presetId;
    private Long memberId;
    private String platformName;
    private Integer viewportWidthPx;
    private String fontFamily;
    private BigDecimal fontSizePx;
    private BigDecimal lineHeight;
    private Integer paragraphGapPx;
    private Integer indentPx;
    private Integer paddingXPx;
    private String themeMode;
    /** CHAR(1) 'Y' / 'N' */
    private String isDefault;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PresetDto toDto() {
        PresetDto d = new PresetDto();
        d.setPresetId(presetId);
        d.setPlatformName(platformName);
        d.setViewportWidthPx(viewportWidthPx);
        d.setFontFamily(fontFamily);
        d.setFontSizePx(fontSizePx);
        d.setLineHeight(lineHeight);
        d.setParagraphGapPx(paragraphGapPx);
        d.setIndentPx(indentPx);
        d.setPaddingXPx(paddingXPx);
        d.setThemeMode(themeMode);
        d.setDefaultPreset(PresetRules.FLAG_YES.equals(isDefault));
        d.setCreatedAt(createdAt);
        d.setUpdatedAt(updatedAt);
        return d;
    }
}
