package com.ha.writerfilm.export;

import java.util.Locale;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.export.dto.ExportRequest;

/**
 * 기본값을 채우고 검증한 내보내기 옵션.
 *
 * @param typography DOCX/PDF 조판 옵션. TXT는 요청 값을 검증하지 않고 기본값을 둔다 (쓰지 않으므로).
 */
public record ExportOptions(ExportFormat format, boolean splitFiles, boolean includeTitles, String fileNamePattern,
        boolean bom, ExportTypography typography) {

    public static ExportOptions from(ExportRequest request) {
        ExportRequest r = request == null ? new ExportRequest() : request;
        ExportFormat format = ExportFormat.parse(r.getFormat());
        boolean split = Boolean.TRUE.equals(r.getSplitFiles());
        boolean includeTitles = r.getIncludeTitles() == null || r.getIncludeTitles();
        boolean bom = r.getBom() == null || r.getBom();
        String pattern = r.getFileNamePattern() == null ? "" : r.getFileNamePattern().trim();
        if (pattern.isEmpty()) {
            pattern = split ? ExportFileNames.DEFAULT_SPLIT_PATTERN : ExportFileNames.DEFAULT_SINGLE_PATTERN;
        }
        if (pattern.length() > ExportFileNames.MAX_PATTERN_LENGTH) {
            throw ApiException.badRequest("파일명 규칙은 " + ExportFileNames.MAX_PATTERN_LENGTH + "자 이하여야 합니다.");
        }
        if (split && !hasChapterToken(pattern)) {
            // 모든 회차가 같은 이름이 되지 않도록 (중복 이름은 " (2)"로 구분되지만 의도와 다를 가능성이 높다)
            throw ApiException.badRequest("회차별 파일 분리 시 파일명 규칙에 {no}, {no3} 또는 {title} 토큰이 필요합니다.");
        }
        ExportTypography typography = format.usesTypography() ? ExportTypography.from(r) : ExportTypography.DEFAULT;
        return new ExportOptions(format, split, includeTitles, pattern, bom, typography);
    }

    private static boolean hasChapterToken(String pattern) {
        String p = pattern.toLowerCase(Locale.ROOT);
        return p.contains("{no}") || p.contains("{no2}") || p.contains("{no3}") || p.contains("{no4}")
                || p.contains("{title}");
    }
}
