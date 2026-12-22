package com.ha.writerfilm.character.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 양식 항목 (CHARACTER_SHEET_TEMPLATE_FIELD) */
@Getter
@Setter
@NoArgsConstructor
public class TemplateFieldDto {
    private Long templateFieldId;
    private String fieldName;
    private String fieldType;
    private boolean required;
    private Integer displayOrder;
    private String helpText;
    /** 선택형 선택지 (선택형이 아니면 빈 목록) */
    private List<String> options;
}
