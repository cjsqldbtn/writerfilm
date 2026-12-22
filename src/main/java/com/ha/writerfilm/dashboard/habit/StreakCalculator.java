package com.ha.writerfilm.dashboard.habit;

import com.ha.writerfilm.member.settings.DailyMinimum;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * 집필 스트릭/습관 통계 계산 (설계서 5.7 스트릭 및 휴식일 정책). DB·Spring에 의존하지 않는 순수 계산.
 * <ul>
 * <li>집필일: 해당 날짜 총 추가 글자 수(회원의 모든 작품 합계, 삭제된 작품 포함) &gt;= 하루 최소 집필량
 * (회원 설정 MEMBER.MIN_DAILY_COUNT, 기본 100자). 추가 글자 수가 0인 날은 기준량이 0이어도 집필일이 아니다</li>
 * <li>등록된 휴식일은 스트릭을 늘리지도 끊지도 않는다 (건너뜀)</li>
 * <li>휴식일에 기준량 이상 쓰면 집필일(집필 일수·휴식일 집필 일수)로는 집계하지만, 스트릭은 늘리지 않고 유지만 한다
 * ("휴식일은 스트릭을 늘리는 집필일로 계산하지 않지만, 스트릭을 끊지도 않는다")</li>
 * <li>휴식일이 아닌 날 기준량 미달이면 스트릭이 끊긴다</li>
 * <li>오늘은 아직 끝나지 않았으므로 기준량 미달이어도 스트릭을 끊지 않는다 (어제부터 거슬러 센다)</li>
 * </ul>
 */
public final class StreakCalculator {
    private StreakCalculator() {
    }

    public static boolean isWritingDay(DailyAmount amount, int minDailyCount) {
        long added = amount == null ? 0 : amount.added();
        return added > 0 && added >= minDailyCount;
    }

    /**
     * 현재 연속 집필 일수. today부터 lookbackStart까지 거꾸로 센다(lookbackStart 이전은 보지 않음).
     */
    public static int currentStreak(LocalDate today, LocalDate lookbackStart, Map<LocalDate, DailyAmount> amounts,
            Set<LocalDate> restDays, int minDailyCount) {
        return currentStreak(today, lookbackStart, amounts, restDays, DailyMinimum.constant(minDailyCount));
    }

    /** 날짜별 기준량(지난 날짜는 스냅샷 값)으로 센다 */
    public static int currentStreak(LocalDate today, LocalDate lookbackStart, Map<LocalDate, DailyAmount> amounts,
            Set<LocalDate> restDays, DailyMinimum minDailyCount) {
        int streak = 0;
        if (today.isBefore(lookbackStart)) {
            return 0;
        }
        if (!restDays.contains(today) && isWritingDay(amounts.get(today), minDailyCount.on(today))) {
            streak++;
        }
        for (LocalDate d = today.minusDays(1); !d.isBefore(lookbackStart); d = d.minusDays(1)) {
            if (restDays.contains(d)) {
                continue; // 휴식일은 집필 여부와 관계없이 건너뜀 (늘리지도 끊지도 않음)
            }
            if (isWritingDay(amounts.get(d), minDailyCount.on(d))) {
                streak++;
            } else {
                break;
            }
        }
        return streak;
    }

    /**
     * 조회 기간 [from, to] 통계. 실제 집계 구간은 [from, min(to, today)].
     *
     * @param carryStart 최장 스트릭 계산 시 기간 시작 전부터 이어진 연속 기록을 반영하기 위해 앞에서부터 읽기 시작할 날짜 (&lt;= from)
     */
    public static HabitStats windowStats(LocalDate carryStart, LocalDate from, LocalDate to, LocalDate today,
            Map<LocalDate, DailyAmount> amounts, Set<LocalDate> restDays, int minDailyCount) {
        return windowStats(carryStart, from, to, today, amounts, restDays, DailyMinimum.constant(minDailyCount));
    }

    /** 날짜별 기준량(지난 날짜는 스냅샷 값)으로 집계한다 */
    public static HabitStats windowStats(LocalDate carryStart, LocalDate from, LocalDate to, LocalDate today,
            Map<LocalDate, DailyAmount> amounts, Set<LocalDate> restDays, DailyMinimum minDailyCount) {
        LocalDate end = to.isAfter(today) ? today : to;
        LocalDate start = carryStart.isAfter(from) ? from : carryStart;

        int run = 0;
        int longest = 0;
        int writingDays = 0;
        int rest = 0;
        int writable = 0;
        int writingOnWritable = 0;
        int missed = 0;
        int restWriting = 0;
        int restIdle = 0;
        long totalAdded = 0;
        long totalDeleted = 0;
        long maxPerDay = 0;

        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DailyAmount amount = amounts.getOrDefault(d, DailyAmount.ZERO);
            boolean writing = isWritingDay(amount, minDailyCount.on(d));
            boolean isRest = restDays.contains(d);
            boolean isToday = d.equals(today);

            if (isRest) {
                // 휴식일은 집필 여부와 관계없이 스트릭을 늘리지도 끊지도 않는다
            } else if (writing) {
                run++;
            } else if (!isToday) {
                run = 0;
            }

            if (d.isBefore(from)) {
                continue;
            }
            longest = Math.max(longest, run);

            totalAdded += amount.added();
            totalDeleted += amount.deleted();
            maxPerDay = Math.max(maxPerDay, amount.added());
            if (writing) {
                writingDays++;
            }
            if (isRest) {
                rest++;
                if (writing) {
                    restWriting++;
                } else {
                    restIdle++;
                }
            } else if (writing) {
                writable++;
                writingOnWritable++;
            } else if (!isToday) {
                // 오늘의 미달은 아직 확정되지 않았으므로 집필 가능 일수/미집필 일수에 넣지 않는다
                writable++;
                missed++;
            }
        }

        long avg = writingDays == 0 ? 0 : Math.round((double) totalAdded / writingDays);
        Double rate = writable == 0 ? null : Math.round(writingOnWritable * 1000.0 / writable) / 10.0;
        return new HabitStats(longest, writingDays, rest, writable, writingOnWritable, missed, restWriting, restIdle,
                totalAdded, totalDeleted, maxPerDay, avg, rate);
    }
}
