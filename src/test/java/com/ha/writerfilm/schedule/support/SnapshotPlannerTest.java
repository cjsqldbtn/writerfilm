package com.ha.writerfilm.schedule.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.schedule.domain.DayType;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.DayRuleDto;
import com.ha.writerfilm.schedule.dto.DaySnapshotDto;

class SnapshotPlannerTest {
    private static final Long MEMBER = 1L;
    private static final Long NOVEL = 10L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21); // 월요일

    @Test
    void 기간_로그가_없으면_null() {
        assertNull(SnapshotPlanner.period(null, TODAY));
    }

    @Test
    void 기간_첫_로그가_오늘이면_null() {
        assertNull(SnapshotPlanner.period(TODAY, TODAY));
    }

    @Test
    void 기간_첫_로그부터_어제까지() {
        SnapshotPlanner.Period p = SnapshotPlanner.period(LocalDate.of(2026, 12, 1), TODAY);
        assertEquals(LocalDate.of(2026, 12, 1), p.from());
        assertEquals(LocalDate.of(2026, 12, 20), p.to());
    }

    @Test
    void 기간_최근_730일로_제한() {
        SnapshotPlanner.Period p = SnapshotPlanner.period(LocalDate.of(2000, 1, 1), TODAY);
        assertEquals(TODAY.minusDays(1), p.to());
        assertEquals(TODAY.minusDays(730), p.from());
        assertEquals(730, ScheduleRules.inclusiveDays(p.from(), p.to()));
    }

    @Test
    void 공통과_작품_범위별로_없는_날짜만_생성() {
        LocalDate from = LocalDate.of(2026, 12, 14); // 월
        LocalDate to = LocalDate.of(2026, 12, 20); // 일
        List<DayRuleDto> rules = List.of(new DayRuleDto(1L, null, 7, DayType.REST, "일요 휴식", 1),
                new DayRuleDto(2L, NOVEL, 1, DayType.REST, "작품 월요 휴식", 1));
        DaySnapshotDto existing = new DaySnapshotDto(MEMBER, null, from, null, null, null, false);

        List<DaySnapshotDto> plan = SnapshotPlanner.plan(MEMBER, Arrays.asList(null, NOVEL), rules,
                List.of(existing), true, from, to);

        // 공통 6일(월요일 기존 제외) + 작품 7일
        assertEquals(13, plan.size());
        assertTrue(plan.stream().allMatch(s -> MEMBER.equals(s.getMemberId())));

        DaySnapshotDto globalSun = find(plan, null, to);
        assertEquals(DayType.REST, globalSun.getRuleDayType());
        assertEquals(Scope.GLOBAL, globalSun.getRuleScope());
        assertEquals("일요 휴식", globalSun.getRuleMemo());
        assertEquals(1, globalSun.getWeekendExcluded());

        DaySnapshotDto globalSat = find(plan, null, LocalDate.of(2026, 12, 19));
        assertNull(globalSat.getRuleDayType());
        assertEquals(1, globalSat.getWeekendExcluded());

        DaySnapshotDto globalTue = find(plan, null, LocalDate.of(2026, 12, 15));
        assertNull(globalTue.getRuleDayType());
        assertEquals(0, globalTue.getWeekendExcluded());

        // 작품 월요일: 기존 공통 스냅샷(규칙 없음) 위에 현재 작품 규칙
        DaySnapshotDto novelMon = find(plan, NOVEL, from);
        assertEquals(DayType.REST, novelMon.getRuleDayType());
        assertEquals(Scope.NOVEL, novelMon.getRuleScope());

        DaySnapshotDto novelSun = find(plan, NOVEL, to);
        assertEquals(Scope.GLOBAL, novelSun.getRuleScope());
    }

    @Test
    void 이미_공통_스냅샷이_있으면_작품_범위는_그_값을_기준으로_계산() {
        LocalDate sun = LocalDate.of(2026, 12, 20);
        // 당시 공통: 주말 제외, 현재 설정: 주말 제외 OFF
        DaySnapshotDto existing = new DaySnapshotDto(MEMBER, null, sun, null, null, null, true);
        List<DaySnapshotDto> plan = SnapshotPlanner.plan(MEMBER, Arrays.asList(null, NOVEL), List.of(),
                List.of(existing), false, sun, sun);
        assertEquals(1, plan.size());
        assertEquals(NOVEL, plan.get(0).getNovelId());
        assertEquals(1, plan.get(0).getWeekendExcluded());
    }

    @Test
    void 기간이_비면_빈_목록() {
        assertTrue(SnapshotPlanner.plan(MEMBER, Arrays.asList((Long) null), List.of(), List.of(), false, TODAY,
                TODAY.minusDays(1)).isEmpty());
    }

    private static DaySnapshotDto find(List<DaySnapshotDto> plan, Long novelId, LocalDate date) {
        return plan.stream()
                .filter(s -> java.util.Objects.equals(novelId, s.getNovelId()) && date.equals(s.getTargetDate()))
                .findFirst().orElseThrow();
    }

    @Test
    void 하루_최소_집필량은_공통_스냅샷에만_저장한다() {
        LocalDate day = LocalDate.of(2026, 12, 14);
        List<DaySnapshotDto> plan = SnapshotPlanner.plan(MEMBER, Arrays.asList(null, NOVEL), List.of(), List.of(),
                false, 70, day, day);
        assertEquals(Integer.valueOf(70), find(plan, null, day).getMinDailyCount());
        assertNull(find(plan, NOVEL, day).getMinDailyCount());
    }
}
