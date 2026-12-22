package com.ha.writerfilm.storyboard;

import java.util.List;

import com.ha.writerfilm.storyboard.dto.ChapterStoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.RelationCreateRequest;
import com.ha.writerfilm.storyboard.dto.SbItemRequest;
import com.ha.writerfilm.storyboard.dto.StoryboardBoardDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDetailDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.StoryboardRelationDto;

/** 회차별 스토리보드 (설계서 5.6) */
public interface StoryboardService {

    StoryboardBoardDto getBoard(Long memberId, Long novelId, boolean needsCheckOnly);

    List<StoryboardItemDto> getNeedsCheckItems(Long memberId, Long novelId);

    // 챕터
    StoryboardChapterDto createChapter(Long memberId, Long novelId, String title);

    StoryboardChapterDto renameChapter(Long memberId, Long storyboardChapterId, String title);

    void deleteChapter(Long memberId, Long storyboardChapterId);

    List<StoryboardChapterDto> reorderChapters(Long memberId, Long novelId, List<Long> storyboardChapterIds);

    // 항목
    StoryboardItemDetailDto getItem(Long memberId, Long itemId);

    StoryboardItemDto createItem(Long memberId, Long storyboardChapterId, SbItemRequest request);

    StoryboardItemDto updateItem(Long memberId, Long itemId, SbItemRequest request);

    StoryboardItemDto setNeedsCheck(Long memberId, Long itemId, boolean needsCheck);

    StoryboardItemDto moveItem(Long memberId, Long itemId, Long targetStoryboardChapterId);

    void deleteItem(Long memberId, Long itemId);

    List<StoryboardItemDto> reorderItems(Long memberId, Long storyboardChapterId, List<Long> itemIds);

    // 원고 회차 연결
    List<ItemChapterLinkDto> linkChapter(Long memberId, Long itemId, Long chapterId, String linkRole);

    List<ItemChapterLinkDto> changeLinkRole(Long memberId, Long itemId, Long chapterId, String linkRole);

    List<ItemChapterLinkDto> unlinkChapter(Long memberId, Long itemId, Long chapterId);

    List<ChapterStoryboardItemDto> getItemsForChapter(Long memberId, Long chapterId);

    // 항목 간 관계
    List<StoryboardRelationDto> getRelations(Long memberId, Long novelId);

    StoryboardRelationDto createRelation(Long memberId, Long novelId, RelationCreateRequest request);

    void deleteRelation(Long memberId, Long relationId);
}
