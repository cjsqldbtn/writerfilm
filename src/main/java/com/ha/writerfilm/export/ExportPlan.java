package com.ha.writerfilm.export;

import java.util.List;

import com.ha.writerfilm.export.dto.ExportChapter;

/** 검증을 마친 내보내기 작업. 응답 헤더를 정한 뒤 {@link ExportService#write}로 본문을 쓴다. */
public record ExportPlan(Long novelId, String novelTitle, List<ExportChapter> chapters, ExportOptions options,
        ManuscriptWriter writer, String fileName, String contentType) {
}
