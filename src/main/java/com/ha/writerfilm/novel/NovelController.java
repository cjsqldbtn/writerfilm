package com.ha.writerfilm.novel;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.novel.dto.NovelDeleteConflictResponse;
import com.ha.writerfilm.novel.dto.NovelDto;
import com.ha.writerfilm.novel.dto.NovelOrderRequest;
import com.ha.writerfilm.novel.dto.NovelRequest;

import jakarta.validation.Valid;

/** 작품 관리 API (설계서 5.2) */
@RestController
@RequestMapping("/api/novels")
public class NovelController {
    private final NovelService novelService;

    public NovelController(NovelService novelService) {
        this.novelService = novelService;
    }

    @GetMapping
    public List<NovelDto> list() {
        return novelService.getNovels(SecurityUtil.currentMemberId());
    }

    @PostMapping
    public ResponseEntity<NovelDto> create(@Valid @RequestBody NovelRequest request) {
        NovelDto created = novelService.createNovel(SecurityUtil.currentMemberId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** v4.5: 작품 목록 순서 변경 (드래그 앤 드롭) */
    @PutMapping("/order")
    public List<NovelDto> reorder(@RequestBody NovelOrderRequest request) {
        return novelService.reorderNovels(SecurityUtil.currentMemberId(), request.getNovelIds());
    }

    @GetMapping("/{novelId}")
    public NovelDto get(@PathVariable("novelId") Long novelId) {
        return novelService.getNovel(SecurityUtil.currentMemberId(), novelId);
    }

    @PutMapping("/{novelId}")
    public NovelDto update(@PathVariable("novelId") Long novelId, @Valid @RequestBody NovelRequest request) {
        return novelService.updateNovel(SecurityUtil.currentMemberId(), novelId, request);
    }

    /**
     * 작품 삭제 (소프트 삭제). 출판 계약이 있으면 confirm=true 없이는 409(code=CONTRACTS_EXIST, contracts 포함).
     */
    @DeleteMapping("/{novelId}")
    public ResponseEntity<Void> delete(@PathVariable("novelId") Long novelId,
            @RequestParam(name = "confirm", defaultValue = "false") boolean confirm) {
        novelService.deleteNovel(SecurityUtil.currentMemberId(), novelId, confirm);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NovelContractsExistException.class)
    public ResponseEntity<NovelDeleteConflictResponse> handleContractsExist(NovelContractsExistException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new NovelDeleteConflictResponse(
                HttpStatus.CONFLICT.value(), e.getMessage(), NovelContractsExistException.CODE, e.getContracts()));
    }
}
