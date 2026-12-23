package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_SHEET_TEMPLATE_FIELD */
@Getter
@Setter
@NoArgsConstructor
public class BackupTemplateField {
    @JsonIgnore
    private Long templateId;
    private String fieldName;
    private String fieldType;
    private Boolean required;
    private Integer displayOrder;
    private String helpText;
    /** 선택형 선택지 */
    private List<String> options = new ArrayList<>();
    /** 조회용: OPTIONS_DATA 원문 (파일에는 options로 내보낸다) */
    @JsonIgnore
    private String optionsData;
}
