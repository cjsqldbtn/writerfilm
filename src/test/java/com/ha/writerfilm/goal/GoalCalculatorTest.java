package com.ha.writerfilm.goal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.schedule.engine.DayKind;
import com.ha.writerfilm.schedule.engine.DayStatus;

class GoalCalculatorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 25);

    @Test
    void 설계서_계산_예시_10만자_3만5천자_22일이면_2955자() {
        // 달력상 30일(오늘 포함), 휴식 8일, 집필 가능 22일
        LocalDate deadline = TODAY.plusDays(29);
        GoalCalculation c = GoalCalculator.calculate(100_000, 35_000, 0, deadline, TODAY, 22, true);

        assertEquals(GoalStatus.IN_PROGRESS, c.status());
        assertEquals(65_000, c.remainingCount());
        assertEquals(0, c.overAchievedCount());
        assertEquals(30, c.calendarDaysLeft());
        assertEquals(22, c.writableDaysLeft());
        assertEquals(8, c.restDaysLeft());
        assertEquals(29L, c.dDay());
        assertEquals(2_955L, c.dailyTarget());
        assertEquals(2_955L, c.todayGoal());
        assertFalse(c.todayGoalAchieved());
        assertEquals(35.0, c.progressRate());
        assertEquals(35.0, c.progressBarRate());
    }

    @Test
    void 하루_목표는_오늘_작성해도_변하지_않는다() {
        LocalDate deadline = TODAY.plusDays(29);
        // 오늘 3,000자 순증가 → 현재 38,000자. 시작 시점 남은 글자 수는 여전히 65,000자
        GoalCalculation c = GoalCalculator.calculate(100_000, 38_000, 3_000, deadline, TODAY, 22, true);
        assertEquals(62_000, c.remainingCount());
        assertEquals(2_955L, c.dailyTarget());
        assertTrue(c.todayGoalAchieved());
    }

    @Test
    void 순증가가_목표에_못미치면_미달성() {
        GoalCalculation c = GoalCalculator.calculate(100_000, 37_000, 2_000, TODAY.plusDays(29), TODAY, 22, true);
        assertEquals(2_955L, c.todayGoal());
        assertFalse(c.todayGoalAchieved());
    }

    @Test
    void 오늘이_휴식일이면_오늘_목표는_0이고_하루_목표는_남은_집필일_기준() {
        GoalCalculation c = GoalCalculator.calculate(100_000, 35_000, 0, TODAY.plusDays(29), TODAY, 22, false);
        assertEquals(2_955L, c.dailyTarget());
        assertEquals(0L, c.todayGoal());
        assertTrue(c.todayGoalAchieved());
    }

    @Test
    void 목표_달성시_완료_일일목표_0_초과달성량_표시() {
        GoalCalculation c = GoalCalculator.calculate(100_000, 120_000, 500, TODAY.plusDays(10), TODAY, 5, true);
        assertEquals(GoalStatus.COMPLETED, c.status());
        assertEquals(0, c.remainingCount());
        assertEquals(20_000, c.overAchievedCount());
        assertEquals(0L, c.dailyTarget());
        assertEquals(120.0, c.progressRate());
        assertEquals(100.0, c.progressBarRate());
        assertTrue(c.todayGoalAchieved());
    }

    @Test
    void 마감일_지나고_미달성이면_지연() {
        GoalCalculation c = GoalCalculator.calculate(100_000, 50_000, 0, TODAY.minusDays(3), TODAY, 0, true);
        assertEquals(GoalStatus.OVERDUE, c.status());
        assertEquals(-3L, c.dDay());
        assertEquals(0, c.calendarDaysLeft());
        assertEquals(0, c.writableDaysLeft());
        assertEquals(50_000, c.remainingCount());
        assertNull(c.dailyTarget());
    }

    @Test
    void 마감일_지났어도_달성했으면_완료() {
        GoalCalculation c = GoalCalculator.calculate(100, 100, 0, TODAY.minusDays(3), TODAY, 0, true);
        assertEquals(GoalStatus.COMPLETED, c.status());
    }

    @Test
    void 집필_가능일이_0이면_0으로_나누지_않고_집필_일정_없음() {
        GoalCalculation c = GoalCalculator.calculate(100_000, 50_000, 0, TODAY.plusDays(2), TODAY, 0, false);
        assertEquals(GoalStatus.NO_SCHEDULE, c.status());
        assertEquals(50_000, c.remainingCount());
        assertEquals(3, c.calendarDaysLeft());
        assertEquals(3, c.restDaysLeft());
        assertNull(c.dailyTarget());
        assertNull(c.todayGoal());
    }

    @Test
    void 마감일_당일은_D_Day_0이고_남은_일수_1() {
        GoalCalculation c = GoalCalculator.calculate(1_000, 0, 0, TODAY, TODAY, 1, true);
        assertEquals(0L, c.dDay());
        assertEquals(1, c.calendarDaysLeft());
        assertEquals(1_000L, c.dailyTarget());
    }

    @Test
    void 마감일_없으면_일일_목표_없음() {
        GoalCalculation c = GoalCalculator.calculate(1_000, 100, 0, null, TODAY, 0, true);
        assertEquals(GoalStatus.NO_DEADLINE, c.status());
        assertNull(c.dDay());
        assertNull(c.calendarDaysLeft());
        assertNull(c.dailyTarget());
        assertEquals(900, c.remainingCount());
    }

    @Test
    void 목표_0이면_진행률_null_완료_아님() {
        GoalCalculation c = GoalCalculator.calculate(0, 500, 0, TODAY.plusDays(5), TODAY, 0, true);
        assertNull(c.progressRate());
        assertNull(c.progressBarRate());
        assertEquals(GoalStatus.NO_TARGET, c.status());
        assertNull(c.dailyTarget());
        assertEquals(500, c.overAchievedCount());
    }

    @Test
    void 목표_0이고_마감이_지나도_지연이_아니다() {
        GoalCalculation c = GoalCalculator.calculate(0, 0, 0, TODAY.minusDays(20), TODAY, 0, true);
        assertEquals(GoalStatus.NO_TARGET, c.status());
        assertEquals(0, c.remainingCount());
        assertEquals(-20L, c.dDay());
        assertNull(c.dailyTarget());
        assertNull(c.todayGoalAchieved());
    }

    @Test
    void 나누어떨어지면_올림하지_않는다() {
        GoalCalculation c = GoalCalculator.calculate(10_000, 0, 0, TODAY.plusDays(9), TODAY, 10, true);
        assertEquals(1_000L, c.dailyTarget());
    }

    @Test
    void 오늘_삭제가_많아도_시작_시점_기준() {
        // 시작 시점 현재 10,000자, 오늘 -1,000자 → 9,000자. 시작 시점 남은 글자 수 = 90,000
        GoalCalculation c = GoalCalculator.calculate(100_000, 9_000, -1_000, TODAY.plusDays(9), TODAY, 10, true);
        assertEquals(91_000, c.remainingCount());
        assertEquals(9_000L, c.dailyTarget());
        assertFalse(c.todayGoalAchieved());
    }

    /** today부터 연속 날짜, writable[i]가 i번째 날 집필 가능 여부 */
    private static Map<LocalDate, DayStatus> days(boolean... writable) {
        Map<LocalDate, DayStatus> m = new LinkedHashMap<>();
        for (int i = 0; i < writable.length; i++) {
            LocalDate d = TODAY.plusDays(i);
            m.put(d, new DayStatus(d, d.getDayOfWeek().getValue(), writable[i],
                    writable[i] ? DayKind.WRITING_DAY : DayKind.WEEKEND_REST, null, null, false, false));
        }
        return m;
    }

    @Test
    void 마감일_포함_설정이면_마감일까지_센다() {
        LocalDate deadline = TODAY.plusDays(3);
        assertEquals(deadline, GoalCalculator.lastWritableDay(deadline, true));
        assertEquals(4, GoalCalculator.countWritableDays(days(true, true, true, true),
                GoalCalculator.lastWritableDay(deadline, true)));
    }

    @Test
    void 마감일_제외_설정이면_마감일_전날까지_센다() {
        LocalDate deadline = TODAY.plusDays(3);
        assertEquals(TODAY.plusDays(2), GoalCalculator.lastWritableDay(deadline, false));
        assertEquals(2, GoalCalculator.countWritableDays(days(true, false, true, true),
                GoalCalculator.lastWritableDay(deadline, false)));
        // 달력상 남은 날짜/D-Day는 마감일 기준 그대로
        GoalCalculation c = GoalCalculator.calculate(1_000, 0, 0, deadline, TODAY, 2, true);
        assertEquals(4, c.calendarDaysLeft());
        assertEquals(3L, c.dDay());
        assertEquals(2, c.writableDaysLeft());
        assertEquals(500L, c.dailyTarget());
    }

    @Test
    void 오늘이_마감일이고_마감일_제외면_집필_일정_없음() {
        int writable = GoalCalculator.countWritableDays(days(true), GoalCalculator.lastWritableDay(TODAY, false));
        assertEquals(0, writable);
        GoalCalculation c = GoalCalculator.calculate(1_000, 0, 0, TODAY, TODAY, writable, true);
        assertEquals(GoalStatus.NO_SCHEDULE, c.status());
        assertEquals(0L, c.dDay());
        assertEquals(1, c.calendarDaysLeft());
        assertNull(c.dailyTarget());
    }

    @Test
    void 집필_가능일이_달력_일수를_넘지_않는다() {
        GoalCalculation c = GoalCalculator.calculate(100, 0, 0, TODAY.plusDays(1), TODAY, 99, true);
        assertEquals(2, c.writableDaysLeft());
        assertEquals(0, c.restDaysLeft());
    }

    @Test
    void 마감일_제외_설정이면_마감일은_휴식일_수에서_빠진다() {
        // 오늘~마감 10일, 마감일 제외 시 집필 가능 9일이면 휴식일 0
        GoalCalculation c = GoalCalculator.calculate(100_000, 10_000, 0, TODAY.plusDays(9), TODAY, 9, true, false);
        assertEquals(10, c.calendarDaysLeft());
        assertEquals(9, c.writableDaysLeft());
        assertEquals(0, c.restDaysLeft());
    }
}
