package com.ha.writerfilm.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.dashboard.dto.DashboardResponse.DeadlineItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.Summary;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.TodayGoal;
import com.ha.writerfilm.goal.GoalStatus;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.schedule.domain.Scope;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse;
import com.ha.writerfilm.schedule.dto.CalendarDayResponse.CalendarMemo;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.MemoResponse;
import com.ha.writerfilm.schedule.engine.DayKind;
import com.ha.writerfilm.schedule.engine.SourceType;

class DashboardAssemblerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private static GoalResponse goal(long id, String novelStatus, LocalDate deadline, GoalStatus status,
            Long todayGoal, long written, long net, Boolean achieved) {
        return new GoalResponse(id, "작품" + id, novelStatus, 1000, 100, 900, 0, 10.0, 10.0, deadline,
                deadline == null ? null : (long) (deadline.toEpochDay() - TODAY.toEpochDay()), null, null, null,
                todayGoal, todayGoal, written, 0, net, false, achieved, status, status.getLabel());
    }

    @Test
    void 요약은_작품수_누적_오늘_작성량() {
        List<GoalResponse> goals = List.of(
                goal(1, "WRITING", null, GoalStatus.NO_DEADLINE, null, 300, 300, null),
                goal(2, "WRITING", null, GoalStatus.NO_DEADLINE, null, 200, 200, null));
        Summary s = DashboardAssembler.summary(goals);
        assertEquals(2, s.novelCount());
        assertEquals(200, s.totalWordCount());
        assertEquals(500, s.todayWritten());
    }

    @Test
    void 마감_임박은_미완료_오늘_이후_마감일순_최대_5개() {
        List<GoalResponse> goals = new ArrayList<>();
        goals.add(goal(1, "WRITING", TODAY.minusDays(1), GoalStatus.OVERDUE, null, 0, 0, null));
        goals.add(goal(2, "WRITING", TODAY.plusDays(3), GoalStatus.COMPLETED, 0L, 0, 0, true));
        goals.add(goal(3, "COMPLETED", TODAY.plusDays(1), GoalStatus.IN_PROGRESS, 10L, 0, 0, false));
        for (long i = 10; i < 17; i++) {
            goals.add(goal(i, "WRITING", TODAY.plusDays(20 - i), GoalStatus.IN_PROGRESS, 10L, 0, 0, false));
        }
        goals.add(goal(20, "WRITING", TODAY, GoalStatus.NO_SCHEDULE, null, 0, 0, null));

        List<DeadlineItem> items = DashboardAssembler.deadlines(goals, TODAY);
        assertEquals(5, items.size());
        assertEquals(20L, items.get(0).novelId());
        assertEquals(16L, items.get(1).novelId());
        assertEquals(13L, items.get(4).novelId());
    }

    @Test
    void 오늘의_목표는_진행_중_작품_합계() {
        List<GoalResponse> goals = List.of(
                goal(1, "WRITING", TODAY.plusDays(5), GoalStatus.IN_PROGRESS, 1000L, 1200, 1200, true),
                goal(2, "WRITING", TODAY.plusDays(5), GoalStatus.IN_PROGRESS, 500L, 100, 100, false),
                goal(3, "WRITING", TODAY.plusDays(5), GoalStatus.COMPLETED, 0L, 50, 50, true),
                goal(4, "WRITING", null, GoalStatus.NO_DEADLINE, null, 30, 30, null));
        TodayGoal t = DashboardAssembler.todayGoal(goals);
        assertEquals(1500, t.targetCount());
        assertEquals(1380, t.writtenCount());
        assertFalse(t.achieved());
    }

    @Test
    void 목표가_없으면_달성으로_본다() {
        TodayGoal t = DashboardAssembler.todayGoal(List.of());
        assertEquals(0, t.targetCount());
        assertTrue(t.achieved());
    }

    private static CalendarDayResponse day(LocalDate d, List<CalendarMemo> memos) {
        return new CalendarDayResponse(d, d.getDayOfWeek().getValue(), true, DayKind.WRITING_DAY,
                DayKind.WRITING_DAY.getLabel(), SourceType.DEFAULT, null, null, null, null, null, null, false,
                List.of(), memos, !memos.isEmpty());
    }

    @Test
    void 대시보드_달력에_작품_전용_메모를_합친다() {
        LocalDate d1 = LocalDate.of(2026, 12, 24);
        LocalDate d2 = LocalDate.of(2026, 12, 25);
        CalendarMemo global = new CalendarMemo(1L, null, Scope.GLOBAL, "공통", null);
        CalendarResponse cal = new CalendarResponse(2026, 12, null, 2, 0,
                List.of(day(d1, List.of()), day(d2, List.of(global))));
        List<MemoResponse> memos = List.of(
                new MemoResponse(2L, 7L, Scope.NOVEL, d1, "A 마감 점검", null, null),
                new MemoResponse(1L, null, Scope.GLOBAL, d2, "공통", null, null)); // 공통 메모는 중복 추가하지 않음

        CalendarResponse merged = DashboardAssembler.withNovelMemos(cal, memos, Map.of(7L, "작품A"));

        CalendarDayResponse m1 = merged.days().get(0);
        assertTrue(m1.hasMemo());
        assertEquals(1, m1.memos().size());
        assertEquals(7L, m1.memos().get(0).novelId());
        assertEquals("작품A", m1.memos().get(0).novelTitle());
        assertEquals(1, merged.days().get(1).memos().size());
        assertFalse(DashboardAssembler.withNovelMemos(cal, List.of(), Map.of()).days().get(0).hasMemo());
    }
}
