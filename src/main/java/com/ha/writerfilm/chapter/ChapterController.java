package com.ha.writerfilm.chapter;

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

import com.ha.writerfilm.chapter.dto.ChapterConflictResponse;
import com.ha.writerfilm.chapter.dto.ChapterContentRequest;
import com.ha.writerfilm.chapter.dto.ChapterCreateRequest;
import com.ha.writerfilm.chapter.dto.ChapterDetailDto;
import com.ha.writerfilm.chapter.dto.ChapterOrderRequest;
import com.ha.writerfilm.chapter.dto.ChapterSaveResult;
import com.ha.writerfilm.chapter.dto.ChapterSummaryDto;
import com.ha.writerfilm.chapter.dto.ChapterTitleRequest;
import com.ha.writerfilm.common.security.SecurityUtil;

import jakarta.validation.Valid;

/** 회차 관리 및 원고 자동 저장 API (설계서 5.2) */
@RestController
@RequestMapping("/api")
public class ChapterController {
    private final ChapterService chapterService;

    public ChapterController(ChapterService chapterService) {
        this.chapterService = chapterService;
    }

    @GetMapping("/novels/{novelId}/chapters")
    public List<ChapterSummaryDto> list(@PathVariable("novelId") Long novelId) {
        return chapterService.getChapters(SecurityUtil.currentMemberId(), novelId);
    }

    @PostMapping("/novels/{novelId}/chapters")
    public ResponseEntity<ChapterDetailDto> create(@PathVariable("novelId") Long novelId,
            @Valid @RequestBody ChapterCreateRequest request) {
        ChapterDetailDto created = chapterService.createChapter(SecurityUtil.currentMemberId(), novelId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/novels/{novelId}/chapters/order")
    public List<ChapterSummaryDto> reorder(@PathVariable("novelId") Long novelId,
            @Valid @RequestBody ChapterOrderRequest request) {
        return chapterService.reorder(SecurityUtil.currentMemberId(), novelId, request.getChapterIds());
    }

    @GetMapping("/chapters/{chapterId}")
    public ChapterDetailDto get(@PathVariable("chapterId") Long chapterId) {
        return chapterService.getChapter(SecurityUtil.currentMemberId(), chapterId);
    }

    @PutMapping("/chapters/{chapterId}")
    public ChapterSummaryDto updateTitle(@PathVariable("chapterId") Long chapterId,
            @Valid @RequestBody ChapterTitleRequest request) {
        return chapterService.updateTitle(SecurityUtil.currentMemberId(), chapterId, request.getTitle());
    }

    /** 자동 저장 (Debounce 1~2초 후 호출) */
    @PutMapping("/chapters/{chapterId}/content")
    public ChapterSaveResult saveContent(@PathVariable("chapterId") Long chapterId,
            @Valid @RequestBody ChapterContentRequest request) {
        return chapterService.saveContent(SecurityUtil.currentMemberId(), chapterId, request);
    }

    @DeleteMapping("/chapters/{chapterId}")
    public ResponseEntity<Void> delete(@PathVariable("chapterId") Long chapterId) {
        chapterService.deleteChapter(SecurityUtil.currentMemberId(), chapterId);
        return ResponseEntity.noContent().build();
    }

    /** 저장 충돌 시 서버의 현재 수정 토큰을 함께 반환 */
    @ExceptionHandler(ChapterConflictException.class)
    public ResponseEntity<ChapterConflictResponse> handleConflict(ChapterConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ChapterConflictResponse(
                HttpStatus.CONFLICT.value(), e.getMessage(), e.getChapterId(), e.getCurrentUpdatedAt(),
                e.getCurrentWordCount()));
    }
}
