package com.ha.writerfilm.dashboard.habit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GrassLevelTest {
    @Test
    void 설계서_색상_기준_경계값() {
        assertEquals(0, GrassLevel.of(0));
        assertEquals(1, GrassLevel.of(1));
        assertEquals(1, GrassLevel.of(499));
        assertEquals(2, GrassLevel.of(500));
        assertEquals(2, GrassLevel.of(999));
        assertEquals(3, GrassLevel.of(1000));
        assertEquals(3, GrassLevel.of(1999));
        assertEquals(4, GrassLevel.of(2000));
        assertEquals(4, GrassLevel.of(2999));
        assertEquals(5, GrassLevel.of(3000));
        assertEquals(5, GrassLevel.of(100_000));
    }
}
