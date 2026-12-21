package com.ha.writerfilm.dashboard.habit;

/**
 * 조회 기간 집필 통계 (설계서 5.7 집필 통계). 기간 중 오늘 이후 날짜는 집계하지 않는다.
 *
 * @param longestStreak    기간 안에서 끝나는(또는 진행 중인) 연속 집필 기록 중 최장 일수
 * @param writingDays      총 집필 일수 (휴식일에 기준량 이상 쓴 날 포함)
 * @param restDays         등록된 휴식일 수
 * @param writableDays     휴식일을 제외한 집필 가능 일수 (오늘은 기준량을 달성한 경우에만 포함)
 * @param writingOnWritableDays 집필 가능일 중 실제 집필일 수
 * @param missedDays       휴식일이 아닌 날의 미집필 일수 (오늘 제외)
 * @param restWritingDays  휴식일에 기준량 이상 집필한 일수
 * @param restIdleDays     휴식일로 지정해 미집필한 일수
 * @param totalAdded       총 추가 글자 수
 * @param totalDeleted     총 삭제 글자 수
 * @param maxPerDay        하루 최대 작성량 (추가 기준)
 * @param avgPerWritingDay 하루 평균 작성량 = 총 추가 / 집필 일수 (반올림, 집필일 없으면 0)
 * @param writingRate      집필 가능 일수 대비 실제 집필일 비율(%) - 소수점 첫째 자리, 집필 가능 일수 0이면 null
 */
public record HabitStats(int longestStreak, int writingDays, int restDays, int writableDays,
        int writingOnWritableDays, int missedDays, int restWritingDays, int restIdleDays, long totalAdded,
        long totalDeleted, long maxPerDay, long avgPerWritingDay, Double writingRate) {

    public long net() {
        return totalAdded - totalDeleted;
    }
}
