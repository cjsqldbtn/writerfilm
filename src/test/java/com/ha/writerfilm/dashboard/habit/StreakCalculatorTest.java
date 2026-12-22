package com.ha.writerfilm.dashboard.habit;

import com.ha.writerfilm.member.settings.DailyMinimum;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.member.settings.MemberSettings;

class StreakCalculatorTest {
    /** 회원 설정 MIN_DAILY_COUNT 기본값 100자 */
    private static final int MIN = MemberSettings.DEFAULT.minDailyCount();
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private final Map<LocalDate, DailyAmount> amounts = new HashMap<>();
    private final Set<LocalDate> rest = new HashSet<>();

    private void write(int daysAgo, long added) {
        amounts.put(TODAY.minusDays(daysAgo), new DailyAmount(added, 0));
    }

    private void rest(int daysAgo) {
        rest.add(TODAY.minusDays(daysAgo));
    }

    private int current() {
        return StreakCalculator.currentStreak(TODAY, TODAY.minusDays(730), amounts, rest, MIN);
    }

    @Test
    void 연속_집필() {
        write(0, 500);
        write(1, 100);
        write(2, 3000);
        assertEquals(3, current());
    }

    @Test
    void 오늘_미달이어도_스트릭은_끊기지_않는다() {
        write(0, 50);
        write(1, 200);
        write(2, 200);
        assertEquals(2, current());
    }

    @Test
    void 휴식일이_아닌_날_미달이면_끊긴다() {
        write(1, 200);
        write(2, 99); // 기준 미달
        write(3, 200);
        assertEquals(1, current());
    }

    @Test
    void 휴식일은_스트릭을_늘리지도_끊지도_않는다() {
        write(1, 200);
        rest(2);
        rest(3);
        write(4, 200);
        assertEquals(2, current());
    }

    @Test
    void 휴식일에_집필해도_스트릭은_늘지_않고_유지된다() {
        write(1, 200);
        rest(2);
        write(2, 500);
        write(3, 200);
        assertEquals(2, current());
    }

    @Test
    void 오늘이_휴식일이면_오늘_집필은_스트릭에_더하지_않는다() {
        rest(0);
        write(0, 500);
        write(1, 200);
        assertEquals(1, current());
    }

    @Test
    void 기록이_없으면_0() {
        assertEquals(0, current());
    }

    @Test
    void 조회_시작일_이전은_보지_않는다() {
        for (int i = 0; i < 10; i++) {
            write(i, 200);
        }
        assertEquals(5, StreakCalculator.currentStreak(TODAY, TODAY.minusDays(4), amounts, rest, MIN));
    }

    @Test
    void 기간_통계() {
        // 기간: 오늘 포함 최근 7일 (6일 전 ~ 오늘)
        write(6, 1000); // 집필
        write(5, 50); // 미달 → 미집필, 스트릭 끊김
        rest(4); // 휴식 미집필
        rest(3);
        write(3, 300); // 휴식일 집필
        write(2, 200);
        write(1, 100);
        amounts.put(TODAY, new DailyAmount(10, 5)); // 오늘 미달 (아직 확정 아님)
        amounts.put(TODAY.minusDays(2), new DailyAmount(200, 40));

        HabitStats s = StreakCalculator.windowStats(TODAY.minusDays(30), TODAY.minusDays(6), TODAY, TODAY, amounts,
                rest, MIN);

        assertEquals(4, s.writingDays()); // 6,3,2,1일 전
        assertEquals(2, s.restDays());
        assertEquals(1, s.restWritingDays());
        assertEquals(1, s.restIdleDays());
        // 집필 가능일: 6,5,2,1일 전 (오늘은 미달이라 제외)
        assertEquals(4, s.writableDays());
        assertEquals(3, s.writingOnWritableDays());
        assertEquals(1, s.missedDays());
        assertEquals(75.0, s.writingRate());
        assertEquals(1000 + 50 + 300 + 200 + 100 + 10, s.totalAdded());
        assertEquals(45, s.totalDeleted());
        assertEquals(s.totalAdded() - 45, s.net());
        assertEquals(1000, s.maxPerDay());
        assertEquals(Math.round(1660 / 4.0), s.avgPerWritingDay());
        // 3일 전(휴식일 집필)은 스트릭에 더하지 않으므로 2일 전 ~ 어제 = 2일 연속
        assertEquals(2, s.longestStreak());
    }

    @Test
    void 최장_스트릭은_기간_이전에서_이어진_기록을_포함한다() {
        for (int i = 1; i <= 10; i++) {
            write(i, 200);
        }
        HabitStats s = StreakCalculator.windowStats(TODAY.minusDays(30), TODAY.minusDays(2), TODAY, TODAY, amounts,
                rest, MIN);
        assertEquals(10, s.longestStreak());
        assertEquals(2, s.writingDays());
    }

    @Test
    void 미래_날짜는_집계하지_않는다() {
        rest(-3); // 미래 휴식일
        HabitStats s = StreakCalculator.windowStats(TODAY.minusDays(10), TODAY.plusDays(1), TODAY.plusDays(5), TODAY,
                amounts, rest, MIN);
        assertEquals(0, s.restDays());
        assertEquals(0, s.writableDays());
        assertNull(s.writingRate());
    }

    @Test
    void 오늘_기준량_달성하면_집필_가능일과_집필일에_포함() {
        write(0, 100);
        HabitStats s = StreakCalculator.windowStats(TODAY, TODAY, TODAY, TODAY, amounts, rest, MIN);
        assertEquals(1, s.writableDays());
        assertEquals(1, s.writingDays());
        assertEquals(100.0, s.writingRate());
        assertEquals(1, s.longestStreak());
    }

    @Test
    void 회원_설정_기준량으로_집필일을_판정한다() {
        write(0, 300);
        write(1, 300);
        write(2, 600);
        assertEquals(3, StreakCalculator.currentStreak(TODAY, TODAY.minusDays(730), amounts, rest, 300));
        // 오늘 미달은 끊지 않지만 어제 300 < 500 이므로 0
        assertEquals(0, StreakCalculator.currentStreak(TODAY, TODAY.minusDays(730), amounts, rest, 500));
        HabitStats s = StreakCalculator.windowStats(TODAY.minusDays(2), TODAY.minusDays(2), TODAY, TODAY, amounts,
                rest, 500);
        assertEquals(1, s.writingDays());
    }

    @Test
    void 기준량이_0이어도_쓰지_않은_날은_집필일이_아니다() {
        assertFalse(StreakCalculator.isWritingDay(DailyAmount.ZERO, 0));
        assertTrue(StreakCalculator.isWritingDay(new DailyAmount(1, 0), 0));
    }

    @Test
    void 지난_날짜는_고정된_기준량으로_판정한다() {
        // 어제까지는 기준 50자였고 오늘 200자로 올렸다: 어제·그제 80자는 그대로 집필일
        write(0, 300);
        write(1, 80);
        write(2, 80);
        DailyMinimum min = new DailyMinimum(200, Map.of(TODAY.minusDays(1), 50, TODAY.minusDays(2), 50));
        assertEquals(3, StreakCalculator.currentStreak(TODAY, TODAY.minusDays(730), amounts, rest, min));
        // 스냅샷이 없으면 현재 기준(200)으로 판정해 끊긴다
        assertEquals(1, StreakCalculator.currentStreak(TODAY, TODAY.minusDays(730), amounts, rest,
                DailyMinimum.constant(200)));
    }
}
