package com.ha.writerfilm.character;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TemplateInsertParam {
    private Long templateId;
    private Long memberId;
    private String templateName;
    private String description;
}
