package com.ha.writerfilm.goal;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.common.exception.ApiException;
import com.ha.writerfilm.common.security.NovelAccessValidator;
import com.ha.writerfilm.goal.dto.GoalNovelRow;
import com.ha.writerfilm.goal.dto.GoalResponse;
import com.ha.writerfilm.member.settings.MemberSettings;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.schedule.ScheduleService;
import com.ha.writerfilm.schedule.engine.DayStatus;

@Service
public class GoalServiceImpl implements GoalService {
    private final GoalMapper mapper;
    private final ScheduleService scheduleService;
    private final NovelAccessValidator accessValidator;
    private final MemberSettingsService settingsService;
    private final Clock clock;

    public GoalServiceImpl(GoalMapper mapper, ScheduleService scheduleService, NovelAccessValidator accessValidator,
            MemberSettingsService settingsService, Clock clock) {
        this.mapper = mapper;
        this.scheduleService = scheduleService;
        this.accessValidator = accessValidator;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public GoalResponse getGoal(Long memberId, Long novelId) {
        accessValidator.checkOwner(memberId, novelId);
        LocalDate today = LocalDate.now(clock);
        List<GoalNovelRow> rows = mapper.selectGoalRows(memberId, novelId, today, today.plusDays(1));
        if (rows.isEmpty()) {
            throw ApiException.notFound("작품을 찾을 수 없습니다.");
        }
        return toResponse(memberId, rows.get(0), today, settingsService.get(memberId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GoalResponse> getGoals(Long memberId, LocalDate today) {
        MemberSettings settings = settingsService.get(memberId);
        return mapper.selectGoalRows(memberId, null, today, today.plusDays(1)).stream()
                .map(row -> toResponse(memberId, row, today, settings))
                .toList();
    }

    private GoalResponse toResponse(Long memberId, GoalNovelRow row, LocalDate today, MemberSettings settings) {
        long target = nz(row.getTargetWordCount());
        long current = nz(row.getCurrentWordCount());
        long added = nz(row.getTodayAdded());
        long deleted = nz(row.getTodayDeleted());
        long net = added - deleted;
        LocalDate deadline = row.getDeadline();

        // 오늘~마감일 작품 일정(전체 공통 + 작품별 + 주말 옵션) 판정.
        // 남은 집필 가능 일수는 회원 설정(INCLUDE_DEADLINE_DAY)에 따라 마감일 또는 마감일 전날까지 센다.
        // 마감일 제외로 0일이 되면 GoalCalculator가 NO_SCHEDULE로 처리한다.
        int writableDaysLeft = 0;
        boolean todayWritable = true;
        if (deadline != null && !deadline.isBefore(today)) {
            Map<LocalDate, DayStatus> days = scheduleService.resolveRange(memberId, row.getNovelId(), today, deadline);
            writableDaysLeft = GoalCalculator.countWritableDays(days,
                    GoalCalculator.lastWritableDay(deadline, settings.includeDeadlineDay()));
            DayStatus todayStatus = days.get(today);
            todayWritable = todayStatus == null || todayStatus.writable();
        }

        GoalCalculation calc = GoalCalculator.calculate(target, current, net, deadline, today, writableDaysLeft,
                todayWritable, settings.includeDeadlineDay());
        return new GoalResponse(row.getNovelId(), row.getTitle(), row.getStatus(), target, current,
                calc.remainingCount(), calc.overAchievedCount(), calc.progressRate(), calc.progressBarRate(),
                deadline, calc.dDay(), calc.calendarDaysLeft(), calc.writableDaysLeft(), calc.restDaysLeft(),
                calc.dailyTarget(), calc.todayGoal(), added, deleted, net, !todayWritable, calc.todayGoalAchieved(),
                calc.status(), calc.status().getLabel());
    }

    private static long nz(Long value) {
        return value == null ? 0L : value;
    }
}
