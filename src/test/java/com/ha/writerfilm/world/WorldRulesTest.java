package com.ha.writerfilm.world;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.ha.writerfilm.common.exception.ApiException;

class WorldRulesTest {

    @Test
    void requiredTextByteLimit() {
        assertEquals("종족", WorldRules.required(" 종족 ", WorldRules.CATEGORY_MAX_BYTES, "카테고리"));
        assertThrows(ApiException.class, () -> WorldRules.required("", WorldRules.CATEGORY_MAX_BYTES, "카테고리"));
        // 한글 17자 = 51바이트 > 50
        assertThrows(ApiException.class,
                () -> WorldRules.required("가".repeat(17), WorldRules.CATEGORY_MAX_BYTES, "카테고리"));
        assertThrows(ApiException.class, () -> WorldRules.required("a\nb", WorldRules.TITLE_MAX_BYTES, "제목"));
    }

    @Test
    void contentNormalization() {
        assertNull(WorldRules.content("  \n "));
        assertEquals("첫 줄\n둘째 줄", WorldRules.content("첫 줄\r\n둘째 줄\n"));
    }

    @Test
    void likeEscape() {
        assertEquals("100\\%\\_a\\\\b", WorldRules.escapeLike("100%_a\\b"));
        assertNull(WorldRules.keyword("  "));
        assertNull(WorldRules.categoryFilter(""));
    }

    @Test
    void relationTypeKeyIgnoresCaseAndSpaces() {
        assertEquals(WorldRules.relationTypeKey(" Ally "), WorldRules.relationTypeKey("ally"));
    }

    @Test
    void relationTargetRules() {
        assertDoesNotThrow(() -> WorldRules.checkRelationTarget(1L, 10L, 2L, 10L));
        ApiException self = assertThrows(ApiException.class, () -> WorldRules.checkRelationTarget(1L, 10L, 1L, 10L));
        assertEquals(HttpStatus.BAD_REQUEST, self.getStatus());
        ApiException otherNovel = assertThrows(ApiException.class,
                () -> WorldRules.checkRelationTarget(1L, 10L, 2L, 11L));
        assertEquals(HttpStatus.BAD_REQUEST, otherNovel.getStatus());
        ApiException missing = assertThrows(ApiException.class,
                () -> WorldRules.checkRelationTarget(1L, 10L, 3L, null));
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatus());
        assertThrows(ApiException.class, () -> WorldRules.checkRelationTarget(1L, 10L, null, null));
    }
}
