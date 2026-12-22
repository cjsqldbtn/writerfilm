package com.ha.writerfilm.character.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 작품 속성 추가/수정 요청 */
@Getter
@Setter
@NoArgsConstructor
public class CharacterFieldRequest {
    private String fieldName;
    /** TEXT, TEXTAREA, NUMBER, DATE, SELECT, CHECK */
    private String fieldType;
    /** 필수 입력 여부 (없으면 false) */
    private Boolean required;
    /** 입력 도움말 (500바이트 이하) */
    private String helpText;
    /** 선택형 선택지 (1~50개). 다른 타입이면 무시 */
    private java.util.List<String> options;
    /** 값이 있는 속성의 타입을 바꿀 때 true (false면 409로 영향 범위를 안내) */
    private Boolean confirm;
}
