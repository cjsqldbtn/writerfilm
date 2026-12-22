package com.ha.writerfilm.storyboard;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;

class StoryboardPolicyTest {

    @Test
    void titleTrimmedAndValidated() {
        assertEquals("1챕터", StoryboardPolicy.title("  1챕터 ", "챕터 제목"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.title("   ", "챕터 제목"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.title(null, "챕터 제목"));
        // 한글 67자 = 201바이트 > 200
        assertThrows(ApiException.class, () -> StoryboardPolicy.title("가".repeat(67), "항목 제목"));
        assertDoesNotThrow(() -> StoryboardPolicy.title("가".repeat(66), "항목 제목"));
    }

    @Test
    void orderMustMatchFullSet() {
        List<Long> existing = List.of(1L, 2L, 3L);
        assertDoesNotThrow(() -> StoryboardPolicy.validateOrder(List.of(3L, 1L, 2L), existing, "ids"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateOrder(List.of(3L, 1L), existing, "ids"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateOrder(List.of(3L, 1L, 9L), existing, "ids"));
        assertThrows(ApiException.class,
                () -> StoryboardPolicy.validateOrder(List.of(3L, 1L, 2L, 1L), existing, "ids"));
        assertThrows(ApiException.class,
                () -> StoryboardPolicy.validateOrder(Arrays.asList(1L, null, 3L), existing, "ids"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateOrder(List.of(), existing, "ids"));
    }

    @Test
    void emptyOrderAllowedWhenNothingExists() {
        assertDoesNotThrow(() -> StoryboardPolicy.validateOrder(List.of(), List.of(), "ids"));
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateOrder(List.of(1L), List.of(), "ids"));
    }

    @Test
    void relationValid() {
        assertDoesNotThrow(() -> StoryboardPolicy.validateRelation(1L, 2L, 10L, 10L, 10L, 0));
    }

    @Test
    void relationRejectsSelf() {
        ApiException e = assertThrows(ApiException.class,
                () -> StoryboardPolicy.validateRelation(1L, 1L, 10L, 10L, 10L, 0));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void relationRejectsOtherNovel() {
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateRelation(1L, 2L, 10L, 10L, 11L, 0));
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateRelation(1L, 2L, 10L, 11L, 11L, 0));
    }

    @Test
    void relationRejectsDuplicateWithConflict() {
        ApiException e = assertThrows(ApiException.class,
                () -> StoryboardPolicy.validateRelation(1L, 2L, 10L, 10L, 10L, 1));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void relationRequiresBothIds() {
        assertThrows(ApiException.class, () -> StoryboardPolicy.validateRelation(null, 2L, 10L, 10L, 10L, 0));
    }

    @Test
    void linkValidation() {
        assertDoesNotThrow(() -> StoryboardPolicy.validateLink(10L, 10L, false));
        ApiException other = assertThrows(ApiException.class, () -> StoryboardPolicy.validateLink(10L, 11L, false));
        assertEquals(HttpStatus.BAD_REQUEST, other.getStatus());
        ApiException dup = assertThrows(ApiException.class, () -> StoryboardPolicy.validateLink(10L, 10L, true));
        assertEquals(HttpStatus.CONFLICT, dup.getStatus());
    }

    @Test
    void flag() {
        assertEquals(1, StoryboardPolicy.toFlag(true));
        assertEquals(0, StoryboardPolicy.toFlag(false));
        assertEquals(0, StoryboardPolicy.toFlag(null));
    }
}
