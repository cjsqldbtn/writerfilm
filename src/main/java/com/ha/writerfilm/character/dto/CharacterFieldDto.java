package com.ha.writerfilm.character.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품에 적용된 사용자 정의 속성 정의 (CHARACTER_FIELD) */
@Getter
@Setter
@NoArgsConstructor
public class CharacterFieldDto {
    private Long fieldId;
    private Long novelId;
    private String fieldName;
    private String fieldType;
    private Integer displayOrder;
    /** 이 속성에 값이 입력된 캐릭터 수 (삭제·타입 변경 영향 범위 안내용) */
    private Integer valueCount;
}
