package com.ha.writerfilm.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class ContentHashTest {

    @Test
    void sha256FitsColumn() {
        String h = ContentHash.sha256("<p>안녕하세요</p>");
        assertEquals(64, h.length()); // CONTENT_HASH VARCHAR2(64)
        assertTrue(h.matches("[0-9a-f]{64}"));
        assertEquals(h, ContentHash.sha256("<p>안녕하세요</p>"));
        assertNotEquals(h, ContentHash.sha256("<p>안녕하세요.</p>"));
    }

    @Test
    void knownValueAndNull() {
        String empty = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
        assertEquals(empty, ContentHash.sha256(""));
        assertEquals(empty, ContentHash.sha256(null));
    }

    @Test
    void blank() {
        assertTrue(ContentHash.isBlank(null));
        assertTrue(ContentHash.isBlank(""));
        assertTrue(ContentHash.isBlank("<p></p>"));
        assertTrue(ContentHash.isBlank("<p>&nbsp; </p><p><br></p>"));
        assertFalse(ContentHash.isBlank("<p>가</p>"));
    }

    @Test
    void memoValidation() {
        assertNull(VersionServiceImpl.validMemo(null));
        assertNull(VersionServiceImpl.validMemo("   "));
        assertEquals("1차 퇴고", VersionServiceImpl.validMemo("  1차 퇴고 "));
        assertEquals("가".repeat(166), VersionServiceImpl.validMemo("가".repeat(166))); // 498바이트
        assertThrows(ApiException.class, () -> VersionServiceImpl.validMemo("가".repeat(167)));
    }
}
