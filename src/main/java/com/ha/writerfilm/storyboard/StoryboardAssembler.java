package com.ha.writerfilm.storyboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.RelationEndDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.StoryboardRelationDto;

/** 조회 행을 응답 DTO로 조립한다 (DB 없이 동작하는 순수 로직) */
public final class StoryboardAssembler {

    private StoryboardAssembler() {
    }

    public static StoryboardItemDto toItem(SbItemRow row, List<ItemChapterLinkDto> links) {
        StoryboardItemDto dto = new StoryboardItemDto();
        copy(row, dto);
        dto.setLinks(links == null ? new ArrayList<>() : new ArrayList<>(links));
        return dto;
    }

    static void copy(SbItemRow row, StoryboardItemDto dto) {
        dto.setItemId(row.getItemId());
        dto.setNovelId(row.getNovelId());
        dto.setStoryboardChapterId(row.getStoryboardChapterId());
        dto.setStoryboardChapterTitle(row.getStoryboardChapterTitle());
        dto.setStoryboardChapterOrder(row.getStoryboardChapterOrder());
        dto.setItemType(row.getItemType());
        dto.setTitle(row.getTitle());
        dto.setContent(row.getContent() == null ? "" : row.getContent());
        dto.setStatus(row.getStatus());
        dto.setNeedsCheck(flag(row.getNeedsCheck()));
        dto.setDisplayOrder(row.getDisplayOrder());
    }

    /** 항목 ID별 연결 목록 (입력 순서 유지) */
    public static Map<Long, List<ItemChapterLinkDto>> groupLinks(List<ItemChapterLinkDto> links) {
        Map<Long, List<ItemChapterLinkDto>> byItem = new LinkedHashMap<>();
        for (ItemChapterLinkDto link : links) {
            byItem.computeIfAbsent(link.getItemId(), k -> new ArrayList<>()).add(link);
        }
        return byItem;
    }

    public static List<StoryboardItemDto> toItems(List<SbItemRow> rows, List<ItemChapterLinkDto> links) {
        Map<Long, List<ItemChapterLinkDto>> byItem = groupLinks(links);
        List<StoryboardItemDto> items = new ArrayList<>(rows.size());
        for (SbItemRow row : rows) {
            items.add(toItem(row, byItem.get(row.getItemId())));
        }
        return items;
    }

    /**
     * 챕터마다 소속 항목을 채운다. 항목이 없는 챕터도 빈 목록으로 남는다(필터 중에도 챕터 구조는 보이도록).
     * 챕터 목록에 없는 항목은 버린다.
     */
    public static List<StoryboardChapterDto> fillChapters(List<StoryboardChapterDto> chapters,
            List<StoryboardItemDto> items) {
        Map<Long, StoryboardChapterDto> byId = new LinkedHashMap<>();
        for (StoryboardChapterDto chapter : chapters) {
            chapter.setItems(new ArrayList<>());
            byId.put(chapter.getStoryboardChapterId(), chapter);
        }
        for (StoryboardItemDto item : items) {
            StoryboardChapterDto chapter = byId.get(item.getStoryboardChapterId());
            if (chapter != null) {
                chapter.getItems().add(item);
            }
        }
        return chapters;
    }

    public static StoryboardRelationDto toRelation(SbRelationRow row) {
        StoryboardRelationDto dto = new StoryboardRelationDto();
        dto.setRelationId(row.getRelationId());
        dto.setRelationType(row.getRelationType());

        RelationEndDto source = new RelationEndDto();
        source.setItemId(row.getSourceItemId());
        source.setTitle(row.getSourceTitle());
        source.setItemType(row.getSourceItemType());
        source.setStatus(row.getSourceStatus());
        source.setNeedsCheck(flag(row.getSourceNeedsCheck()));
        source.setStoryboardChapterId(row.getSourceStoryboardChapterId());
        source.setStoryboardChapterTitle(row.getSourceStoryboardChapterTitle());
        dto.setSource(source);

        RelationEndDto target = new RelationEndDto();
        target.setItemId(row.getTargetItemId());
        target.setTitle(row.getTargetTitle());
        target.setItemType(row.getTargetItemType());
        target.setStatus(row.getTargetStatus());
        target.setNeedsCheck(flag(row.getTargetNeedsCheck()));
        target.setStoryboardChapterId(row.getTargetStoryboardChapterId());
        target.setStoryboardChapterTitle(row.getTargetStoryboardChapterTitle());
        dto.setTarget(target);
        return dto;
    }

    public static List<StoryboardRelationDto> toRelations(List<SbRelationRow> rows) {
        List<StoryboardRelationDto> list = new ArrayList<>(rows.size());
        for (SbRelationRow row : rows) {
            list.add(toRelation(row));
        }
        return list;
    }

    static boolean flag(Integer value) {
        return value != null && value != 0;
    }
}
