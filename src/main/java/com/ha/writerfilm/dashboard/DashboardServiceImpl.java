package com.ha.writerfilm.dashboard;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.dashboard.dto.DashboardResponse;
import com.ha.writerfilm.dashboard.habit.HabitService;
import com.ha.writerfilm.dashboard.habit.dto.HabitResponse;
import com.ha.writerfilm.goal.GoalService;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.dto.MemoResponse;

@Service
public class DashboardServiceImpl implements DashboardService {
    /** 집필 습관 영역: 최근 12주 */
    static final int RECENT_HABIT_DAYS = 12 * 7;
    /** 최근 작업 영역 표시 개수 */
    static final int RECENT_WORK_LIMIT = 5;

    private final DashboardMapper mapper;
    private final GoalService goalService;
    private final HabitService habitService;
    private final ScheduleService scheduleService;
    private final Clock clock;

    public DashboardServiceImpl(DashboardMapper mapper, GoalService goalService, HabitService habitService,
            ScheduleService scheduleService, Clock clock) {
        this.mapper = mapper;
        this.goalService = goalService;
        this.habitService = habitService;
        this.scheduleService = scheduleService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long memberId) {
        LocalDate today = LocalDate.now(clock);

        List<GoalResponse> goals = goalService.getGoals(memberId, today);

        HabitResponse habit = habitService.getHabit(memberId, today.minusDays(RECENT_HABIT_DAYS - 1L), today);
        DashboardResponse.Habit habitArea = new DashboardResponse.Habit(habit.currentStreak(), habit.longestStreak(),
                habit.minDailyCount(), habit.days());

        // 읽기 전용 월간 캘린더: 집필 가능/휴식 판정은 전체 공통 일정(novelId = null) 기준,
        // 메모는 전체 공통 + 회원의 모든 작품 전용 메모를 함께 표시한다 (v4.1 메모 배지)
        CalendarResponse calendar = scheduleService.getCalendar(memberId, null, today.getYear(),
                today.getMonthValue());
        YearMonth ym = YearMonth.from(today);
        Map<Long, String> titles = new LinkedHashMap<>();
        List<MemoResponse> novelMemos = new ArrayList<>();
        for (GoalResponse g : goals) {
            titles.put(g.novelId(), g.title());
            novelMemos.addAll(scheduleService.getMemos(memberId, g.novelId(), ym.atDay(1), ym.atEndOfMonth()));
        }
        calendar = DashboardAssembler.withNovelMemos(calendar, novelMemos, titles);

        return new DashboardResponse(today, DashboardAssembler.summary(goals), DashboardAssembler.novels(goals),
                DashboardAssembler.deadlines(goals, today), DashboardAssembler.todayGoal(goals), habitArea, calendar,
                mapper.selectRecentChapters(memberId, RECENT_WORK_LIMIT));
    }
}
