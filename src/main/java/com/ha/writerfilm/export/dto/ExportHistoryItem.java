package com.ha.writerfilm.export.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 내보내기 이력 한 건 (GET /api/novels/{novelId}/exports) */
@Getter
@Setter
@NoArgsConstructor
public class ExportHistoryItem {
    private Long exportId;
    /** TXT | DOCX | PDF */
    private String fileType;
    private LocalDateTime createdAt;
}
