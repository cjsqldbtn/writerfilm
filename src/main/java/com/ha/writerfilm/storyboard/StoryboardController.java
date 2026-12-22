package com.ha.writerfilm.storyboard;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ha.writerfilm.common.security.SecurityUtil;
import com.ha.writerfilm.storyboard.dto.ChapterStoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.ItemChapterLinkRequest;
import com.ha.writerfilm.storyboard.dto.LinkRoleRequest;
import com.ha.writerfilm.storyboard.dto.NeedsCheckRequest;
import com.ha.writerfilm.storyboard.dto.RelationCreateRequest;
import com.ha.writerfilm.storyboard.dto.SbChapterOrderRequest;
import com.ha.writerfilm.storyboard.dto.SbChapterRequest;
import com.ha.writerfilm.storyboard.dto.SbItemMoveRequest;
import com.ha.writerfilm.storyboard.dto.SbItemOrderRequest;
import com.ha.writerfilm.storyboard.dto.SbItemRequest;
import com.ha.writerfilm.storyboard.dto.StoryboardBoardDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDetailDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.StoryboardRelationDto;

import jakarta.validation.Valid;

/** 회차별 스토리보드 API (설계서 5.6) */
@RestController
@RequestMapping("/api")
public class StoryboardController {
    private final StoryboardService service;

    public StoryboardController(StoryboardService service) {
        this.service = service;
    }

    // ---------- 보드 ----------

    @GetMapping("/novels/{novelId}/storyboard")
    public StoryboardBoardDto board(@PathVariable("novelId") Long novelId,
            @RequestParam(name = "needsCheckOnly", defaultValue = "false") boolean needsCheckOnly) {
        return service.getBoard(SecurityUtil.currentMemberId(), novelId, needsCheckOnly);
    }

    /** 작품 전체의 '확인 필요' 항목 */
    @GetMapping("/novels/{novelId}/storyboard/needs-check")
    public List<StoryboardItemDto> needsCheck(@PathVariable("novelId") Long novelId) {
        return service.getNeedsCheckItems(SecurityUtil.currentMemberId(), novelId);
    }

    // ---------- 챕터 ----------

    @PostMapping("/novels/{novelId}/storyboard/chapters")
    public ResponseEntity<StoryboardChapterDto> createChapter(@PathVariable("novelId") Long novelId,
            @Valid @RequestBody SbChapterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createChapter(SecurityUtil.currentMemberId(), novelId, request.getTitle()));
    }

    @PutMapping("/novels/{novelId}/storyboard/chapters/order")
    public List<StoryboardChapterDto> reorderChapters(@PathVariable("novelId") Long novelId,
            @Valid @RequestBody SbChapterOrderRequest request) {
        return service.reorderChapters(SecurityUtil.currentMemberId(), novelId, request.getStoryboardChapterIds());
    }

    @PutMapping("/storyboard/chapters/{storyboardChapterId}")
    public StoryboardChapterDto renameChapter(@PathVariable("storyboardChapterId") Long storyboardChapterId,
            @Valid @RequestBody SbChapterRequest request) {
        return service.renameChapter(SecurityUtil.currentMemberId(), storyboardChapterId, request.getTitle());
    }

    @DeleteMapping("/storyboard/chapters/{storyboardChapterId}")
    public ResponseEntity<Void> deleteChapter(@PathVariable("storyboardChapterId") Long storyboardChapterId) {
        service.deleteChapter(SecurityUtil.currentMemberId(), storyboardChapterId);
        return ResponseEntity.noContent().build();
    }

    // ---------- 항목 ----------

    @PostMapping("/storyboard/chapters/{storyboardChapterId}/items")
    public ResponseEntity<StoryboardItemDto> createItem(@PathVariable("storyboardChapterId") Long storyboardChapterId,
            @Valid @RequestBody SbItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createItem(SecurityUtil.currentMemberId(), storyboardChapterId, request));
    }

    @PutMapping("/storyboard/chapters/{storyboardChapterId}/items/order")
    public List<StoryboardItemDto> reorderItems(@PathVariable("storyboardChapterId") Long storyboardChapterId,
            @Valid @RequestBody SbItemOrderRequest request) {
        return service.reorderItems(SecurityUtil.currentMemberId(), storyboardChapterId, request.getItemIds());
    }

    @GetMapping("/storyboard/items/{itemId}")
    public StoryboardItemDetailDto getItem(@PathVariable("itemId") Long itemId) {
        return service.getItem(SecurityUtil.currentMemberId(), itemId);
    }

    @PutMapping("/storyboard/items/{itemId}")
    public StoryboardItemDto updateItem(@PathVariable("itemId") Long itemId, @Valid @RequestBody SbItemRequest request) {
        return service.updateItem(SecurityUtil.currentMemberId(), itemId, request);
    }

    @PutMapping("/storyboard/items/{itemId}/needs-check")
    public StoryboardItemDto setNeedsCheck(@PathVariable("itemId") Long itemId,
            @Valid @RequestBody NeedsCheckRequest request) {
        return service.setNeedsCheck(SecurityUtil.currentMemberId(), itemId, request.getNeedsCheck());
    }

    @PutMapping("/storyboard/items/{itemId}/move")
    public StoryboardItemDto moveItem(@PathVariable("itemId") Long itemId,
            @Valid @RequestBody SbItemMoveRequest request) {
        return service.moveItem(SecurityUtil.currentMemberId(), itemId, request.getStoryboardChapterId());
    }

    @DeleteMapping("/storyboard/items/{itemId}")
    public ResponseEntity<Void> deleteItem(@PathVariable("itemId") Long itemId) {
        service.deleteItem(SecurityUtil.currentMemberId(), itemId);
        return ResponseEntity.noContent().build();
    }

    // ---------- 원고 회차 연결 (N:M) ----------

    @PostMapping("/storyboard/items/{itemId}/chapters")
    public ResponseEntity<List<ItemChapterLinkDto>> link(@PathVariable("itemId") Long itemId,
            @Valid @RequestBody ItemChapterLinkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.linkChapter(SecurityUtil.currentMemberId(),
                itemId, request.getChapterId(), request.getLinkRole()));
    }

    @PutMapping("/storyboard/items/{itemId}/chapters/{chapterId}")
    public List<ItemChapterLinkDto> changeLinkRole(@PathVariable("itemId") Long itemId,
            @PathVariable("chapterId") Long chapterId, @RequestBody LinkRoleRequest request) {
        return service.changeLinkRole(SecurityUtil.currentMemberId(), itemId, chapterId, request.getLinkRole());
    }

    @DeleteMapping("/storyboard/items/{itemId}/chapters/{chapterId}")
    public List<ItemChapterLinkDto> unlink(@PathVariable("itemId") Long itemId,
            @PathVariable("chapterId") Long chapterId) {
        return service.unlinkChapter(SecurityUtil.currentMemberId(), itemId, chapterId);
    }

    /** 원고 회차에 연결된 스토리 항목 (에디터 '연결된 스토리보드 항목' 패널용) */
    @GetMapping("/chapters/{chapterId}/storyboard-items")
    public List<ChapterStoryboardItemDto> itemsForChapter(@PathVariable("chapterId") Long chapterId) {
        return service.getItemsForChapter(SecurityUtil.currentMemberId(), chapterId);
    }

    // ---------- 항목 간 관계 ----------

    @GetMapping("/novels/{novelId}/storyboard/relations")
    public List<StoryboardRelationDto> relations(@PathVariable("novelId") Long novelId) {
        return service.getRelations(SecurityUtil.currentMemberId(), novelId);
    }

    @PostMapping("/novels/{novelId}/storyboard/relations")
    public ResponseEntity<StoryboardRelationDto> createRelation(@PathVariable("novelId") Long novelId,
            @Valid @RequestBody RelationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createRelation(SecurityUtil.currentMemberId(), novelId, request));
    }

    @DeleteMapping("/storyboard/relations/{relationId}")
    public ResponseEntity<Void> deleteRelation(@PathVariable("relationId") Long relationId) {
        service.deleteRelation(SecurityUtil.currentMemberId(), relationId);
        return ResponseEntity.noContent().build();
    }
}
