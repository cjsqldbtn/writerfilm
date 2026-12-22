package com.ha.writerfilm.preset.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 모바일 미리보기 프리셋 생성·수정 요청 (기본 프리셋 지정은 PUT /{id}/default로 따로 한다) */
@Getter
@Setter
@NoArgsConstructor
public class PresetRequest {
    private String platformName;
    private Integer viewportWidthPx;
    /** 비어 있으면 Pretendard */
    private String fontFamily;
    private BigDecimal fontSizePx;
    private BigDecimal lineHeight;
    private Integer paragraphGapPx;
    private Integer indentPx;
    private Integer paddingXPx;
    /** LIGHT, SEPIA, DARK */
    private String themeMode;
}
