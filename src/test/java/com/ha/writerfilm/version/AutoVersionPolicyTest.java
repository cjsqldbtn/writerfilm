package com.ha.writerfilm.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.version.AutoVersionPolicy.Change;
import com.ha.writerfilm.version.AutoVersionPolicy.Decision;
import com.ha.writerfilm.version.AutoVersionPolicy.LastVersion;

class AutoVersionPolicyTest {
    private final AutoVersionPolicy policy = AutoVersionPolicy.defaults(); // 10분, 500자, 10개

    private static LastVersion last(long minutes, String hash) {
        return new LastVersion(Duration.ofMinutes(minutes), hash);
    }

    private static Change small(String oldHash, String newHash) {
        return new Change(oldHash, false, newHash, false, 10);
    }

    @Test
    void defaults() {
        assertEquals(Duration.ofMinutes(10), policy.interval());
        assertEquals(500, policy.largeChangeChars());
        assertEquals(10, policy.autoKeep());
    }

    @Test
    void noVersionAndEmptyOld_snapshotsNewContent() {
        assertEquals(Decision.AFTER, policy.decide(null, new Change("e", true, "n", false, 3)));
    }

    @Test
    void noVersionAndEmptyBoth_none() {
        assertEquals(Decision.NONE, policy.decide(null, new Change("e", true, "e2", true, 0)));
    }

    @Test
    void noVersionAndExistingOld_keepsOriginalFirst() {
        assertEquals(Decision.BEFORE, policy.decide(null, small("o", "n")));
    }

    @Test
    void withinInterval_smallChange_none() {
        assertEquals(Decision.NONE, policy.decide(last(3, "v"), small("o", "n")));
    }

    @Test
    void intervalPassed_snapshotsNewContent() {
        assertEquals(Decision.AFTER, policy.decide(last(10, "v"), small("o", "n")));
        assertEquals(Decision.AFTER, policy.decide(last(120, "v"), small("o", "n")));
    }

    @Test
    void intervalPassed_butSameAsLastVersion_none() {
        // 되돌리기로 마지막 버전과 같은 본문이 된 경우
        assertEquals(Decision.NONE, policy.decide(last(30, "n"), small("o", "n")));
    }

    @Test
    void intervalPassed_butNewBlank_none() {
        assertEquals(Decision.NONE, policy.decide(last(30, "v"), new Change("o", false, "e", true, 10)));
    }

    @Test
    void largeChange_keepsStateBeforeChange() {
        Change big = new Change("o", false, "n", false, 500);
        assertEquals(Decision.BEFORE, policy.decide(last(1, "v"), big));
        // 시간 간격이 지났어도 큰 변경이면 직전 상태를 우선 보관
        assertEquals(Decision.BEFORE, policy.decide(last(60, "v"), big));
    }

    @Test
    void largeDeletionToBlank_keepsStateBeforeChange() {
        assertEquals(Decision.BEFORE, policy.decide(last(1, "v"), new Change("o", false, "e", true, 3000)));
    }

    @Test
    void largeChange_oldAlreadyVersioned_fallsBackToInterval() {
        Change big = new Change("v", false, "n", false, 800);
        assertEquals(Decision.NONE, policy.decide(last(1, "v"), big));
        assertEquals(Decision.AFTER, policy.decide(last(11, "v"), big));
    }

    @Test
    void largeChange_fromBlank_isNotBefore() {
        // 빈 원고에 큰 붙여넣기: 직전(빈) 본문은 보관할 가치가 없다
        assertEquals(Decision.NONE, policy.decide(last(1, "v"), new Change("e", true, "n", false, 2000)));
    }

    @Test
    void justBelowLargeThreshold_none() {
        assertEquals(Decision.NONE, policy.decide(last(1, "v"), new Change("o", false, "n", false, 499)));
    }

    @Test
    void unknownElapsed_treatedAsNotPassed() {
        assertEquals(Decision.NONE, policy.decide(new LastVersion(null, "v"), small("o", "n")));
    }

    @Test
    void lastVersionWithoutHash_isDifferent() {
        assertEquals(Decision.AFTER, policy.decide(last(15, null), small("o", "n")));
    }

    @Test
    void customPolicy() {
        AutoVersionPolicy p = new AutoVersionPolicy(Duration.ofMinutes(1), 50, 5);
        assertEquals(Decision.AFTER, p.decide(last(1, "v"), small("o", "n")));
        assertEquals(Decision.BEFORE, p.decide(last(0, "v"), new Change("o", false, "n", false, 50)));
    }

    @Test
    void invalidPolicy() {
        assertThrows(IllegalArgumentException.class, () -> new AutoVersionPolicy(Duration.ZERO, 500, 50));
        assertThrows(IllegalArgumentException.class, () -> new AutoVersionPolicy(Duration.ofMinutes(1), 0, 50));
        assertThrows(IllegalArgumentException.class, () -> new AutoVersionPolicy(Duration.ofMinutes(1), 500, 0));
    }
}
