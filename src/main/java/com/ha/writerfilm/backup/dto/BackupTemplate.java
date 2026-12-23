package com.ha.writerfilm.backup.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** CHARACTER_SHEET_TEMPLATE (+ 항목) */
@Getter
@Setter
@NoArgsConstructor
public class BackupTemplate {
    /** 원래 TEMPLATE_ID (작품 속성의 sourceTemplateId가 가리키는 참조 키) */
    private Long id;
    private String templateName;
    private String description;
    private List<BackupTemplateField> fields = new ArrayList<>();
}
