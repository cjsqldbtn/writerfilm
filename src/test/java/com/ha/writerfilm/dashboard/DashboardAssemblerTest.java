package com.ha.writerfilm.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.ha.writerfilm.dashboard.dto.DashboardResponse.DeadlineItem;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.Summary;
import com.ha.writerfilm.dashboard.dto.DashboardResponse.TodayGoal;
import com.ha.writerfilm.goal.GoalStatus;
import com.ha.writerfilm.goal.dto.GoalResponse;

class DashboardAssemblerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private static GoalResponse goal(long id, String novelStatus, LocalDate deadline, GoalStatus status,
            Long todayGoal, long written, long net, Boolean achieved) {
        return goal(id, novelStatus, deadline, status, todayGoal, written, net, achieved, false);
    }

    private static GoalResponse goal(long id, String novelStatus, LocalDate deadline, GoalStatus status,
            Long todayGoal, long written, long net, Boolean achieved, boolean todayRestDay) {
        return new GoalResponse(id, "작품" + id, novelStatus, 1000, 100, 900, 0, 10.0, 10.0, deadline,
                deadline == null ? null : (long) (deadline.toEpochDay() - TODAY.toEpochDay()), null, null, null,
                todayGoal, todayGoal, written, 0, net, todayRestDay, achieved, status, status.getLabel());
    }

    private static final Predicate<GoalResponse> NO_REST = g -> false;

    @Test
    void 요약은_작품수_누적_오늘_작성량() {
        List<GoalResponse> goals = List.of(
                goal(1, "WRITING", null, GoalStatus.NO_DEADLINE, null, 300, 300, null),
                goal(2, "WRITING", null, GoalStatus.NO_DEADLINE, null, 200, 200, null));
        // 오늘 작성량은 삭제된 작품 로그까지 포함한 값을 따로 받는다 (작품별 합계 500이 아니라 전달값 700)
        // 누적 집필량도 삭제된 작품까지 포함한 값을 따로 받는다
        Summary s = DashboardAssembler.summary(goals, 9_000, 700);
        assertEquals(2, s.novelCount());
        assertEquals(9_000, s.totalWordCount());
        assertEquals(700, s.todayWritten());
    }

    @Test
    void 마감_임박은_미완료_오늘_이후_마감일순_최대_5개() {
        List<GoalResponse> goals = new ArrayList<>();
        goals.add(goal(1, "WRITING", TODAY.minusDays(1), GoalStatus.NO_TARGET, null, 0, 0, null)); // 지연 아님
        goals.add(goal(2, "WRITING", TODAY.plusDays(3), GoalStatus.COMPLETED, 0L, 0, 0, true));
        goals.add(goal(3, "COMPLETED", TODAY.plusDays(1), GoalStatus.IN_PROGRESS, 10L, 0, 0, false));
        for (long i = 10; i < 17; i++) {
            goals.add(goal(i, "WRITING", TODAY.plusDays(20 - i), GoalStatus.IN_PROGRESS, 10L, 0, 0, false));
        }
        goals.add(goal(20, "WRITING", TODAY, GoalStatus.NO_SCHEDULE, null, 0, 0, null));

        List<DeadlineItem> items = DashboardAssembler.deadlines(goals, TODAY, NO_REST);
        assertEquals(5, items.size());
        assertEquals(20L, items.get(0).novelId());
        assertEquals(16L, items.get(1).novelId());
        assertEquals(13L, items.get(4).novelId());
        assertTrue(items.stream().noneMatch(DeadlineItem::important));
    }

    @Test
    void 지연_작품은_모두_가장_오래된_순으로_앞에_중요_표시() {
        List<GoalResponse> goals = new ArrayList<>();
        for (long i = 1; i <= 7; i++) { // 지연 7개: 개수 제한 없음
            goals.add(goal(i, "WRITING", TODAY.minusDays(i), GoalStatus.OVERDUE, null, 0, 0, null));
        }
        goals.add(goal(30, "COMPLETED", TODAY.minusDays(30), GoalStatus.OVERDUE, null, 0, 0, null)); // 완결 작품 제외
        goals.add(goal(31, "WRITING", TODAY.minusDays(31), GoalStatus.COMPLETED, 0L, 0, 0, true)); // 목표 달성 제외
        for (long i = 10; i < 17; i++) {
            goals.add(goal(i, "WRITING", TODAY.plusDays(i), GoalStatus.IN_PROGRESS, 10L, 0, 0, false));
        }

        List<DeadlineItem> items = DashboardAssembler.deadlines(goals, TODAY, NO_REST);
        assertEquals(7 + 5, items.size());
        for (int k = 0; k < 7; k++) {
            assertEquals(7L - k, items.get(k).novelId()); // 마감일이 가장 이른(가장 오래 지연된) 작품부터
            assertTrue(items.get(k).important());
        }
        assertEquals(10L, items.get(7).novelId());
        assertFalse(items.get(7).important());
        assertEquals(14L, items.get(11).novelId());
    }

    @Test
    void 마감_항목에_오늘_휴식_여부를_표시한다() {
        List<GoalResponse> goals = List.of(
                goal(1, "WRITING", TODAY.minusDays(2), GoalStatus.OVERDUE, null, 0, 0, null),
                goal(2, "WRITING", TODAY.plusDays(2), GoalStatus.IN_PROGRESS, 0L, 0, 0, true, true),
                goal(3, "WRITING", TODAY.plusDays(3), GoalStatus.IN_PROGRESS, 10L, 0, 0, false, false));
        List<DeadlineItem> items = DashboardAssembler.deadlines(goals, TODAY,
                g -> g.novelId() == 1L || g.todayRestDay());
        assertEquals(List.of(1L, 2L, 3L), items.stream().map(DeadlineItem::novelId).toList());
        assertTrue(items.get(0).todayRestDay());
        assertTrue(items.get(1).todayRestDay());
        assertFalse(items.get(2).todayRestDay());
    }

    @Test
    void 오늘의_목표는_진행_중_작품_합계() {
        List<GoalResponse> goals = List.of(
                goal(1, "WRITING", TODAY.plusDays(5), GoalStatus.IN_PROGRESS, 1000L, 1200, 1200, true),
                goal(2, "WRITING", TODAY.plusDays(5), GoalStatus.IN_PROGRESS, 500L, 100, 100, false),
                goal(3, "WRITING", TODAY.plusDays(5), GoalStatus.COMPLETED, 0L, 50, 50, true),
                goal(4, "WRITING", null, GoalStatus.NO_DEADLINE, null, 30, 30, null));
        TodayGoal t = DashboardAssembler.todayGoal(goals, 1500);
        assertEquals(1500, t.targetCount());
        assertEquals(1500, t.writtenCount());
        assertFalse(t.achieved());
        // 작품별 내역: 진행 중 작품 2개만
        assertEquals(2, t.novels().size());
        assertEquals(1000L, t.novels().get(0).todayGoal());
        assertFalse(t.novels().get(1).achieved());
    }

    @Test
    void 목표가_없으면_달성으로_본다() {
        TodayGoal t = DashboardAssembler.todayGoal(List.of(), 0);
        assertEquals(0, t.targetCount());
        assertTrue(t.achieved());
    }
}
