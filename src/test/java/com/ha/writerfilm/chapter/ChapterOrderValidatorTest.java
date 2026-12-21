package com.ha.writerfilm.chapter;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class ChapterOrderValidatorTest {
    private final List<Long> existing = List.of(10L, 20L, 30L);

    @Test
    void validPermutation() {
        assertDoesNotThrow(() -> ChapterOrderValidator.validate(List.of(30L, 10L, 20L), existing));
    }

    @Test
    void missingChapter() {
        assertThrows(ApiException.class, () -> ChapterOrderValidator.validate(List.of(30L, 10L), existing));
    }

    @Test
    void foreignChapter() {
        assertThrows(ApiException.class, () -> ChapterOrderValidator.validate(List.of(30L, 10L, 99L), existing));
    }

    @Test
    void duplicate() {
        assertThrows(ApiException.class,
                () -> ChapterOrderValidator.validate(List.of(30L, 10L, 20L, 10L), existing));
    }

    @Test
    void nullOrEmpty() {
        assertThrows(ApiException.class, () -> ChapterOrderValidator.validate(List.of(), existing));
        assertThrows(ApiException.class, () -> ChapterOrderValidator.validate(Arrays.asList(10L, null, 30L), existing));
    }
}
