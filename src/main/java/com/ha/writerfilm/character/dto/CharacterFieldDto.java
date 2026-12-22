package com.ha.writerfilm.character.dto;

import java.util.List;

import com.ha.writerfilm.character.CharacterFieldOptions;

import lombok.AccessLevel;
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
    /** 필수 입력 여부 (IS_REQUIRED, v4.4) */
    private boolean required;
    /** 입력 도움말 (HELP_TEXT, v4.4) */
    private String helpText;
    /** 이 속성을 만든 양식 (SOURCE_TEMPLATE_ID, v4.4). 양식이 삭제되면 null */
    private Long sourceTemplateId;
    /** 선택지 저장 텍스트 (OPTIONS_DATA CLOB, 줄바꿈 구분). 응답에는 {@link #getOptions()}로 내보낸다 */
    @Getter(AccessLevel.NONE)
    private String optionsData;
    /** 이 속성에 값이 입력된 캐릭터 수 (삭제·타입 변경 영향 범위 안내용) */
    private Integer valueCount;

    /** 선택형 선택지 (선택형이 아니면 빈 목록) */
    public List<String> getOptions() {
        return CharacterFieldOptions.parse(optionsData);
    }

    /** 저장용 선택지 텍스트 (매퍼·양식 복사용) */
    public String optionsData() {
        return optionsData;
    }
}
