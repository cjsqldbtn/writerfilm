package com.ha.writerfilm.goal;

/**
 * GoalCalculator 계산 결과. 마감일이 없거나 계산할 수 없는 값은 null.
 *
 * @param remainingCount    남은 글자 수 = max(목표 - 현재, 0)
 * @param overAchievedCount 초과 달성량 = max(현재 - 목표, 0)
 * @param progressRate      실제 진행률(%) - 목표가 0이면 null, 100 초과 가능
 * @param progressBarRate   진행 막대용 진행률(%) - 100에서 제한
 * @param dDay              마감일 - 오늘 (일). 0이면 D-Day, 음수면 마감 경과
 * @param calendarDaysLeft  오늘~마감일(포함) 달력상 남은 날짜 수, 마감 경과 시 0
 * @param writableDaysLeft  오늘~마감일(포함) 집필 가능 일수
 * @param restDaysLeft      오늘~마감일(포함) 휴식일 수
 * @param dailyTarget       하루 목표 글자 수 (오늘 시작 시점 남은 글자 수 기준, 하루 동안 고정)
 * @param todayGoal         오늘의 목표 (오늘이 휴식일이면 0)
 * @param todayGoalAchieved 오늘의 목표 달성 여부 (오늘 순증가 >= 오늘의 목표). 목표가 없으면 null
 * @param status            진행 상태
 */
public record GoalCalculation(long remainingCount, long overAchievedCount, Double progressRate,
        Double progressBarRate, Long dDay, Integer calendarDaysLeft, Integer writableDaysLeft, Integer restDaysLeft,
        Long dailyTarget, Long todayGoal, Boolean todayGoalAchieved, GoalStatus status) {
}
