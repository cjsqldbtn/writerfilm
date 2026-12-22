package com.ha.writerfilm.character;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_SHEET_TEMPLATE_FIELD 행 */
@Getter
@Setter
@NoArgsConstructor
public class TemplateFieldRow {
    private Long templateFieldId;
    private Long templateId;
    private String fieldName;
    private String fieldType;
    /** IS_REQUIRED 1/0 */
    private Integer isRequired;
    private Integer displayOrder;
    private String helpText;
    /** OPTIONS_DATA (줄바꿈 구분 텍스트, CLOB) */
    private String optionsData;
}
