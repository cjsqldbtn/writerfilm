package com.ha.writerfilm.backup;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.backup.dto.BackupFile;
import com.ha.writerfilm.backup.dto.BackupPreviewResult;
import com.ha.writerfilm.backup.dto.BackupRestoreResult;
import com.ha.writerfilm.common.exception.ErrorResponse;
import com.ha.writerfilm.common.security.SecurityUtil;

/**
 * 백업 및 복원 API (설계서 6 환경 설정 > 백업 및 복원, 9 전체 백업).
 *
 * <pre>
 * GET  /api/backup                       → 백업 JSON 파일 (Content-Disposition: attachment; writerfilm-backup-YYYYMMDD-HHmm.json)
 * POST /api/backup/preview               본문: 백업 파일 JSON 그대로 → BackupPreviewResult (DB에 쓰지 않음)
 * POST /api/backup/restore?restoreSettings=true|false
 *                                        본문: 백업 파일 JSON 그대로 → BackupRestoreResult (하나의 트랜잭션)
 * 400: JSON 오류, 형식/버전 불일치, 항목 수 상한 초과, 값 검증 실패(항목 경로 포함) / 413: 요청 100MB 초과
 * </pre>
 */
@RestController
@RequestMapping("/api/backup")
public class BackupController {
    private final BackupService service;

    public BackupController(BackupService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<BackupFile> download() {
        BackupFile file = service.export(SecurityUtil.currentMemberId());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, BackupFileNames.contentDisposition(service.exportFileName()))
                .body(file);
    }

    @PostMapping("/preview")
    public BackupPreviewResult preview(@RequestBody BackupFile file) {
        return service.preview(SecurityUtil.currentMemberId(), file);
    }

    @PostMapping("/restore")
    public BackupRestoreResult restore(@RequestParam(name = "restoreSettings", defaultValue = "false") boolean restoreSettings,
            @RequestBody BackupFile file) {
        return service.restore(SecurityUtil.currentMemberId(), file, restoreSettings);
    }

    /** 백업 파일이 JSON이 아니거나 값의 자료형이 맞지 않으면 알기 쉬운 메시지로 400 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(400,
                "백업 파일을 읽을 수 없습니다. writerfilm에서 내려받은 백업 파일(JSON)인지 확인해 주세요."));
    }
}
