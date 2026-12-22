package com.ha.writerfilm.character.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 캐릭터 생성/수정 요청. values가 null이면 사용자 정의 값은 바꾸지 않고,
 * 목록에 포함된 속성만 갱신한다 (값이 비어 있으면 해당 속성 값 삭제).
 */
@Getter
@Setter
@NoArgsConstructor
public class CharacterSaveRequest {
    private String name;
    private Integer age;
    private BigDecimal height;
    private BigDecimal weight;
    private List<CharacterValueDto> values;
}
