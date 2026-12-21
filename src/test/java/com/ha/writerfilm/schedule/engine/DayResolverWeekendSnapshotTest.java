package com.ha.writerfilm.schedule.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;

/** v4.2: 주말 제외 옵션(설계서 5.3 우선순위 6)과 지난 날짜 스냅샷(N3) 판정 */
class DayResolverWeekendSnapshotTest {
    private static final Long MEMBER = 1L;
    private static final Long NOVEL = 10L;
    private static final Long OTHER_NOVEL = 20L;
    // 2026-12-19 = 토요일, 2026-12-20 = 일요일, 2026-12-21 = 월요일
    private static final LocalDate SATURDAY = LocalDate.of(2026, 12, 19);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);

    private long seq = 1;

    private DayRuleDto rule(Long novelId, int dow, DayType type) {
        return new DayRuleDto(seq++, novelId, dow, type, "rule-memo", 1);
    }

    private DayExceptionDto ex(Long novelId, LocalDate date, DayType type) {
        return new DayExceptionDto(seq++, novelId, date, type, "사유", "ex-memo", 1);
    }

    private static DaySnapshotDto snap(Long novelId, LocalDate date, DayType type, Scope scope, boolean weekend) {
        return new DaySnapshotDto(MEMBER, novelId, date, type, scope, type == null ? null : "snap-memo", weekend);
    }

    private static DayResolver weekendResolver(Long novelId, List<DayRuleDto> rules, List<DayExceptionDto> exs) {
        return new DayResolver(novelId, rules, exs, List.of(), true);
    }

    // ---------------- 주말 제외 옵션 ----------------

    @Test
    void 주말_옵션이_켜지면_토일은_주말_제외() {
        DayResolver r = weekendResolver(null, List.of(), List.of());
        for (LocalDate d : List.of(SATURDAY, SUNDAY)) {
            DayStatus s = r.resolve(d);
            assertFalse(s.writable());
            assertEquals(DayKind.WEEKEND_REST, s.kind());
            assertEquals("주말 제외", s.kind().getLabel());
            assertEquals(SourceType.WEEKEND_OPTION, s.source().type());
            assertNull(s.source().scope());
            assertEquals("주말 제외 옵션", s.source().describe());
            assertFalse(s.conflict());
            assertFalse(s.snapshotApplied());
        }
        assertTrue(r.resolve(MONDAY).writable());
    }

    @Test
    void 주말_옵션이_꺼져_있으면_기본_집필일() {
        DayStatus s = new DayResolver(null, List.of(), List.of(), List.of(), false).resolve(SATURDAY);
        assertEquals(DayKind.WRITING_DAY, s.kind());
    }

    @Test
    void WORK_요일_규칙이_주말_옵션보다_우선하며_충돌이_아님() {
        DayStatus s = weekendResolver(null, List.of(rule(null, 6, DayType.WORK)), List.of()).resolve(SATURDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertEquals(SourceType.WEEKLY_RULE, s.source().type());
        assertTrue(s.overridden().isEmpty());
        assertFalse(s.conflict());
    }

    @Test
    void 작품_WORK_규칙은_공통_REST_규칙과_주말_옵션을_모두_이김() {
        DayStatus s = weekendResolver(NOVEL, List.of(rule(NOVEL, 7, DayType.WORK), rule(null, 7, DayType.REST)),
                List.of()).resolve(SUNDAY);
        assertTrue(s.writable());
        assertEquals(1, s.overridden().size());
        assertEquals(Scope.GLOBAL, s.overridden().get(0).scope());
        assertTrue(s.conflict());
    }

    @Test
    void REST_요일_규칙이_있으면_정기휴식이_이기고_주말_옵션은_무시된_설정() {
        DayStatus s = weekendResolver(null, List.of(rule(null, 7, DayType.REST)), List.of()).resolve(SUNDAY);
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertEquals(1, s.overridden().size());
        assertEquals(SourceType.WEEKEND_OPTION, s.overridden().get(0).type());
        assertFalse(s.conflict());
    }

    @Test
    void WORK_예외가_주말_옵션보다_우선하며_충돌로_표시() {
        DayStatus s = weekendResolver(null, List.of(), List.of(ex(null, SATURDAY, DayType.WORK))).resolve(SATURDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.EXCEPTION_WORK, s.kind());
        assertEquals(SourceType.WEEKEND_OPTION, s.overridden().get(0).type());
        assertTrue(s.conflict());
    }

    @Test
    void REST_예외는_주말에도_일회성_휴식() {
        DayStatus s = weekendResolver(NOVEL, List.of(), List.of(ex(NOVEL, SUNDAY, DayType.REST))).resolve(SUNDAY);
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
        assertFalse(s.conflict());
    }

    @Test
    void 주말_한주_집필가능일_계산() {
        DayResolver r = weekendResolver(null, List.of(), List.of());
        assertEquals(5, DayResolver.countWritable(r.resolveRange(MONDAY, MONDAY.plusDays(6))));
    }

    // ---------------- 스냅샷 ----------------

    @Test
    void 공통_스냅샷이_있으면_현재_규칙_대신_스냅샷() {
        // 현재: 토요일 REST 규칙. 당시: 규칙 없음 → 집필일
        DayResolver r = new DayResolver(null, List.of(rule(null, 6, DayType.REST)), List.of(),
                List.of(snap(null, SATURDAY, null, null, false)), false);
        DayStatus s = r.resolve(SATURDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertTrue(s.snapshotApplied());
        // 스냅샷이 없는 다음 주 토요일은 현재 규칙
        DayStatus next = r.resolve(SATURDAY.plusDays(7));
        assertEquals(DayKind.REGULAR_REST, next.kind());
        assertFalse(next.snapshotApplied());
    }

    @Test
    void 스냅샷의_규칙과_메모를_복원하며_ID는_없음() {
        DayStatus s = new DayResolver(null, List.of(), List.of(),
                List.of(snap(null, MONDAY, DayType.REST, Scope.GLOBAL, false)), false).resolve(MONDAY);
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertEquals(Scope.GLOBAL, s.source().scope());
        assertNull(s.source().id());
        assertEquals("snap-memo", s.source().memo());
    }

    @Test
    void 스냅샷의_주말_제외를_현재_설정과_무관하게_적용() {
        // 당시 주말 제외 ON, 현재 OFF
        DayStatus s = new DayResolver(null, List.of(), List.of(),
                List.of(snap(null, SUNDAY, null, null, true)), false).resolve(SUNDAY);
        assertEquals(DayKind.WEEKEND_REST, s.kind());
        // 당시 OFF, 현재 ON
        DayStatus s2 = new DayResolver(null, List.of(), List.of(),
                List.of(snap(null, SUNDAY, null, null, false)), true).resolve(SUNDAY);
        assertEquals(DayKind.WRITING_DAY, s2.kind());
    }

    @Test
    void 날짜_예외는_스냅샷과_무관하게_항상_현재값() {
        DayStatus s = new DayResolver(null, List.of(), List.of(ex(null, MONDAY, DayType.REST)),
                List.of(snap(null, MONDAY, DayType.WORK, Scope.GLOBAL, false)), false).resolve(MONDAY);
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
        assertTrue(s.conflict());
        assertTrue(s.snapshotApplied());
    }

    @Test
    void 작품_스냅샷이_작품_범위_규칙계층을_대체() {
        DayResolver r = new DayResolver(NOVEL, List.of(rule(NOVEL, 1, DayType.WORK), rule(null, 1, DayType.WORK)),
                List.of(), List.of(snap(NOVEL, MONDAY, DayType.REST, Scope.NOVEL, false),
                        snap(null, MONDAY, DayType.WORK, Scope.GLOBAL, false)),
                false);
        DayStatus s = r.resolve(MONDAY);
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertEquals(Scope.NOVEL, s.source().scope());
        assertTrue(s.snapshotApplied());
    }

    @Test
    void 작품_스냅샷이_없으면_현재_작품_규칙과_공통_스냅샷() {
        // 공통 스냅샷: 당시 공통 REST + 주말 제외. 현재 작품 규칙 없음 → 공통 스냅샷 그대로
        DayResolver r = new DayResolver(NOVEL, List.of(rule(null, 7, DayType.WORK)), List.of(),
                List.of(snap(null, SUNDAY, DayType.REST, Scope.GLOBAL, true)), false);
        DayStatus s = r.resolve(SUNDAY);
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertEquals(Scope.GLOBAL, s.source().scope());
        assertTrue(s.snapshotApplied());

        // 현재 작품 WORK 규칙이 있으면 작품 규칙이 이기고 스냅샷의 주말 제외는 적용하지 않음
        DayResolver r2 = new DayResolver(NOVEL, List.of(rule(NOVEL, 7, DayType.WORK)), List.of(),
                List.of(snap(null, SUNDAY, DayType.REST, Scope.GLOBAL, true)), false);
        DayStatus s2 = r2.resolve(SUNDAY);
        assertTrue(s2.writable());
        assertEquals(Scope.NOVEL, s2.source().scope());
        assertEquals(1, s2.overridden().size());
    }

    @Test
    void 다른_작품의_스냅샷은_무시() {
        DayStatus s = new DayResolver(NOVEL, List.of(), List.of(),
                List.of(snap(OTHER_NOVEL, MONDAY, DayType.REST, Scope.NOVEL, false)), false).resolve(MONDAY);
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertFalse(s.snapshotApplied());
    }

    // ---------------- ruleLayer (스냅샷 고정 값) ----------------

    @Test
    void ruleLayer는_예외를_제외한_규칙계층_결과() {
        DayResolver r = new DayResolver(NOVEL, List.of(rule(NOVEL, 7, DayType.REST), rule(null, 7, DayType.WORK)),
                List.of(ex(NOVEL, SUNDAY, DayType.WORK)), List.of(), true);
        DayResolver.RuleLayer l = r.ruleLayer(SUNDAY);
        assertEquals(DayType.REST, l.ruleDayType());
        assertEquals(Scope.NOVEL, l.ruleScope());
        assertEquals("rule-memo", l.ruleMemo());
        assertTrue(l.weekendExcluded());
    }

    @Test
    void ruleLayer_WORK_규칙이면_주말_미적용_규칙없으면_null() {
        DayResolver r = new DayResolver(null, List.of(rule(null, 6, DayType.WORK)), List.of(), List.of(), true);
        assertFalse(r.ruleLayer(SATURDAY).weekendExcluded());
        DayResolver.RuleLayer sun = r.ruleLayer(SUNDAY);
        assertNull(sun.ruleDayType());
        assertNull(sun.ruleScope());
        assertTrue(sun.weekendExcluded());
        DayResolver.RuleLayer mon = r.ruleLayer(MONDAY);
        assertNull(mon.ruleDayType());
        assertFalse(mon.weekendExcluded());
    }
}
