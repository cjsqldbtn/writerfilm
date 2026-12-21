package com.ha.writerfilm.dashboard;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.dashboard.dto.DashboardResponse;
import com.ha.writerfilm.dashboard.habit.HabitService;
import com.ha.writerfilm.dashboard.habit.dto.HabitDayResponse;
import com.ha.writerfilm.dashboard.habit.dto.HabitResponse;
import com.ha.writerfilm.goal.GoalService;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.schedule.dto.CalendarResponse;
import com.ha.writerfilm.schedule.engine.DayStatus;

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

        // 삭제되지 않은 작품만 (N4)
        List<GoalResponse> goals = goalService.getGoals(memberId, today);

        // 습관 통계는 삭제된 작품의 집필 로그도 포함하며 최소 집필량은 회원 설정(MIN_DAILY_COUNT)
        HabitResponse habit = habitService.getHabit(memberId, today.minusDays(RECENT_HABIT_DAYS - 1L), today);
        DashboardResponse.Habit habitArea = new DashboardResponse.Habit(habit.currentStreak(), habit.longestStreak(),
                habit.minDailyCount(), habit.days());
        // 오늘 작성량: 삭제된 작품 포함 회원의 오늘 총 추가 글자 수 (습관 잔디의 오늘 셀과 같은 값)
        long todayWritten = habit.days().stream()
                .filter(d -> today.equals(d.date()))
                .mapToLong(HabitDayResponse::addedCount)
                .sum();

        // 읽기 전용 월간 캘린더: 집필 가능/휴식 판정은 전체 공통 일정(novelId = null) 기준,
        // 메모는 전체 공통 + 회원의 모든 작품 전용 메모(작품명 포함)를 함께 표시한다 (v4.1 메모 배지)
        CalendarResponse calendar = scheduleService.getCalendar(memberId, null, today.getYear(),
                today.getMonthValue(), true);

        return new DashboardResponse(today, DashboardAssembler.summary(goals, mapper.selectTotalWordCount(memberId), todayWritten),
                DashboardAssembler.novels(goals),
                DashboardAssembler.deadlines(goals, today, g -> isRestToday(memberId, g, today)),
                DashboardAssembler.todayGoal(goals, todayWritten), habitArea, calendar,
                mapper.selectRecentChapters(memberId, RECENT_WORK_LIMIT));
    }

    /**
     * 작품 일정상 오늘이 집필 불가일인지 (B3). 마감일이 오늘 이후면 목표 계산에서 이미 판정한 값을 쓰고,
     * 지연 작품처럼 마감일이 지났거나 없으면 오늘 하루만 판정한다.
     */
    private boolean isRestToday(Long memberId, GoalResponse g, LocalDate today) {
        if (g.deadline() != null && !g.deadline().isBefore(today)) {
            return g.todayRestDay();
        }
        DayStatus status = scheduleService.resolveRange(memberId, g.novelId(), today, today).get(today);
        return status != null && !status.writable();
    }
}
