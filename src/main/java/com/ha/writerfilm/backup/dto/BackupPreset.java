package com.ha.writerfilm.backup.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** MOBILE_PREVIEW_PRESET */
@Getter
@Setter
@NoArgsConstructor
public class BackupPreset {
    private String platformName;
    private Integer viewportWidthPx;
    private String fontFamily;
    private BigDecimal fontSizePx;
    private BigDecimal lineHeight;
    private Integer paragraphGapPx;
    private Integer indentPx;
    private Integer paddingXPx;
    private String themeMode;
    private Boolean defaultPreset;
}
