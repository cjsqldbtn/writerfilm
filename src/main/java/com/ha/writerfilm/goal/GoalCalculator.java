package com.ha.writerfilm.goal;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import com.ha.writerfilm.novel.NovelProgress;
import com.ha.writerfilm.schedule.engine.DayStatus;

/**
 * D-Day 및 일일 목표 글자 수 계산 (설계서 5.3 계산식/예외 처리). DB·Spring에 의존하지 않는 순수 계산.
 *
 * <pre>
 * 남은 글자 수        = max(목표 - 현재, 0)
 * 남은 집필 가능 일수 = 오늘부터 마감일까지 집필 가능 날짜 수
 *                     (회원 설정 INCLUDE_DEADLINE_DAY = 1이면 마감일 포함(기본값), 0이면 마감일 전날까지)
 * 하루 목표 글자 수   = 올림(오늘 시작 시점 남은 글자 수 / 남은 집필 가능 일수)
 * </pre>
 *
 * 하루 목표는 하루 동안 흔들리지 않도록 오늘 작성분(순증가)을 되돌린 "오늘 시작 시점"의 남은 글자 수로 계산한다.
 * (오늘 쓴 만큼 목표가 줄어들면 오늘의 목표를 달성할 수 없기 때문)
 */
public final class GoalCalculator {

    private GoalCalculator() {
    }

    /**
     * @param targetWordCount  목표 글자 수 (0 이하 = 미설정)
     * @param currentWordCount 현재 누적 글자 수
     * @param todayNet         오늘 순증가 글자 수 (추가 - 삭제, 음수 가능)
     * @param deadline         마감일 (null 가능)
     * @param today            오늘 (앱 시간대 기준)
     * @param writableDaysLeft 남은 집필 가능 일수 (오늘~마감일 또는 마감일 전날, {@link #countWritableDays} 참고).
     *                         마감일이 없거나 지났으면 무시된다. 0이면 NO_SCHEDULE
     * @param todayWritable    오늘이 집필 가능일인지 (휴식일이면 false)
     */
    public static GoalCalculation calculate(long targetWordCount, long currentWordCount, long todayNet,
            LocalDate deadline, LocalDate today, int writableDaysLeft, boolean todayWritable) {
        return calculate(targetWordCount, currentWordCount, todayNet, deadline, today, writableDaysLeft, todayWritable,
                true);
    }

    /**
     * @param includeDeadlineDay 마감일 당일을 집필 가능일에 포함하는지 (회원 설정 INCLUDE_DEADLINE_DAY).
     *                           false이면 마감일은 집필일도 휴식일도 아니므로 남은 휴식일 수에서 뺀다.
     */
    public static GoalCalculation calculate(long targetWordCount, long currentWordCount, long todayNet,
            LocalDate deadline, LocalDate today, int writableDaysLeft, boolean todayWritable,
            boolean includeDeadlineDay) {
        long target = Math.max(targetWordCount, 0L);
        long current = Math.max(currentWordCount, 0L);

        long remaining = Math.max(target - current, 0L);
        long overAchieved = Math.max(current - target, 0L);
        Double progressRate = NovelProgress.rate(current, target);
        Double progressBarRate = progressRate == null ? null : Math.min(progressRate, 100.0);
        boolean completed = target > 0 && current >= target;

        if (deadline == null) {
            GoalStatus status = completed ? GoalStatus.COMPLETED : GoalStatus.NO_DEADLINE;
            Long daily = completed ? 0L : null;
            return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, null, null, null, null,
                    daily, daily, completed ? Boolean.TRUE : null, status);
        }

        long dDay = ChronoUnit.DAYS.between(today, deadline);
        boolean past = dDay < 0;
        int calendarDaysLeft = past ? 0 : (int) (dDay + 1);
        int writable = past ? 0 : Math.max(0, Math.min(writableDaysLeft, calendarDaysLeft));
        int excludedDeadline = (!past && !includeDeadlineDay) ? 1 : 0;
        int restDaysLeft = Math.max(0, calendarDaysLeft - excludedDeadline - writable);

        if (completed) {
            // 남은 글자 수가 0 이하이면 일일 목표는 0, 초과 달성량은 별도 표시
            return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, dDay, calendarDaysLeft,
                    writable, restDaysLeft, 0L, 0L, Boolean.TRUE, GoalStatus.COMPLETED);
        }
        if (target == 0) {
            // 목표 미설정: 마감이 지나도 '지연'이 아니며 일일 목표도 계산하지 않는다
            return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, dDay, calendarDaysLeft,
                    writable, restDaysLeft, null, null, null, GoalStatus.NO_TARGET);
        }
        if (past) {
            return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, dDay, 0, 0, 0, null,
                    null, null, GoalStatus.OVERDUE);
        }
        if (writable == 0 && remaining > 0) {
            // 0으로 나누지 않고 '집필 일정 없음' + 남은 글자 수만 표시
            return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, dDay, calendarDaysLeft,
                    0, restDaysLeft, null, null, null, GoalStatus.NO_SCHEDULE);
        }

        long startOfDayRemaining = startOfDayRemaining(target, current, todayNet);
        long dailyTarget = (startOfDayRemaining == 0 || writable == 0) ? 0L : ceilDiv(startOfDayRemaining, writable);
        long todayGoal = todayWritable ? dailyTarget : 0L;
        boolean achieved = todayGoal == 0 || todayNet >= todayGoal;
        return new GoalCalculation(remaining, overAchieved, progressRate, progressBarRate, dDay, calendarDaysLeft,
                writable, restDaysLeft, dailyTarget, todayGoal, achieved, GoalStatus.IN_PROGRESS);
    }

    /**
     * 남은 집필 가능 일수 집계 구간의 마지막 날 (설계서 5.3 "마감일 당일 포함 여부", 회원 설정 INCLUDE_DEADLINE_DAY).
     *
     * @return includeDeadlineDay이면 마감일, 아니면 마감일 전날
     */
    public static LocalDate lastWritableDay(LocalDate deadline, boolean includeDeadlineDay) {
        return includeDeadlineDay ? deadline : deadline.minusDays(1);
    }

    /**
     * 일정 판정 결과 중 lastWritableDay(포함) 이전의 집필 가능 날짜 수.
     * 달력상 남은 날짜 수/D-Day는 이 값과 무관하게 마감일 기준이다.
     */
    public static int countWritableDays(Map<LocalDate, DayStatus> days, LocalDate lastWritableDay) {
        int count = 0;
        for (DayStatus status : days.values()) {
            if (status.writable() && !status.date().isAfter(lastWritableDay)) {
                count++;
            }
        }
        return count;
    }

    /** 오늘 시작 시점의 남은 글자 수 = max(목표 - (현재 - 오늘 순증가), 0) */
    static long startOfDayRemaining(long target, long current, long todayNet) {
        return Math.max(target - (current - todayNet), 0L);
    }

    static long ceilDiv(long dividend, long divisor) {
        return (dividend + divisor - 1) / divisor;
    }
}
