package com.ha.writerfilm.storyboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.storyboard.dto.ItemChapterLinkDto;
import com.ha.writerfilm.storyboard.dto.StoryboardChapterDto;
import com.ha.writerfilm.storyboard.dto.StoryboardItemDto;
import com.ha.writerfilm.storyboard.dto.StoryboardRelationDto;

class StoryboardAssemblerTest {

    private static SbItemRow row(long itemId, long sbChapterId, int needsCheck) {
        SbItemRow r = new SbItemRow();
        r.setItemId(itemId);
        r.setNovelId(1L);
        r.setStoryboardChapterId(sbChapterId);
        r.setItemType("FORESHADOW");
        r.setTitle("item" + itemId);
        r.setStatus("PLANNED");
        r.setNeedsCheck(needsCheck);
        r.setDisplayOrder(1);
        return r;
    }

    private static ItemChapterLinkDto link(long itemId, long chapterId, int chapterNo) {
        ItemChapterLinkDto l = new ItemChapterLinkDto();
        l.setItemId(itemId);
        l.setChapterId(chapterId);
        l.setChapterNo(chapterNo);
        l.setLinkRole("SETUP");
        return l;
    }

    private static StoryboardChapterDto chapter(long id, int order) {
        StoryboardChapterDto c = new StoryboardChapterDto();
        c.setStoryboardChapterId(id);
        c.setChapterOrder(order);
        c.setTitle(order + "챕터");
        return c;
    }

    @Test
    void itemsGetTheirLinksAndFlag() {
        List<StoryboardItemDto> items = StoryboardAssembler.toItems(
                List.of(row(101, 1, 0), row(102, 2, 1)),
                List.of(link(101, 11, 1), link(102, 18, 8), link(102, 21, 21)));
        assertEquals(1, items.get(0).getLinks().size());
        assertFalse(items.get(0).isNeedsCheck());
        assertEquals("", items.get(0).getContent());
        assertEquals(2, items.get(1).getLinks().size());
        assertTrue(items.get(1).isNeedsCheck());
    }

    @Test
    void chaptersKeptEvenWithoutItems() {
        List<StoryboardItemDto> items = StoryboardAssembler.toItems(List.of(row(101, 1, 1), row(999, 99, 0)), List.of());
        List<StoryboardChapterDto> chapters = StoryboardAssembler.fillChapters(
                List.of(chapter(1, 1), chapter(2, 2)), items);
        assertEquals(2, chapters.size());
        assertEquals(1, chapters.get(0).getItems().size());
        assertTrue(chapters.get(1).getItems().isEmpty());
    }

    @Test
    void relationEnds() {
        SbRelationRow r = new SbRelationRow();
        r.setRelationId(5L);
        r.setRelationType("CLUE");
        r.setSourceItemId(101L);
        r.setSourceNeedsCheck(1);
        r.setTargetItemId(102L);
        r.setTargetNeedsCheck(0);
        StoryboardRelationDto dto = StoryboardAssembler.toRelation(r);
        assertEquals(101L, dto.getSource().getItemId());
        assertTrue(dto.getSource().isNeedsCheck());
        assertEquals(102L, dto.getTarget().getItemId());
        assertFalse(dto.getTarget().isNeedsCheck());
    }
}
