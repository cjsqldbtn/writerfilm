package com.ha.writerfilm.member;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.common.exception.ApiException;

class MemberPolicyTest {

    @Test
    void penNameIsTrimmedAndLimitedTo20() {
        assertEquals("작가", MemberPolicy.normalizePenName("  작가 "));
        assertEquals("a".repeat(20), MemberPolicy.normalizePenName("a".repeat(20)));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizePenName("a".repeat(21)));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizePenName("   "));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizePenName(null));
    }

    @Test
    void loginIdLimitedTo50() {
        assertEquals("writer", MemberPolicy.normalizeLoginId(" writer "));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizeLoginId("a".repeat(51)));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizeLoginId(""));
    }

    @Test
    void penNameAndLoginIdAreLimitedByUtf8Bytes() {
        // 한글 6자 = 18바이트 OK, 7자 = 21바이트 → VARCHAR2(20) 초과
        assertEquals("가".repeat(6), MemberPolicy.normalizePenName("가".repeat(6)));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizePenName("가".repeat(7)));
        assertEquals("가".repeat(16), MemberPolicy.normalizeLoginId("가".repeat(16)));
        assertThrows(ApiException.class, () -> MemberPolicy.normalizeLoginId("가".repeat(17)));
    }

    @Test
    void passwordMin8AndMax72Bytes() {
        assertDoesNotThrow(() -> MemberPolicy.validatePassword("12345678"));
        assertThrows(ApiException.class, () -> MemberPolicy.validatePassword("1234567"));
        assertThrows(ApiException.class, () -> MemberPolicy.validatePassword(null));
        assertDoesNotThrow(() -> MemberPolicy.validatePassword("a".repeat(72)));
        assertThrows(ApiException.class, () -> MemberPolicy.validatePassword("a".repeat(73)));
        // 한글 25자 = 75바이트
        assertThrows(ApiException.class, () -> MemberPolicy.validatePassword("가".repeat(25)));
    }
}
