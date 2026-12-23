package com.ha.writerfilm.mail;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;

/**
 * 메일 첨부 파일 내려받기·삭제 API (설계서 5.10). 인증된 API로만 제공하고 정적 경로로 노출하지 않는다.
 *
 * <pre>
 * GET    /api/mail-files/{id} → 파일 본문 (Content-Disposition: attachment; filename="..."; filename*=UTF-8''...)
 * DELETE /api/mail-files/{id} → 204
 * </pre>
 */
@RestController
@RequestMapping("/api/mail-files")
public class MailFileController {
    private final MailFileService service;

    public MailFileController(MailFileService service) {
        this.service = service;
    }

    @GetMapping("/{mailFileId}")
    public ResponseEntity<Resource> download(@PathVariable("mailFileId") Long mailFileId) {
        MailFileService.Download d = service.download(SecurityUtil.currentMemberId(), mailFileId);
        MediaType type;
        try {
            type = MediaType.parseMediaType(d.contentType());
        } catch (IllegalArgumentException e) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(type)
                .contentLength(d.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, MailFilePolicy.contentDisposition(d.fileName()))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(d.path()));
    }

    @DeleteMapping("/{mailFileId}")
    public ResponseEntity<Void> delete(@PathVariable("mailFileId") Long mailFileId) {
        service.delete(SecurityUtil.currentMemberId(), mailFileId);
        return ResponseEntity.noContent().build();
    }
}
