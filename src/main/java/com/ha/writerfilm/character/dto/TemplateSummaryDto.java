package com.ha.writerfilm.character.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 캐릭터 속성 양식 (CHARACTER_SHEET_TEMPLATE) */
@Getter
@Setter
@NoArgsConstructor
public class TemplateSummaryDto {
    private Long templateId;
    private String templateName;
    private String description;
    private Integer fieldCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
