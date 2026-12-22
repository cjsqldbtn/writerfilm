package com.ha.writerfilm.dashboard.habit;

import com.ha.writerfilm.member.settings.DailyMinimum;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ha.writerfilm.dashboard.habit.dto.DailyTotalRow;
import com.ha.writerfilm.dashboard.habit.dto.HabitDayResponse;
import com.ha.writerfilm.dashboard.habit.dto.HabitResponse;
import com.ha.writerfilm.member.settings.MemberSettingsService;
import com.ha.writerfilm.schedule.ScheduleService;

@Service
public class HabitServiceImpl implements HabitService {
    /** 최장 스트릭 계산 시 조회 시작일 이전에서 이어지는 기록을 반영하기 위해 추가로 읽는 일수 */
    static final int CARRY_DAYS = 366;
    /** 현재 스트릭 계산 시 오늘부터 거슬러 보는 최대 일수 (이보다 긴 연속 기록은 이 값에서 잘린다) */
    static final int STREAK_LOOKBACK_DAYS = 730;

    private final HabitMapper mapper;
    private final ScheduleService scheduleService;
    private final MemberSettingsService settingsService;
    private final Clock clock;

    public HabitServiceImpl(HabitMapper mapper, ScheduleService scheduleService,
            MemberSettingsService settingsService, Clock clock) {
        this.mapper = mapper;
        this.scheduleService = scheduleService;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public HabitResponse getHabit(Long memberId, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(clock);
        LocalDate[] period = HabitPeriod.resolve(from, to, today);
        LocalDate start = period[0];
        LocalDate end = period[1];
        LocalDate carryStart = start.minusDays(CARRY_DAYS);
        LocalDate streakStart = today.minusDays(STREAK_LOOKBACK_DAYS);
        // 스트릭 집필일 기준량: 현재 설정(MIN_DAILY_COUNT), 지난 날짜는 설정 변경 직전에 고정한 스냅샷 값(v4.3)
        DailyMinimum min = scheduleService.dailyMinimum(memberId, min(carryStart, streakStart), max(end, today));

        Map<LocalDate, DailyAmount> amounts = new HashMap<>();
        Set<LocalDate> restDays = new HashSet<>();
        List<Long> activeNovelIds = mapper.selectActiveNovelIds(memberId);
        if (!carryStart.isAfter(today) && !end.isBefore(streakStart)) {
            // 조회 기간과 현재 스트릭 구간이 겹치면 한 번에 읽는다 (기본 조회는 항상 이 경우)
            load(memberId, activeNovelIds, min(carryStart, streakStart), max(end, today), amounts, restDays);
        } else {
            load(memberId, activeNovelIds, carryStart, end, amounts, restDays);
            load(memberId, activeNovelIds, streakStart, today, amounts, restDays);
        }

        // 휴식일 판정 규칙은 HabitRestDays 참고 (집필 대상 작품 모두가 휴식인 날, 작품이 없으면 전체 공통 일정)
        int currentStreak = StreakCalculator.currentStreak(today, streakStart, amounts, restDays, min);
        HabitStats stats = StreakCalculator.windowStats(carryStart, start, end, today, amounts, restDays, min);

        List<HabitDayResponse> days = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailyAmount a = amounts.getOrDefault(d, DailyAmount.ZERO);
            days.add(new HabitDayResponse(d, a.added(), a.deleted(), GrassLevel.of(a.added()), restDays.contains(d),
                    StreakCalculator.isWritingDay(a, min.on(d))));
        }

        return new HabitResponse(start, end, min.current(), days, currentStreak, stats.longestStreak(), stats.totalAdded(),
                stats.totalDeleted(), stats.net(), stats.avgPerWritingDay(), stats.maxPerDay(), stats.writingDays(),
                stats.restDays(), stats.writableDays(), stats.missedDays(), stats.restWritingDays(),
                stats.restIdleDays(), stats.writingRate());
    }

    private void load(Long memberId, List<Long> activeNovelIds, LocalDate from, LocalDate to,
            Map<LocalDate, DailyAmount> amounts, Set<LocalDate> restDays) {
        for (DailyTotalRow row : mapper.selectDailyTotals(memberId, from, to.plusDays(1))) {
            amounts.put(row.getDate(), new DailyAmount(nz(row.getAddedCount()), nz(row.getDeletedCount())));
        }
        Set<LocalDate> globalRest = activeNovelIds.isEmpty() ? restOf(memberId, null, from, to) : Set.of();
        List<Set<LocalDate>> perNovelRest = new ArrayList<>();
        for (Long novelId : activeNovelIds) {
            perNovelRest.add(restOf(memberId, novelId, from, to));
        }
        restDays.addAll(HabitRestDays.combine(globalRest, perNovelRest));
    }

    private Set<LocalDate> restOf(Long memberId, Long novelIdOrNull, LocalDate from, LocalDate to) {
        Set<LocalDate> rest = new HashSet<>();
        scheduleService.resolveRange(memberId, novelIdOrNull, from, to).forEach((date, status) -> {
            if (!status.writable()) {
                rest.add(date);
            }
        });
        return rest;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static long nz(Long v) {
        return v == null ? 0L : v;
    }
}
