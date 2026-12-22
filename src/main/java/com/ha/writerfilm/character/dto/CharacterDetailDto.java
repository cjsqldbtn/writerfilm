package com.ha.writerfilm.character.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 캐릭터 시트: 기본 정보 + 사용자 정의 속성 값 */
@Getter
@Setter
@NoArgsConstructor
public class CharacterDetailDto extends CharacterSummaryDto {
    private List<CharacterValueDto> values = new ArrayList<>();
}
