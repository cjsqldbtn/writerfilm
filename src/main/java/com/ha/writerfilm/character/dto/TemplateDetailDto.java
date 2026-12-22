package com.ha.writerfilm.character.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TemplateDetailDto extends TemplateSummaryDto {
    private List<TemplateFieldDto> fields = new ArrayList<>();
}
