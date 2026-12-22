package com.ha.writerfilm.character.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TemplateFieldRequest {
    private String fieldName;
    private String fieldType;
    private Boolean required;
    private String helpText;
    private List<String> options;
}
