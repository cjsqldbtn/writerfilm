package com.ha.writerfilm.schedule.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.DayExceptionDto;
import com.ha.writerfilm.schedule.dto.DayRuleDto;

class DayResolverTest {
    private static final Long NOVEL = 10L;
    private static final Long OTHER_NOVEL = 20L;
    // 2026-12-20 = 일요일, 2026-12-21 = 월요일
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);

    private long seq = 1;

    private DayRuleDto rule(Long novelId, int dow, DayType type) {
        return new DayRuleDto(seq++, novelId, dow, type, "rule-memo", 1);
    }

    private DayExceptionDto ex(Long novelId, LocalDate date, DayType type) {
        return new DayExceptionDto(seq++, novelId, date, type, "사유", "ex-memo", 1);
    }

    private static DayResolver resolver(Long novelId, List<DayRuleDto> rules, List<DayExceptionDto> exs) {
        return new DayResolver(novelId, rules, exs);
    }

    @Test
    void 설정이_없으면_기본_집필일() {
        DayStatus s = resolver(NOVEL, List.of(), List.of()).resolve(MONDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertEquals(SourceType.DEFAULT, s.source().type());
        assertNull(s.source().scope());
        assertEquals(1, s.dayOfWeek());
        assertFalse(s.conflict());
        assertTrue(s.overridden().isEmpty());
    }

    @Test
    void null_컬렉션도_허용() {
        DayStatus s = new DayResolver(null, null, null).resolve(SUNDAY);
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertEquals(7, s.dayOfWeek());
    }

    @Test
    void 요일은_자바에서_월1_일7로_계산() {
        DayResolver r = resolver(null, List.of(), List.of());
        for (int i = 0; i < 7; i++) {
            LocalDate d = MONDAY.plusDays(i);
            assertEquals(i + 1, r.resolve(d).dayOfWeek());
        }
    }

    @Test
    void 전체공통_정기휴식() {
        DayStatus s = resolver(null, List.of(rule(null, 7, DayType.REST)), List.of()).resolve(SUNDAY);
        assertFalse(s.writable());
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertEquals(Scope.GLOBAL, s.source().scope());
        assertEquals(SourceType.WEEKLY_RULE, s.source().type());
        assertEquals("rule-memo", s.source().memo());
    }

    @Test
    void 정기휴식은_해당_요일에만_적용() {
        DayResolver r = resolver(null, List.of(rule(null, 7, DayType.REST)), List.of());
        assertTrue(r.resolve(MONDAY).writable());
        assertFalse(r.resolve(SUNDAY.plusWeeks(1)).writable());
    }

    @Test
    void 작품_WORK_규칙이_전체공통_REST_규칙보다_우선() {
        DayStatus s = resolver(NOVEL, List.of(rule(null, 7, DayType.REST), rule(NOVEL, 7, DayType.WORK)), List.of())
                .resolve(SUNDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertEquals(Scope.NOVEL, s.source().scope());
        assertTrue(s.conflict());
        assertEquals(1, s.overridden().size());
        assertEquals(Scope.GLOBAL, s.overridden().get(0).scope());
    }

    @Test
    void 작품_REST_규칙이_전체공통_WORK_규칙보다_우선() {
        DayStatus s = resolver(NOVEL, List.of(rule(null, 1, DayType.WORK), rule(NOVEL, 1, DayType.REST)), List.of())
                .resolve(MONDAY);
        assertFalse(s.writable());
        assertEquals(DayKind.REGULAR_REST, s.kind());
        assertTrue(s.conflict());
    }

    @Test
    void 전체보기에서는_작품_설정을_무시() {
        DayResolver r = resolver(null, List.of(rule(NOVEL, 1, DayType.REST)), List.of(ex(NOVEL, SUNDAY, DayType.REST)));
        assertTrue(r.resolve(MONDAY).writable());
        assertTrue(r.resolve(SUNDAY).writable());
    }

    @Test
    void 다른_작품의_설정은_무시() {
        DayResolver r = resolver(NOVEL, List.of(rule(OTHER_NOVEL, 1, DayType.REST)),
                List.of(ex(OTHER_NOVEL, SUNDAY, DayType.REST)));
        assertEquals(DayKind.WRITING_DAY, r.resolve(MONDAY).kind());
        assertEquals(DayKind.WRITING_DAY, r.resolve(SUNDAY).kind());
    }

    @Test
    void 일회성_휴식_예외() {
        DayStatus s = resolver(NOVEL, List.of(), List.of(ex(NOVEL, MONDAY, DayType.REST))).resolve(MONDAY);
        assertFalse(s.writable());
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
        assertEquals("사유", s.source().reason());
        assertFalse(s.conflict());
    }

    @Test
    void 예외_집필일이_정기휴식보다_우선() {
        DayStatus s = resolver(NOVEL, List.of(rule(null, 7, DayType.REST), rule(NOVEL, 7, DayType.REST)),
                List.of(ex(null, SUNDAY, DayType.WORK))).resolve(SUNDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.EXCEPTION_WORK, s.kind());
        assertEquals(Scope.GLOBAL, s.source().scope());
        assertTrue(s.conflict());
        assertEquals(2, s.overridden().size());
        // 무시된 설정은 우선순위 순: 작품 규칙 → 전체 규칙
        assertEquals(Scope.NOVEL, s.overridden().get(0).scope());
        assertEquals(Scope.GLOBAL, s.overridden().get(1).scope());
    }

    @Test
    void 작품_예외가_전체공통_예외보다_우선() {
        DayStatus s = resolver(NOVEL, List.of(),
                List.of(ex(null, MONDAY, DayType.REST), ex(NOVEL, MONDAY, DayType.WORK))).resolve(MONDAY);
        assertTrue(s.writable());
        assertEquals(DayKind.EXCEPTION_WORK, s.kind());
        assertEquals(Scope.NOVEL, s.source().scope());
        assertTrue(s.conflict());
        assertEquals(SourceType.DATE_EXCEPTION, s.overridden().get(0).type());
    }

    @Test
    void 작품_휴식_예외가_전체공통_예외집필일을_덮어씀() {
        DayStatus s = resolver(NOVEL, List.of(),
                List.of(ex(null, MONDAY, DayType.WORK), ex(NOVEL, MONDAY, DayType.REST))).resolve(MONDAY);
        assertFalse(s.writable());
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
    }

    @Test
    void 전체공통_휴식예외가_작품_WORK_규칙보다_우선() {
        DayStatus s = resolver(NOVEL, List.of(rule(NOVEL, 1, DayType.WORK)), List.of(ex(null, MONDAY, DayType.REST)))
                .resolve(MONDAY);
        assertFalse(s.writable());
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
        assertTrue(s.conflict());
    }

    @Test
    void 같은_유형의_하위설정은_충돌이_아님() {
        DayStatus s = resolver(NOVEL, List.of(rule(null, 7, DayType.REST)), List.of(ex(NOVEL, SUNDAY, DayType.REST)))
                .resolve(SUNDAY);
        assertEquals(DayKind.ONE_TIME_REST, s.kind());
        assertEquals(1, s.overridden().size());
        assertFalse(s.conflict());
    }

    @Test
    void WORK_규칙만_있으면_집필일이며_충돌_아님() {
        DayStatus s = resolver(null, List.of(rule(null, 1, DayType.WORK)), List.of()).resolve(MONDAY);
        assertEquals(DayKind.WRITING_DAY, s.kind());
        assertEquals(SourceType.WEEKLY_RULE, s.source().type());
        assertFalse(s.conflict());
    }

    @Test
    void 비활성_행은_무시() {
        DayRuleDto r = rule(null, 7, DayType.REST);
        r.setIsActive(0);
        DayExceptionDto e = ex(null, MONDAY, DayType.REST);
        e.setIsActive(0);
        DayResolver res = resolver(null, List.of(r), List.of(e));
        assertTrue(res.resolve(SUNDAY).writable());
        assertTrue(res.resolve(MONDAY).writable());
    }

    @Test
    void 잘못된_요일값_규칙은_무시() {
        DayResolver res = resolver(null, List.of(new DayRuleDto(1L, null, 0, DayType.REST, null, 1),
                new DayRuleDto(2L, null, 8, DayType.REST, null, 1)), List.of());
        for (int i = 0; i < 7; i++) {
            assertTrue(res.resolve(MONDAY.plusDays(i)).writable());
        }
    }

    @Test
    void 중복_데이터는_ID가_큰_행을_채택() {
        DayRuleDto older = new DayRuleDto(5L, null, 7, DayType.REST, "old", 1);
        DayRuleDto newer = new DayRuleDto(9L, null, 7, DayType.WORK, "new", 1);
        assertEquals("new", resolver(null, List.of(newer, older), List.of()).resolve(SUNDAY).source().memo());
        assertEquals("new", resolver(null, List.of(older, newer), List.of()).resolve(SUNDAY).source().memo());

        DayExceptionDto e1 = new DayExceptionDto(3L, null, MONDAY, DayType.REST, "a", null, 1);
        DayExceptionDto e2 = new DayExceptionDto(4L, null, MONDAY, DayType.WORK, "b", null, 1);
        assertEquals(DayKind.EXCEPTION_WORK, resolver(null, List.of(), List.of(e2, e1)).resolve(MONDAY).kind());
    }

    @Test
    void 기간_판정은_순서대로_포함_범위() {
        LocalDate from = LocalDate.of(2026, 11, 25); // 수
        LocalDate to = LocalDate.of(2026, 11, 30); // 월
        List<DayExceptionDto> exs = new ArrayList<>();
        exs.add(ex(NOVEL, LocalDate.of(2026, 11, 27), DayType.REST)); // 금 개인 휴식
        exs.add(ex(null, LocalDate.of(2026, 11, 30), DayType.WORK)); // 월 예외 집필일
        List<DayRuleDto> rules = List.of(rule(null, 7, DayType.REST), rule(NOVEL, 6, DayType.REST), rule(null, 1,
                DayType.REST));
        Map<LocalDate, DayStatus> m = resolver(NOVEL, rules, exs).resolveRange(from, to);

        assertEquals(6, m.size());
        assertEquals(List.of(from, from.plusDays(1), from.plusDays(2), from.plusDays(3), from.plusDays(4), to),
                new ArrayList<>(m.keySet()));
        assertEquals(DayKind.WRITING_DAY, m.get(from).kind());
        assertEquals(DayKind.ONE_TIME_REST, m.get(LocalDate.of(2026, 11, 27)).kind());
        assertEquals(DayKind.REGULAR_REST, m.get(LocalDate.of(2026, 11, 28)).kind());
        assertEquals(DayKind.REGULAR_REST, m.get(LocalDate.of(2026, 11, 29)).kind());
        assertEquals(DayKind.EXCEPTION_WORK, m.get(to).kind());
        assertEquals(3, DayResolver.countWritable(m));
    }

    @Test
    void from이_to보다_늦으면_빈_결과() {
        Map<LocalDate, DayStatus> m = resolver(null, List.of(), List.of()).resolveRange(MONDAY, SUNDAY);
        assertTrue(m.isEmpty());
        assertEquals(0, DayResolver.countWritable(m));
    }

    @Test
    void 하루_범위() {
        Map<LocalDate, DayStatus> m = resolver(null, List.of(), List.of()).resolveRange(MONDAY, MONDAY);
        assertEquals(1, m.size());
        assertEquals(1, DayResolver.countWritable(m));
    }

    @Test
    void 설계서_계산예시_30일중_8일_휴식이면_22일() {
        // 2026-12-01(화) ~ 2026-12-30(수) 30일: 일요일 정기휴식(4일: 6,13,20,27) + 토요일 작품 휴식(4일: 5,12,19,26)
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 30);
        Map<LocalDate, DayStatus> m = resolver(NOVEL, List.of(rule(null, 7, DayType.REST), rule(NOVEL, 6,
                DayType.REST)), List.of()).resolveRange(from, to);
        assertEquals(30, m.size());
        assertEquals(22, DayResolver.countWritable(m));
    }

    @Test
    void 윤년_2월말_경계() {
        Map<LocalDate, DayStatus> m = resolver(null, List.of(), List.of())
                .resolveRange(LocalDate.of(2028, 2, 27), LocalDate.of(2028, 3, 1));
        assertEquals(4, m.size());
        assertTrue(m.containsKey(LocalDate.of(2028, 2, 29)));
    }

    @Test
    void 라벨과_설명() {
        assertEquals("집필일", DayKind.WRITING_DAY.getLabel());
        assertEquals("정기 휴식", DayKind.REGULAR_REST.getLabel());
        assertEquals("일회성 휴식", DayKind.ONE_TIME_REST.getLabel());
        assertEquals("예외 집필일", DayKind.EXCEPTION_WORK.getLabel());
        assertEquals("기본 집필일", DaySource.DEFAULT.describe());
        assertEquals("작품 전용 일회성 휴식",
                new DaySource(SourceType.DATE_EXCEPTION, Scope.NOVEL, 1L, DayType.REST, null, null).describe());
        assertEquals("전체 공통 정기 휴식",
                new DaySource(SourceType.WEEKLY_RULE, Scope.GLOBAL, 1L, DayType.REST, null, null).describe());
        assertEquals("전체 공통 예외 집필일",
                new DaySource(SourceType.DATE_EXCEPTION, Scope.GLOBAL, 1L, DayType.WORK, null, null).describe());
    }
}
