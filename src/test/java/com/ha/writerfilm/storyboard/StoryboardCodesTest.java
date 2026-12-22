package com.ha.writerfilm.storyboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class StoryboardCodesTest {

    @Test
    void itemTypeRequired() {
        assertEquals(StoryboardItemType.FORESHADOW, StoryboardItemType.parse(" foreshadow "));
        assertThrows(ApiException.class, () -> StoryboardItemType.parse(null));
        assertThrows(ApiException.class, () -> StoryboardItemType.parse("복선"));
    }

    @Test
    void statusDefaultsToPlanned() {
        assertEquals(StoryboardItemStatus.PLANNED, StoryboardItemStatus.parse(null));
        assertEquals(StoryboardItemStatus.PLANNED, StoryboardItemStatus.parse(" "));
        assertEquals(StoryboardItemStatus.DONE, StoryboardItemStatus.parse("DONE"));
        assertThrows(ApiException.class, () -> StoryboardItemStatus.parse("FINISHED"));
    }

    @Test
    void linkRoleDefaultsToRelated() {
        assertEquals(StoryboardLinkRole.RELATED, StoryboardLinkRole.parse(null));
        assertEquals(StoryboardLinkRole.SETUP, StoryboardLinkRole.parse("setup"));
        assertThrows(ApiException.class, () -> StoryboardLinkRole.parse("X"));
    }

    @Test
    void relationTypeRequired() {
        assertEquals(StoryboardRelationType.RESOLUTION, StoryboardRelationType.parse("RESOLUTION"));
        assertThrows(ApiException.class, () -> StoryboardRelationType.parse(""));
        assertThrows(ApiException.class, () -> StoryboardRelationType.parse("SETUP"));
    }
}
