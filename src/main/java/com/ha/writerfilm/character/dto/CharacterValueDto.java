package com.ha.writerfilm.character.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 사용자 정의 속성 값 (값이 없으면 null/빈 문자열 → 저장 시 삭제) */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CharacterValueDto {
    private Long fieldId;
    private String value;
}
