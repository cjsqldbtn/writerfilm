package com.ha.writerfilm.export;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.export.dto.ExportHistoryItem;
import com.ha.writerfilm.export.dto.ExportRequest;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * 원고 내보내기 API (설계서 5.14).
 *
 * <pre>
 * POST /api/novels/{novelId}/export
 * body(JSON, 모두 생략 가능): {format, chapterIds, splitFiles, includeTitles, fileNamePattern, bom,
 *                              fontFamily, fontSize, lineSpacing, margin, marginTop, marginBottom, marginLeft, marginRight}
 * 200: TXT text/plain; charset=UTF-8, DOCX application/vnd.openxmlformats-officedocument.wordprocessingml.document,
 *      PDF application/pdf (단일 파일) 또는 application/zip (회차별 분리)
 *      Content-Disposition: attachment; filename="ascii"; filename*=UTF-8''...
 * 400: 옵션 오류(조판 옵션 범위 포함), 작품에 없는 회차, 미지원 형식, DOCX/PDF 크기 제한 초과
 * 403: 다른 회원 작품 / 404: 없거나 삭제된 작품
 *
 * GET /api/novels/{novelId}/exports
 * 200: [{exportId, fileType, createdAt}] 최신순 최대 20건
 * </pre>
 */
@Slf4j
@RestController
@RequestMapping("/api")
public class ExportController {
    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @PostMapping("/novels/{novelId}/export")
    public void export(@PathVariable("novelId") Long novelId,
            @RequestBody(required = false) ExportRequest request, HttpServletResponse response) throws IOException {
        // 검증은 응답을 쓰기 전에 끝내 오류를 일반 JSON 오류 응답으로 돌려준다
        ExportPlan plan = exportService.prepare(SecurityUtil.currentMemberId(), novelId, request);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(plan.contentType());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ExportFileNames.contentDisposition(plan.fileName()));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        try {
            exportService.write(plan, response.getOutputStream());
        } catch (IOException | RuntimeException e) {
            // 이미 일부를 보낸 뒤라면 오류 본문을 보낼 수 없다. 클라이언트는 잘린 파일을 받는다.
            log.warn("원고 내보내기 중 오류 (novelId={}): {}", novelId, e.toString());
            throw e;
        }
    }

    @GetMapping("/novels/{novelId}/exports")
    public List<ExportHistoryItem> history(@PathVariable("novelId") Long novelId) {
        return exportService.recentHistory(SecurityUtil.currentMemberId(), novelId);
    }
}
