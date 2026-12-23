package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_FIELD (작품별 사용자 정의 속성). sourceTemplateId는 characterTemplates[].id 참조 */
@Getter
@Setter
@NoArgsConstructor
public class BackupCharacterField {
    private Long id;
    @JsonIgnore
    private Long novelId;
    private String fieldName;
    private String fieldType;
    private Integer displayOrder;
    private Boolean required;
    private String helpText;
    private List<String> options = new ArrayList<>();
    private Long sourceTemplateId;
    @JsonIgnore
    private String optionsData;
}
