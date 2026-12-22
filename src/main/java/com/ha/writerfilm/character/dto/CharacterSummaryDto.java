package com.ha.writerfilm.character.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 캐릭터 기본 정보 (CHARACTER: 이름, 나이, 키, 몸무게) */
@Getter
@Setter
@NoArgsConstructor
public class CharacterSummaryDto {
    private Long characterId;
    private Long novelId;
    private String name;
    private Integer age;
    private BigDecimal height;
    private BigDecimal weight;
    /** 캐릭터 목록 표시 순서 (v4.5) */
    private Integer displayOrder;
}
