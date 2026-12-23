package com.ha.writerfilm.mail;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.mail.dto.MailDto;
import com.ha.writerfilm.mail.dto.MailFileUploadResult;
import com.ha.writerfilm.mail.dto.MailPage;
import com.ha.writerfilm.mail.dto.MailRequest;
import com.ha.writerfilm.mail.dto.MailStatusRequest;

/**
 * 메일 정리함 API (설계서 5.10).
 *
 * <pre>
 * GET    /api/mails?publisherId=&amp;novelId={id|none}&amp;mailType=&amp;processStatus=&amp;direction=
 *               &amp;from=YYYY-MM-DD&amp;to=YYYY-MM-DD&amp;q=&amp;contractStatus=ACTIVE|ENDED|NONE&amp;page=1&amp;size=20
 *        → {items: MailDto[], total, page, size}
 * GET    /api/mails/{id}             → MailDto (files 포함)
 * POST   /api/mails                  → 201 MailDto
 * PUT    /api/mails/{id}             → MailDto
 * PATCH  /api/mails/{id}/status {processStatus} → MailDto
 * DELETE /api/mails/{id}             → 204 (첨부 파일 함께 삭제)
 * POST   /api/mails/{id}/files (multipart, 필드 files 여러 개) → 201 {uploaded, files}
 * </pre>
 */
@RestController
@RequestMapping("/api/mails")
public class MailController {
    private final MailService service;
    private final MailFileService fileService;

    public MailController(MailService service, MailFileService fileService) {
        this.service = service;
        this.fileService = fileService;
    }

    @GetMapping
    public MailPage search(@RequestParam(value = "publisherId", required = false) Long publisherId,
            @RequestParam(value = "novelId", required = false) String novelId,
            @RequestParam(value = "mailType", required = false) String mailType,
            @RequestParam(value = "processStatus", required = false) String processStatus,
            @RequestParam(value = "direction", required = false) String direction,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "contractStatus", required = false) String contractStatus,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return service.search(MailSearch.of(SecurityUtil.currentMemberId(), publisherId, novelId, mailType,
                processStatus, direction, from, to, q, contractStatus, page, size));
    }

    @GetMapping("/{mailId}")
    public MailDto get(@PathVariable("mailId") Long mailId) {
        return service.get(SecurityUtil.currentMemberId(), mailId);
    }

    @PostMapping
    public ResponseEntity<MailDto> create(@RequestBody MailRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(SecurityUtil.currentMemberId(), request));
    }

    @PutMapping("/{mailId}")
    public MailDto update(@PathVariable("mailId") Long mailId, @RequestBody MailRequest request) {
        return service.update(SecurityUtil.currentMemberId(), mailId, request);
    }

    @PatchMapping("/{mailId}/status")
    public MailDto updateStatus(@PathVariable("mailId") Long mailId, @RequestBody MailStatusRequest request) {
        return service.updateStatus(SecurityUtil.currentMemberId(), mailId,
                request == null ? null : request.getProcessStatus());
    }

    @DeleteMapping("/{mailId}")
    public ResponseEntity<Void> delete(@PathVariable("mailId") Long mailId) {
        service.delete(SecurityUtil.currentMemberId(), mailId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{mailId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MailFileUploadResult> upload(@PathVariable("mailId") Long mailId,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fileService.upload(SecurityUtil.currentMemberId(), mailId, files));
    }
}
