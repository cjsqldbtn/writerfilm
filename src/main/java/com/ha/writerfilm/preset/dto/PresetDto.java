package com.ha.writerfilm.preset.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 모바일 미리보기 프리셋 (설계서 5.13) */
@Getter
@Setter
@NoArgsConstructor
public class PresetDto {
    private Long presetId;
    private String platformName;
    private Integer viewportWidthPx;
    private String fontFamily;
    private BigDecimal fontSizePx;
    private BigDecimal lineHeight;
    private Integer paragraphGapPx;
    private Integer indentPx;
    private Integer paddingXPx;
    private String themeMode;
    /** 미리보기를 열 때 처음 선택되는 프리셋 (DB IS_DEFAULT = 'Y') */
    private boolean defaultPreset;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
