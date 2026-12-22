package com.ha.writerfilm.character.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 양식 생성/수정 요청. 수정 시 fields가 null이면 항목은 그대로 두고 이름·설명만 바꾼다.
 * fields가 있으면 목록 순서대로 항목 전체를 교체한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class TemplateSaveRequest {
    private String templateName;
    private String description;
    private List<TemplateFieldRequest> fields;
}
