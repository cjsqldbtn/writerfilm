package com.ha.writerfilm.version;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.chapter.ChapterConflictException;
import com.ha.writerfilm.chapter.dto.ChapterConflictResponse;
import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.version.dto.VersionCreateRequest;
import com.ha.writerfilm.version.dto.VersionDetailDto;
import com.ha.writerfilm.version.dto.VersionMemoRequest;
import com.ha.writerfilm.version.dto.VersionRestoreRequest;
import com.ha.writerfilm.version.dto.VersionRestoreResult;
import com.ha.writerfilm.version.dto.VersionSummaryDto;

import jakarta.validation.Valid;

/** 원고 버전 관리 API (설계서 5.5) */
@RestController
@RequestMapping("/api")
public class VersionController {
    private final VersionService versionService;

    public VersionController(VersionService versionService) {
        this.versionService = versionService;
    }

    @GetMapping("/chapters/{chapterId}/versions")
    public List<VersionSummaryDto> list(@PathVariable("chapterId") Long chapterId) {
        return versionService.getVersions(SecurityUtil.currentMemberId(), chapterId);
    }

    /** 수동 버전 생성 (요청 본문은 생략 가능) */
    @PostMapping("/chapters/{chapterId}/versions")
    public ResponseEntity<VersionSummaryDto> create(@PathVariable("chapterId") Long chapterId,
            @RequestBody(required = false) VersionCreateRequest request) {
        VersionSummaryDto created = versionService.createManual(SecurityUtil.currentMemberId(), chapterId,
                request == null ? new VersionCreateRequest() : request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/versions/{versionId}")
    public VersionDetailDto get(@PathVariable("versionId") Long versionId) {
        return versionService.getVersion(SecurityUtil.currentMemberId(), versionId);
    }

    @PutMapping("/versions/{versionId}")
    public VersionSummaryDto updateMemo(@PathVariable("versionId") Long versionId,
            @RequestBody VersionMemoRequest request) {
        return versionService.updateMemo(SecurityUtil.currentMemberId(), versionId, request.getMemo());
    }

    @DeleteMapping("/versions/{versionId}")
    public ResponseEntity<Void> delete(@PathVariable("versionId") Long versionId) {
        versionService.deleteVersion(SecurityUtil.currentMemberId(), versionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/versions/{versionId}/restore")
    public VersionRestoreResult restore(@PathVariable("versionId") Long versionId,
            @Valid @RequestBody VersionRestoreRequest request) {
        return versionService.restore(SecurityUtil.currentMemberId(), versionId, request);
    }

    /** 복원·수동 버전의 수정 토큰 불일치: 자동 저장과 같은 409 응답 형식 */
    @ExceptionHandler(ChapterConflictException.class)
    public ResponseEntity<ChapterConflictResponse> handleConflict(ChapterConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ChapterConflictResponse(
                HttpStatus.CONFLICT.value(), e.getMessage(), e.getChapterId(), e.getCurrentUpdatedAt(),
                e.getCurrentWordCount()));
    }
}
