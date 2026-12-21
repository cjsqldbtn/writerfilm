package com.ha.writerfilm.novel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class NovelProgressTest {

    @Test
    void rate() {
        assertEquals(50.0, NovelProgress.rate(50_000, 100_000L));
        assertEquals(33.3, NovelProgress.rate(1, 3L));
        assertEquals(66.7, NovelProgress.rate(2, 3L));
        assertEquals(0.0, NovelProgress.rate(0, 100L));
    }

    @Test
    void canExceed100() {
        assertEquals(150.0, NovelProgress.rate(150, 100L));
    }

    @Test
    void zeroOrMissingTargetIsNull() {
        assertNull(NovelProgress.rate(100, 0L));
        assertNull(NovelProgress.rate(100, null));
    }

    @Test
    void statusParse() {
        assertEquals(NovelStatus.WRITING, NovelStatus.parse(" writing "));
        assertThrows(ApiException.class, () -> NovelStatus.parse("DONE"));
        assertThrows(ApiException.class, () -> NovelStatus.parse(""));
    }
}
